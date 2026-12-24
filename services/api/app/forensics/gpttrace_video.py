"""Local GPTTrace v8 temporal AI-generated-video detector.

Uses the publisher's ONNX graph and exact 16-frame sampling contract.
The primary output is a logit (not a probability); product thresholds are
read from the upstream config. This model targets fully generated video,
not classic face swaps, partial edits, voice clones, or lip-sync manipulation.
"""
from __future__ import annotations

import json
import os
import subprocess
import tempfile
import threading
from pathlib import Path
from typing import Any

import numpy as np


class GptTraceUnavailable(RuntimeError):
    pass


class GptTraceVideoDetector:
    REPO_ID = "nakas/gpttrace-video-v8"

    def __init__(
        self,
        model_path: str | None = None,
        config_path: str | None = None,
        max_seconds: int = 30,
        session: Any | None = None,
        config: dict[str, Any] | None = None,
    ):
        self.model_path = model_path or os.getenv(
            "PRISM_GPTTRACE_MODEL_PATH", "/opt/models/gpttrace-video/onnx/model_fp32.onnx"
        )
        self.config_path = config_path or os.getenv(
            "PRISM_GPTTRACE_CONFIG_PATH", "/opt/models/gpttrace-video/config.json"
        )
        self.max_seconds = max(1, int(max_seconds))
        self._session = session
        self._config = config
        self._lock = threading.Lock()
        self._load_error: str | None = None

    @property
    def configured(self) -> bool:
        return True

    def _load(self) -> None:
        if self._session is not None and self._config is not None:
            return
        with self._lock:
            if self._session is not None and self._config is not None:
                return
            if self._load_error:
                raise GptTraceUnavailable(self._load_error)
            try:
                model_path = Path(self.model_path)
                config_path = Path(self.config_path)
                if not config_path.is_file() or not model_path.is_file():
                    from huggingface_hub import hf_hub_download

                    config_path = Path(hf_hub_download(self.REPO_ID, "config.json"))
                    model_path = Path(hf_hub_download(self.REPO_ID, "onnx/model_fp32.onnx"))
                cfg = json.loads(config_path.read_text(encoding="utf-8"))
                import onnxruntime as ort

                options = ort.SessionOptions()
                options.intra_op_num_threads = max(1, min(4, os.cpu_count() or 1))
                options.inter_op_num_threads = 1
                options.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
                available = ort.get_available_providers()
                providers = [
                    provider for provider in ("CUDAExecutionProvider", "CPUExecutionProvider")
                    if provider in available
                ]
                if not providers:
                    providers = ["CPUExecutionProvider"]
                self._session = ort.InferenceSession(
                    str(model_path), sess_options=options, providers=providers
                )
                self._config = cfg
            except Exception as exc:
                self._load_error = (
                    "GPTTrace v8 could not load. The ONNX weights, config, ffmpeg or "
                    "ONNX Runtime may be missing from this service image."
                )
                raise GptTraceUnavailable(self._load_error) from exc

    @staticmethod
    def _probe(path: str) -> tuple[float, float, int, int]:
        command = [
            "ffprobe", "-v", "quiet", "-select_streams", "v:0",
            "-show_entries", "stream=width,height,avg_frame_rate:format=duration",
            "-of", "json", path,
        ]
        try:
            result = subprocess.run(
                command, capture_output=True, text=True, check=True, timeout=20
            )
            payload = json.loads(result.stdout)
            stream = payload["streams"][0]
            numerator, denominator = (stream.get("avg_frame_rate") or "0/1").split("/")
            fps = float(numerator) / float(denominator) if float(denominator) else 0.0
            return (
                float(payload.get("format", {}).get("duration", 0) or 0),
                fps,
                int(stream["width"]),
                int(stream["height"]),
            )
        except Exception as exc:
            raise ValueError("Could not read video metadata. Try an MP4 or MOV file.") from exc

    @staticmethod
    def _scaled_dimensions(width: int, height: int, short_side: int) -> tuple[int, int]:
        scale = short_side / min(width, height)
        scaled_width = max(2, int(round(width * scale / 2)) * 2)
        scaled_height = max(2, int(round(height * scale / 2)) * 2)
        return scaled_width, scaled_height

    @staticmethod
    def _read_frames(
        path: str,
        count: int,
        start: float,
        fps: float | None,
        width: int,
        height: int,
    ) -> np.ndarray:
        filters = []
        if fps is not None:
            filters.append(f"fps={fps}")
        filters.append(f"scale={width}:{height}")
        command = [
            "ffmpeg", "-v", "error", "-ss", f"{max(0.0, start):.3f}",
            "-i", path, "-vf", ",".join(filters), "-frames:v", str(count),
            "-f", "rawvideo", "-pix_fmt", "rgb24", "pipe:1",
        ]
        try:
            result = subprocess.run(command, capture_output=True, timeout=45, check=False)
        except Exception as exc:
            raise GptTraceUnavailable("ffmpeg is missing or could not decode this video.") from exc
        frame_bytes = width * height * 3
        available = len(result.stdout) // frame_bytes
        if available == 0:
            detail = result.stderr.decode("utf-8", errors="ignore")[-300:]
            raise ValueError("Could not decode enough video frames. " + detail)
        pixels = np.frombuffer(
            result.stdout[: available * frame_bytes], dtype=np.uint8
        ).reshape(available, height, width, 3)
        if available < count:
            pixels = np.concatenate(
                [pixels, np.repeat(pixels[-1:], count - available, axis=0)], axis=0
            )
        return pixels

    @staticmethod
    def _resize_short(frames: np.ndarray, short_side: int) -> np.ndarray:
        import cv2

        height, width = frames.shape[1:3]
        scale = short_side / min(height, width)
        new_width = max(short_side, int(round(width * scale)))
        new_height = max(short_side, int(round(height * scale)))
        interpolation = cv2.INTER_AREA if scale < 1 else cv2.INTER_CUBIC
        return np.stack([
            cv2.resize(np.ascontiguousarray(frame), (new_width, new_height), interpolation=interpolation)
            for frame in frames
        ])

    def _sample(self, path: str) -> tuple[np.ndarray, dict[str, Any]]:
        self._load()
        cfg = self._config or {}
        resolution = int(cfg.get("res", 448))
        total_frames = int(cfg.get("T", 16))
        native_frames = int(cfg.get("td", 8))
        sampled_fps = float(cfg.get("fps_s", 4.0))
        duration, fps, width, height = self._probe(path)
        if width <= 0 or height <= 0:
            raise ValueError("This video has no readable video stream.")
        fps = fps or float(cfg.get("fps", 8.0))
        effective_duration = min(duration or (total_frames / fps), float(self.max_seconds))
        native_start = 0.5 * max(0.0, effective_duration - native_frames / fps - 0.1)
        sampled_count = total_frames - native_frames
        sampled_start = 0.5 * max(0.0, effective_duration - sampled_count / sampled_fps)
        scaled_width, scaled_height = self._scaled_dimensions(width, height, resolution)
        native = self._read_frames(
            path, native_frames, native_start, None, scaled_width, scaled_height
        )
        sampled = self._read_frames(
            path, sampled_count, sampled_start, sampled_fps, scaled_width, scaled_height
        )
        if native.shape[1:] != sampled.shape[1:]:
            raise ValueError("Video frame dimensions changed while sampling.")
        frames = np.concatenate([native, sampled], axis=0)
        frame_height, frame_width = frames.shape[1:3]
        if frame_height < resolution or frame_width < resolution:
            frames = self._resize_short(frames, resolution)
            frame_height, frame_width = frames.shape[1:3]
        top = (frame_height - resolution) // 2
        left = (frame_width - resolution) // 2
        crop = np.ascontiguousarray(
            frames[:, top:top + resolution, left:left + resolution, :]
        )
        if crop.shape != (total_frames, resolution, resolution, 3):
            raise ValueError("Video sampling did not produce the expected 16-frame tensor.")
        return crop, {
            "source_duration_seconds": round(duration, 3),
            "analyzed_window_seconds": round(effective_duration, 3),
            "source_fps": round(fps, 3),
            "frames_analyzed": total_frames,
            "sample_pattern": "8 native-fps consecutive frames + 8 frames sampled at 4 fps, centred in the analyzed window",
            "resolution": resolution,
        }

    def analyze_video_bytes(self, data: bytes, max_seconds: int | None = None) -> dict[str, Any]:
        if not data:
            raise ValueError("The selected video is empty.")
        self._load()
        old_limit = self.max_seconds
        if max_seconds is not None:
            self.max_seconds = max(1, int(max_seconds))
        temp_path = None
        try:
            with tempfile.NamedTemporaryFile(suffix=".mp4", delete=False) as handle:
                handle.write(data)
                temp_path = handle.name
            frame_tensor, frame_info = self._sample(temp_path)
            output = self._session.run(None, {"frames": frame_tensor[None, ...]})
            if len(output) < 2:
                raise GptTraceUnavailable("GPTTrace ONNX returned an unexpected output schema.")
            clip_logit = float(np.asarray(output[0]).reshape(-1)[0])
            frame_logits = np.asarray(output[1]).reshape(-1)
            if frame_logits.size != frame_info["frames_analyzed"]:
                raise GptTraceUnavailable("GPTTrace ONNX returned an unexpected frame-logit count.")
            frame_logit = float(np.median(frame_logits))
            mix_logit = 0.5 * (clip_logit + frame_logit)
            primary = str(self._config.get("primary", "frames"))
            values = {"frames": frame_logit, "clip": clip_logit, "mix": mix_logit}
            score = values.get(primary, frame_logit)
            thresholds = (self._config.get("thresholds") or {}).get(primary, {})
            served_threshold = float(thresholds.get("served", 2.0797))
            balanced_threshold = float(thresholds.get("balanced", -0.0452))
            return {
                "provider": "Local GPTTrace v8",
                "model_id": self.REPO_ID,
                "status": "completed",
                "task": "fully AI-generated video detection",
                "primary_score_name": primary,
                "primary_logit": round(score, 6),
                "frame_median_logit": round(frame_logit, 6),
                "clip_logit": round(clip_logit, 6),
                "mix_logit": round(mix_logit, 6),
                "served_threshold": served_threshold,
                "balanced_threshold": balanced_threshold,
                "ai_at_served": bool(score > served_threshold),
                "ai_at_balanced": bool(score > balanced_threshold),
                "logits_are_probabilities": False,
                "license": "CC BY-SA 4.0",
                "scope": "Fully AI-generated video; not a reliable detector of classic face swaps, face reenactment, partial edits, voice cloning or lip-sync.",
                **frame_info,
            }
        except GptTraceUnavailable:
            raise
        except ValueError:
            raise
        except Exception as exc:
            raise GptTraceUnavailable("GPTTrace video inference failed.") from exc
        finally:
            self.max_seconds = old_limit
            if temp_path:
                try:
                    os.unlink(temp_path)
                except OSError:
                    pass


gpttrace_video_detector = GptTraceVideoDetector()
