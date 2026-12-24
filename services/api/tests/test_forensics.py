import io
import tempfile
from pathlib import Path

import cv2
import numpy as np
import soundfile as sf
from fastapi.testclient import TestClient
from PIL import Image

from app.main import app
from app.forensics.features import audio_features_from_bytes, image_features_from_bytes, video_features_from_frames
from app.forensics.runtime import engine
from training.synthetic_data import make_avatar, make_speech_like_audio, make_video_frames, manipulate_avatar, postprocess_avatar

client = TestClient(app)


def png_bytes(image):
    output = io.BytesIO()
    image.save(output, format="PNG")
    return output.getvalue()


def wav_bytes(samples, rate):
    output = io.BytesIO()
    sf.write(output, samples, rate, format="WAV")
    return output.getvalue()


def test_model_assets_are_synthetic_only():
    assert engine.ready
    assert engine.payload["data_policy"].startswith("synthetic-only")
    assert set(engine.payload["models"]) == {"image", "video", "audio"}
    card = Path(__file__).resolve().parents[1] / "models" / "forensics_model_card.json"
    assert '"real_personal_data": false' in card.read_text(encoding="utf-8")


def test_image_forensics_requires_consent():
    payload = png_bytes(make_avatar(np.random.default_rng(4)))
    response = client.post("/v1/forensics/image", files={"file": ("x.png", payload, "image/png")}, data={"consent": "false"})
    assert response.status_code == 403


def test_image_forensics_returns_explainable_signal():
    rng = np.random.default_rng(8)
    image = manipulate_avatar(make_avatar(rng), np.random.default_rng(9))
    response = client.post("/v1/forensics/image", files={"file": ("x.png", png_bytes(image), "image/png")}, data={"consent": "true"})
    assert response.status_code == 200
    body = response.json()
    assert body["modality"] == "image"
    assert body["status"] in {"manipulation_indicators_found", "no_known_indicators_found", "inconclusive"}
    assert body["explanations"]
    assert body["privacy"]["raw_media_retained"] is False


def test_audio_feature_and_forensics_route():
    signal, rate, _ = make_speech_like_audio(np.random.default_rng(101), manipulated=True)
    payload = wav_bytes(signal, rate)
    assert np.isfinite(audio_features_from_bytes(payload)).all()
    response = client.post("/v1/forensics/audio", files={"file": ("voice.wav", payload, "audio/wav")}, data={"consent": "true"})
    assert response.status_code == 200
    assert response.json()["modality"] == "audio"


def test_video_feature_vector_is_finite():
    frames = make_video_frames(np.random.default_rng(25), manipulated=True)
    vector = video_features_from_frames(frames)
    assert vector.shape == (12,)
    assert np.isfinite(vector).all()


def test_visual_search_requires_separate_consent():
    payload = png_bytes(make_avatar(np.random.default_rng(44)))
    response = client.post("/v1/visual-search/image", files={"file": ("x.png", payload, "image/png")}, data={"consent": "false"})
    assert response.status_code == 403


def test_capabilities_disclose_policy():
    payload = client.get("/v1/capabilities").json()
    assert payload["media_forensics"]["training_policy"] == "synthetic_only_no_real_personal_data"
    assert payload["privacy"]["explicit_consent_required"] is True
    assert payload["video_search_mode"] == "sampled_keyframes_only"
