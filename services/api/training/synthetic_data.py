"""Generate non-identifiable synthetic media for PRISM research and evaluation.

No real faces, voices, recordings, identifiers or user content are imported.
"""
from __future__ import annotations

import io
import math
import os
import shutil
import subprocess
import tempfile
from functools import lru_cache

import numpy as np
import soundfile as sf
from scipy.signal import butter, sosfiltfilt
from PIL import Image, ImageDraw, ImageFilter


PALETTES = [
    ((238, 190, 155), (75, 49, 42)),
    ((178, 129, 98), (37, 29, 27)),
    ((116, 78, 63), (24, 24, 31)),
    ((216, 170, 132), (90, 72, 50)),
]


def make_avatar(rng: np.random.Generator, palette_index: int | None = None) -> Image.Image:
    palette_index = int(rng.integers(0, len(PALETTES))) if palette_index is None else palette_index
    skin, hair = PALETTES[palette_index]
    bg = tuple(int(x) for x in rng.integers(25, 225, 3))
    image = Image.new("RGB", (128, 128), bg)
    draw = ImageDraw.Draw(image)
    # Stylized flat illustration, not a photograph or a likeness of a person.
    draw.ellipse((15, 10, 113, 126), fill=hair)
    face = tuple(int(np.clip(c + rng.normal(0, 9), 0, 255)) for c in skin)
    draw.ellipse((25, 21, 103, 119), fill=face)
    eye_y = int(rng.integers(55, 65))
    eye_dx = int(rng.integers(17, 22))
    for cx in (64 - eye_dx, 64 + eye_dx):
        draw.ellipse((cx - 5, eye_y - 3, cx + 5, eye_y + 4), fill=(245, 245, 240))
        draw.ellipse((cx - 2, eye_y - 2, cx + 2, eye_y + 3), fill=(30, 34, 42))
    draw.line((64, 62, 59 + int(rng.integers(-2, 3)), 83), fill=(95, 60, 49), width=2)
    mouth_y = int(rng.integers(91, 98))
    draw.arc((48, mouth_y - 5, 80, mouth_y + 9), 10, 170, fill=(105, 35, 48), width=3)
    if rng.random() < 0.5:
        draw.arc((20, 9, 108, 82), 185, 355, fill=hair, width=9)
    if rng.random() < 0.3:
        draw.arc((31, 75, 97, 123), 5, 175, fill=(185, 90, 90), width=2)
    if rng.random() < 0.4:
        draw.ellipse((34, 69, 43, 73), fill=(220, 110, 110))
        draw.ellipse((85, 69, 94, 73), fill=(220, 110, 110))
    if rng.random() < 0.5:
        image = image.filter(ImageFilter.GaussianBlur(radius=float(rng.uniform(0, 0.45))))
    return image


def manipulate_avatar(image: Image.Image, rng: np.random.Generator) -> Image.Image:
    """Apply subtle synthetic compositing/warp operations to an illustrated avatar."""
    out = image.copy()
    mode = int(rng.integers(0, 5))
    if mode == 0:
        patch = out.crop((39, 51, 60, 72)).transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        mask = Image.new("L", patch.size, 0)
        ImageDraw.Draw(mask).ellipse((1, 1, patch.width - 2, patch.height - 2), fill=210)
        out.paste(patch, (65 + int(rng.integers(-2, 3)), 50 + int(rng.integers(-2, 3))), mask)
    elif mode == 1:
        patch = out.crop((45, 86, 83, 107)).resize((42, 18), Image.Resampling.BICUBIC)
        out.paste(patch, (43 + int(rng.integers(-2, 3)), 87 + int(rng.integers(-2, 3))))
    elif mode == 2:
        patch = out.crop((38, 49, 89, 76)).filter(ImageFilter.GaussianBlur(0.35))
        out.paste(patch, (39 + int(rng.integers(-2, 3)), 48 + int(rng.integers(-2, 3))))
    elif mode == 3:
        patch = np.asarray(out.crop((40, 45, 88, 88))).astype(np.int16)
        tint = np.asarray([rng.integers(-13, 14), rng.integers(-10, 11), rng.integers(-12, 13)])
        patch = np.clip(patch + tint, 0, 255).astype(np.uint8)
        out.paste(Image.fromarray(patch).filter(ImageFilter.GaussianBlur(0.55)), (40, 45))
    else:
        patch = out.crop((48, 84, 82, 107)).transpose(Image.Transpose.FLIP_TOP_BOTTOM)
        out.paste(patch, (47 + int(rng.integers(-1, 2)), 84 + int(rng.integers(-1, 2))))
    return out


