"""Local Imager-1-Pro AI-generated media detector.

The model is downloaded into the service image at build time and inferred locally.
For video, this class scores sampled frames; it is not a face-swap or audio detector.
"""
from __future__ import annotations

import io
import os
import threading
from typing import Any

from PIL import Image


class LocalDetectorUnavailable(RuntimeError):
    pass


class ImagerLocalDetector:
    def __init__(self, model_id: str | None = None, model_path: str | None = None):
        self.model_id = model_id or os.getenv("PRISM_LOCAL_MODEL_ID", "Imagers/imager-1-pro")
        self.model_path = model_path or os.getenv("PRISM_LOCAL_MODEL_PATH", "").strip()
        self._processor = None
        self._model = None
        self._torch = None
        self._device = None
        self._lock = threading.Lock()
        self._load_error: str | None = None

    @property
    def configured(self) -> bool:
        return True

    def _load(self) -> None:
        if self._model is not None:
            return
        with self._lock:
            if self._model is not None:
                return
            if self._load_error:
                raise LocalDetectorUnavailable(self._load_error)
            try:
                import torch
                from transformers import AutoImageProcessor, AutoModelForImageClassification

                torch.set_num_threads(max(1, min(4, os.cpu_count() or 1)))
                source = self.model_path if self.model_path else self.model_id
                self._device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
                self._processor = AutoImageProcessor.from_pretrained(source, local_files_only=bool(self.model_path))
                self._model = AutoModelForImageClassification.from_pretrained(
                    source, local_files_only=bool(self.model_path)
                ).to(self._device)
                self._model.eval()
                self._torch = torch
            except Exception as exc:
                self._load_error = "Local Imager model assets or runtime dependencies are unavailable."
                raise LocalDetectorUnavailable(self._load_error) from exc

    def analyze_images(self, images: list[bytes]) -> dict[str, Any]:
        if not images:
            raise ValueError("No readable image frames were supplied.")
        self._load()
        try:
            pil_images = []
            for content in images:
                with Image.open(io.BytesIO(content)) as image:
                    pil_images.append(image.convert("RGB"))
            inputs = self._processor(images=pil_images, return_tensors="pt")
            inputs = {key: value.to(self._device) for key, value in inputs.items()}
            with self._torch.inference_mode():
                logits = self._model(**inputs).logits
                probabilities = self._torch.softmax(logits, dim=-1).detach().cpu().tolist()
            id2label = getattr(self._model.config, "id2label", {}) or {}
            ai_index = None
            for index in range(len(probabilities[0])):
                label = str(id2label.get(index, id2label.get(str(index), ""))).lower()
                if any(token in label for token in ("fake", "ai", "synthetic", "generated")):
                    ai_index = index
                    break
            if ai_index is None:
                ai_index = 1 if len(probabilities[0]) > 1 else 0
            scores = [round(float(row[ai_index]), 6) for row in probabilities]
            return {
                "provider": "Local Imager-1-Pro",
                "model_id": self.model_id,
                "status": "completed",
                "task": "AI-generated image/frame detection",
                "ai_generated_score": round(sum(scores) / len(scores), 6),
                "maximum_frame_score": max(scores),
                "frames_analyzed": len(scores),
                "per_frame_scores": scores,
                "device": str(self._device),
                "scope": "AI-generated image detection. Video uses sampled frames only; face swaps, audio and lip-sync are not classified by this model.",
            }
        except LocalDetectorUnavailable:
            raise
        except Exception as exc:
            raise LocalDetectorUnavailable("Local Imager model inference failed.") from exc


local_imager_detector = ImagerLocalDetector()
