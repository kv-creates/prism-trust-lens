"""Deterministic feature extraction for PRISM's synthetic-only forensic models.

These features are screening signals, not proof of authenticity. The training
corpus contains generated avatars, generated animation and generated speech only.
"""
from __future__ import annotations

import io
import os
import tempfile
from typing import Iterable

import cv2
import numpy as np
import soundfile as sf
from PIL import Image
from scipy.signal import resample_poly

IMAGE_FEATURES = [
    "ela_mean", "ela_std", "ela_p95", "noise_mad", "high_frequency_ratio",
    "edge_density", "edge_strength_std", "symmetry_error", "patch_variance_cv",
    "block_boundary_ratio", "chroma_std", "channel_correlation",
]
VIDEO_FEATURES = [
    "frame_delta_mean", "frame_delta_std", "frame_delta_p95",
    "second_order_motion", "regional_motion_spread", "regional_motion_max",
    "duplicate_frame_ratio", "edge_temporal_variation", "luma_temporal_variation",
    "flicker_ratio", "frame_texture_variation", "motion_smoothness",
]
AUDIO_FEATURES = [
    "rms_mean", "rms_std", "zero_crossing_mean", "spectral_centroid_mean",
    "spectral_centroid_std", "spectral_flatness_mean", "spectral_entropy_mean",
    "spectral_rolloff_mean", "high_frequency_ratio", "spectral_flux_mean",
    "harmonicity_proxy", "amplitude_quantization_ratio", "silence_ratio",
    "envelope_modulation", "spectral_variation",
]