def postprocess_avatar(image: Image.Image, rng: np.random.Generator) -> Image.Image:
    """Apply the same benign delivery pipeline to controls and manipulated samples."""
    quality = int(rng.integers(48, 94))
    scale = float(rng.uniform(0.88, 1.12))
    target = max(80, min(160, int(128 * scale)))
    resized = image.resize((target, target), Image.Resampling.BICUBIC).resize((128, 128), Image.Resampling.BICUBIC)
    buffer = io.BytesIO()
    resized.save(buffer, format="JPEG", quality=quality, optimize=True)
    buffer.seek(0)
    with Image.open(buffer) as decoded:
        return decoded.convert("RGB")


def make_video_frames(rng: np.random.Generator, manipulated: bool, palette_index: int | None = None):
    """Create short animated-avatar clips with matched benign delivery transforms."""
    base = make_avatar(rng, palette_index)
    frames = []
    for i in range(8):
        frame = base.copy()
        draw = ImageDraw.Draw(frame)
        open_amount = int(2 + 4 * (0.5 + 0.5 * math.sin(i * math.pi / 3.5)))
        draw.ellipse((55, 91, 73, 91 + open_amount), fill=(110, 35, 48))
        dx = int(round(1.2 * math.sin(i * math.pi / 4)))
        if dx:
            shifted = Image.new("RGB", frame.size, tuple(int(v) for v in np.asarray(frame).mean(axis=(0, 1))))
            shifted.paste(frame.crop((max(0, -dx), 0, min(128, 128 - dx), 128)), (max(0, dx), 0))
            frame = shifted
        if manipulated and i in (2, 5):
            draw = ImageDraw.Draw(frame)
            altered = int(rng.integers(2, 10))
            draw.ellipse((54 + int(rng.integers(-2, 3)), 90, 74, 91 + altered), fill=(110, 35, 48))
            eye_patch = frame.crop((41, 52, 60, 70)).transpose(Image.Transpose.FLIP_LEFT_RIGHT)
            frame.paste(eye_patch, (68 + int(rng.integers(-2, 3)), 52))
        if manipulated and i == 6:
            cheek = frame.crop((76, 73, 93, 91)).rotate(float(rng.uniform(-3, 3)), resample=Image.Resampling.BICUBIC)
            frame.paste(cheek, (77 + int(rng.integers(-2, 3)), 73))
        frame = postprocess_avatar(frame, rng)
        frames.append(np.asarray(frame))
    return frames


@lru_cache(maxsize=48)
def _cached_espeak_render(voice: str, pitch_band: str):
    """Cache deterministic synthetic TTS bases; random transformations happen after lookup."""
    executable = shutil.which("espeak-ng") or shutil.which("espeak")
    if not executable:
        return None
    phrases = {
        "en-us": "Your account needs a security review. Check the request using the official app.",
        "en-gb": "A delivery update is available. Do not pay an unexpected fee from a message.",
        "en-sc": "Please verify this announcement with the organisation using a known number.",
        "hi": "आपका खाता सुरक्षित है या नहीं, इसकी जाँच आधिकारिक ऐप से करें।",
        "bn": "আপনার অ্যাকাউন্ট যাচাই করতে হলে অফিসিয়াল অ্যাপ ব্যবহার করুন।",
        "mr": "तुमचे खाते तपासण्यासाठी अधिकृत अ‍ॅप वापरा.",
    }
    pitch = {"low": 38, "mid": 52, "high": 66}[pitch_band]
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as handle:
        path = handle.name
    try:
        result = subprocess.run(
            [executable, "-v", voice, "-p", str(pitch), "-s", "162", "-a", "175", "-w", path, phrases[voice]],
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=20, check=False,
        )
        if result.returncode != 0 or not os.path.exists(path) or os.path.getsize(path) < 1000:
            return None
        audio, sample_rate = sf.read(path, dtype="float32", always_2d=False)
        if audio.ndim == 2:
            audio = audio.mean(axis=1)
        audio = np.asarray(audio, dtype=np.float32)
        audio.setflags(write=False)
        return audio, int(sample_rate), voice.split("-")[0]
    except Exception:
        return None
    finally:
        try:
            os.unlink(path)
        except OSError:
            pass


def _espeak_render(rng: np.random.Generator, pitch_band: str):
    voices = ["en-us", "en-gb", "en-sc", "hi", "bn", "mr"]
    voice = voices[int(rng.integers(0, len(voices)))]
    cached = _cached_espeak_render(voice, pitch_band)
    if cached is None:
        return None
    signal, sample_rate, language_group = cached
    return signal.copy(), sample_rate, language_group