def _as_rgb(image: Image.Image, size: int = 128) -> np.ndarray:
    image = image.convert("RGB")
    image.thumbnail((size, size), Image.Resampling.LANCZOS)
    canvas = Image.new("RGB", (size, size), (32, 36, 48))
    canvas.paste(image, ((size - image.width) // 2, (size - image.height) // 2))
    return np.asarray(canvas, dtype=np.float32) / 255.0


def image_features_from_rgb(rgb: np.ndarray) -> np.ndarray:
    rgb = np.asarray(rgb, dtype=np.float32)
    if rgb.max() > 1.5:
        rgb = rgb / 255.0
    rgb = cv2.resize(rgb, (128, 128), interpolation=cv2.INTER_AREA)
    gray = cv2.cvtColor(rgb, cv2.COLOR_RGB2GRAY)
    gray_u8 = np.clip(gray * 255.0, 0, 255).astype(np.uint8)

    # Recompression error analysis is only one signal; both training labels
    # receive the same benign compression in the synthetic data pipeline.
    buffer = io.BytesIO()
    Image.fromarray(np.clip(rgb * 255.0, 0, 255).astype(np.uint8)).save(
        buffer, format="JPEG", quality=82, optimize=True
    )
    buffer.seek(0)
    with Image.open(buffer) as recompressed_image:
        recompressed = _as_rgb(recompressed_image)
    ela = np.mean(np.abs(rgb - recompressed), axis=2)

    blur = cv2.GaussianBlur(gray, (5, 5), 0)
    residual = gray - blur
    gx = cv2.Sobel(gray, cv2.CV_32F, 1, 0, ksize=3)
    gy = cv2.Sobel(gray, cv2.CV_32F, 0, 1, ksize=3)
    edges = np.sqrt(gx * gx + gy * gy)
    spectrum = np.abs(np.fft.rfft2(gray)) ** 2
    freq_h, freq_w = spectrum.shape
    high = spectrum[int(freq_h * 0.45):, int(freq_w * 0.45):].sum()
    total = spectrum.sum() + 1e-9

    left = gray[:, :64]
    right = np.fliplr(gray[:, 64:])
    symmetry_error = np.mean(np.abs(left - right))

    patch_vars = []
    for y in range(0, 128, 16):
        for x in range(0, 128, 16):
            patch_vars.append(float(np.var(gray[y:y + 16, x:x + 16])))
    patch_vars = np.asarray(patch_vars)

    vertical = np.abs(np.diff(gray, axis=1))
    boundary = vertical[:, 7::8].mean() if vertical.shape[1] >= 8 else 0.0
    non_boundary = np.delete(vertical, np.arange(7, vertical.shape[1], 8), axis=1).mean() + 1e-8

    channels = [rgb[..., i].reshape(-1) for i in range(3)]
    corr = np.corrcoef(channels)
    channel_corr = np.nanmean(np.abs(corr[np.triu_indices(3, 1)]))
    chroma_std = float(np.std(rgb - rgb.mean(axis=2, keepdims=True)))

    return np.asarray([
        np.mean(ela), np.std(ela), np.percentile(ela, 95),
        np.median(np.abs(residual - np.median(residual))),
        high / total, np.mean(edges > 0.08), np.std(edges), symmetry_error,
        np.std(patch_vars) / (np.mean(patch_vars) + 1e-8), boundary / non_boundary,
        chroma_std, channel_corr,
    ], dtype=np.float64)


def image_features_from_bytes(data: bytes) -> np.ndarray:
    try:
        with Image.open(io.BytesIO(data)) as image:
            return image_features_from_rgb(_as_rgb(image))
    except Exception as exc:
        raise ValueError("The image could not be decoded. Use PNG or JPEG.") from exc


def _gray_frame(frame: np.ndarray) -> np.ndarray:
    frame = cv2.resize(frame, (96, 96), interpolation=cv2.INTER_AREA)
    if frame.ndim == 3:
        frame = cv2.cvtColor(frame, cv2.COLOR_BGR2GRAY)
    return frame.astype(np.float32) / 255.0


def video_features_from_frames(frames: Iterable[np.ndarray]) -> np.ndarray:
    normalized = [_gray_frame(frame) for frame in frames]
    if len(normalized) < 3:
        raise ValueError("A video needs at least three readable frames.")
    stack = np.stack(normalized[:12], axis=0)
    diffs = np.abs(np.diff(stack, axis=0))
    second = np.abs(np.diff(diffs, axis=0))
    regional = []
    for diff in diffs:
        for y in range(0, 96, 24):
            for x in range(0, 96, 24):
                regional.append(float(np.mean(diff[y:y + 24, x:x + 24])))
    regional = np.asarray(regional)
    dupes = np.mean(np.mean(diffs, axis=(1, 2)) < 0.0015)
    edge_stack = np.stack([
        cv2.Canny((frame * 255).astype(np.uint8), 50, 110).astype(np.float32) / 255.0
        for frame in stack
    ])
    edge_var = np.mean(np.std(edge_stack, axis=0))
    luma_var = np.mean(np.std(stack, axis=0))
    frame_texture = np.asarray([np.std(cv2.Laplacian(f, cv2.CV_32F)) for f in stack])
    mean_delta = np.mean(diffs, axis=(1, 2))
    smoothness = np.mean(np.abs(np.diff(mean_delta))) if len(mean_delta) > 1 else 0.0
    flicker = np.mean(np.max(diffs, axis=(1, 2)) / (np.mean(diffs, axis=(1, 2)) + 1e-8))
    return np.asarray([
        np.mean(diffs), np.std(diffs), np.percentile(diffs, 95),
        np.mean(second), np.std(regional), np.percentile(regional, 95),
        dupes, edge_var, luma_var, flicker, np.std(frame_texture), smoothness,
    ], dtype=np.float64)


def video_features_from_bytes(data: bytes, max_seconds: float = 30.0) -> np.ndarray:
    if not data:
        raise ValueError("The video is empty.")
    with tempfile.NamedTemporaryFile(suffix=".mp4", delete=False) as handle:
        handle.write(data)
        path = handle.name
    capture = None
    try:
        capture = cv2.VideoCapture(path)
        if not capture.isOpened():
            raise ValueError("The video format could not be decoded. Try MP4/H.264.")
        fps = capture.get(cv2.CAP_PROP_FPS) or 25.0
        frame_count = int(capture.get(cv2.CAP_PROP_FRAME_COUNT) or 0)
        duration = min(frame_count / max(fps, 1.0), max_seconds)
        times = np.linspace(0.0, max(duration - 0.05, 0.0), 8)
        frames = []
        for second in times:
            capture.set(cv2.CAP_PROP_POS_MSEC, float(second * 1000))
            ok, frame = capture.read()
            if ok and frame is not None:
                frames.append(frame)
        if len(frames) < 3:
            raise ValueError("Fewer than three readable video frames were found.")
        return video_features_from_frames(frames)
    finally:
        if capture is not None:
            capture.release()
        try:
            os.unlink(path)
        except OSError:
            pass


def audio_features_from_samples(samples: np.ndarray, sample_rate: int) -> np.ndarray:
    x = np.asarray(samples, dtype=np.float32)
    if x.ndim == 2:
        x = x.mean(axis=1)
    if x.size < int(sample_rate * 0.4):
        raise ValueError("Audio must contain at least 0.4 seconds of speech.")
    x = np.nan_to_num(x)
    if sample_rate != 16000:
        divisor = np.gcd(sample_rate, 16000)
        x = resample_poly(x, 16000 // divisor, sample_rate // divisor).astype(np.float32)
        sample_rate = 16000
    x = x[: sample_rate * 12]
    peak = float(np.max(np.abs(x))) + 1e-8
    x = x / peak

    win = 400
    hop = 160
    if len(x) < win:
        x = np.pad(x, (0, win - len(x)))
    frames = np.stack([x[i:i + win] for i in range(0, len(x) - win + 1, hop)])
    window = np.hanning(win).astype(np.float32)
    spec = np.abs(np.fft.rfft(frames * window, n=512, axis=1)) + 1e-8
    power = spec ** 2
    freqs = np.fft.rfftfreq(512, 1 / sample_rate)
    sums = power.sum(axis=1) + 1e-8
    centroid = (power * freqs[None, :]).sum(axis=1) / sums
    flatness = np.exp(np.mean(np.log(power), axis=1)) / (np.mean(power, axis=1) + 1e-8)
    normalized = power / sums[:, None]
    entropy = -(normalized * np.log(normalized + 1e-8)).sum(axis=1) / np.log(power.shape[1])
    cdf = np.cumsum(normalized, axis=1)
    rolloff = freqs[np.argmax(cdf >= 0.85, axis=1)]
    high_ratio = power[:, freqs > 4000].sum() / (power.sum() + 1e-8)
    flux = np.mean(np.maximum(0.0, np.diff(normalized, axis=0)) ** 2) if len(normalized) > 1 else 0.0
    rms = np.sqrt(np.mean(frames ** 2, axis=1) + 1e-9)
    zcr = np.mean(np.abs(np.diff(np.signbit(frames), axis=1)), axis=1)
    # Vectorized normalized autocorrelation proxy around voiced-speech periods.
    sampled_frames = frames[:: max(1, len(frames) // 24)]
    ac_scores = []
    for lag in range(60, 201, 10):
        left = sampled_frames[:, :-lag]
        right = sampled_frames[:, lag:]
        numerator = np.sum(left * right, axis=1)
        denominator = np.sqrt(np.sum(left * left, axis=1) * np.sum(right * right, axis=1)) + 1e-8
        ac_scores.append(numerator / denominator)
    ac = np.max(np.stack(ac_scores, axis=1), axis=1)
    unique_ratio = len(np.unique(np.round(x, 4))) / max(1, len(x))
    envelope = np.convolve(np.abs(x), np.ones(320) / 320, mode="valid")[::160]
    silence = np.mean(rms < 0.012)
    modulation = np.std(np.diff(envelope)) / (np.mean(envelope) + 1e-8) if len(envelope) > 1 else 0.0
    return np.asarray([
        np.mean(rms), np.std(rms), np.mean(zcr), np.mean(centroid), np.std(centroid),
        np.mean(flatness), np.mean(entropy), np.mean(rolloff), high_ratio,
        flux, np.mean(ac), 1.0 - unique_ratio, silence, modulation,
        np.mean(np.std(normalized, axis=0)),
    ], dtype=np.float64)


def audio_features_from_bytes(data: bytes) -> np.ndarray:
    try:
        samples, sample_rate = sf.read(io.BytesIO(data), dtype="float32", always_2d=False)
    except Exception as exc:
        raise ValueError("Audio decoding failed. Use WAV, FLAC or OGG audio.") from exc
    return audio_features_from_samples(samples, int(sample_rate))