def _convert_synthetic_voice(signal: np.ndarray, sample_rate: int, rng: np.random.Generator) -> np.ndarray:
    """Apply synthetic-to-synthetic transformations; this never clones a real person."""
    converted = np.asarray(signal, dtype=np.float32).copy()
    factor = float(rng.uniform(0.88, 1.14))
    indices = np.arange(0, len(converted), factor, dtype=np.float64)
    if len(indices) > 4:
        resampled = np.interp(indices, np.arange(len(converted)), converted)
        converted = np.interp(
            np.linspace(0, len(resampled) - 1, len(signal)),
            np.arange(len(resampled)), resampled,
        ).astype(np.float32)
    if rng.random() < 0.8:
        low, high = sorted((float(rng.uniform(180, 420)), float(rng.uniform(2600, 5200))))
        sos = butter(2, [low, min(high, sample_rate * 0.45)], btype="bandpass", fs=sample_rate, output="sos")
        converted = sosfiltfilt(sos, converted).astype(np.float32)
    if rng.random() < 0.75:
        levels = int(rng.choice([16, 24, 32, 48, 64]))
        converted = np.round(converted * levels) / levels
    if rng.random() < 0.65 and len(converted) > sample_rate:
        cut = int(rng.integers(sample_rate // 3, len(converted) - sample_rate // 3))
        width = int(rng.integers(25, 110))
        converted[cut:cut + width] = np.roll(converted[cut:cut + width], int(rng.integers(5, width)))
    if rng.random() < 0.6:
        converted += rng.normal(0, rng.uniform(0.0005, 0.008), len(converted)).astype(np.float32)
    converted = np.nan_to_num(converted)
    converted /= np.max(np.abs(converted)) + 1e-8
    return converted.astype(np.float32)


def make_speech_like_audio(rng: np.random.Generator, pitch_band: str | None = None, manipulated: bool = False, duration: float = 2.2):
    sample_rate = 16000
    if pitch_band is None:
        pitch_band = str(rng.choice(["low", "mid", "high"]))
    rendered = _espeak_render(rng, pitch_band)
    if rendered is not None:
        signal, sample_rate, language_group = rendered
        signal = signal[: sample_rate * 8]
        if len(signal) < sample_rate // 2:
            signal = np.pad(signal, (0, sample_rate // 2 - len(signal)))
        signal = signal / (np.max(np.abs(signal)) + 1e-8)
        # Both classes receive benign capture-channel variation.
        if rng.random() < 0.7:
            signal = signal * float(rng.uniform(0.82, 1.0))
        if rng.random() < 0.55:
            signal = signal + rng.normal(0, rng.uniform(0.0002, 0.0025), len(signal)).astype(np.float32)
        if rng.random() < 0.45:
            levels = int(rng.choice([128, 192, 256]))
            signal = np.round(signal * levels) / levels
        if manipulated:
            signal = _convert_synthetic_voice(signal, sample_rate, rng)
        signal = np.asarray(signal, dtype=np.float32)
        signal /= np.max(np.abs(signal)) + 1e-8
        return signal, sample_rate, language_group

    # Procedural speech-like fallback for environments without eSpeak.
    n = int(sample_rate * duration)
    t = np.arange(n, dtype=np.float32) / sample_rate
    f0_base = {"low": 105.0, "mid": 155.0, "high": 215.0}[pitch_band]
    f0 = f0_base + 4.5 * np.sin(2 * np.pi * 1.7 * t) + 2.0 * np.sin(2 * np.pi * 3.1 * t + 0.7)
    centers = np.linspace(0.16, duration - 0.15, 6) + rng.normal(0, 0.035, 6)
    envelope = np.zeros_like(t)
    for center in centers:
        width = rng.uniform(0.045, 0.10)
        envelope += np.exp(-0.5 * ((t - center) / width) ** 2)
    envelope = np.clip(envelope, 0, 1.0)
    phase = 2 * np.pi * np.cumsum(f0) / sample_rate
    signal = np.zeros_like(t)
    for harmonic in range(1, 13):
        weight = (
            0.65 * np.exp(-0.5 * ((harmonic * f0_base - 650) / 430) ** 2)
            + 0.42 * np.exp(-0.5 * ((harmonic * f0_base - 1450) / 650) ** 2)
            + 0.24 * np.exp(-0.5 * ((harmonic * f0_base - 2500) / 850) ** 2)
        )
        signal += weight * np.sin(harmonic * phase + rng.normal(0, 0.02)) / harmonic
    signal *= envelope
    signal += rng.normal(0, 0.008, n).astype(np.float32)
    signal /= np.max(np.abs(signal)) + 1e-8
    if manipulated:
        signal = _convert_synthetic_voice(signal, sample_rate, rng)
    return signal.astype(np.float32), sample_rate, "synthetic_fallback"
