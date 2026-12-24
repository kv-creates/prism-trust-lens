import io

from fastapi.testclient import TestClient
import pytest
from PIL import Image

import app.main as api
from app.forensics.local_imager import LocalDetectorUnavailable

client = TestClient(api.app)


def png_bytes():
    output = io.BytesIO()
    Image.new("RGB", (64, 64), (120, 130, 140)).save(output, format="PNG")
    return output.getvalue()


def fake_local_result(images):
    return {
        "provider": "Local Imager-1-Pro",
        "status": "completed",
        "task": "AI-generated image/frame detection",
        "ai_generated_score": 0.91,
        "maximum_frame_score": 0.93,
        "frames_analyzed": len(images),
        "scope": "AI-generation only; not face-swap or audio detection.",
    }


async def fake_provenance(media, filename, mime_type):
    return {
        "provider": "isGenAI",
        "status": "completed",
        "label": "No known provenance record",
        "summary": "No decisive provenance signal was returned.",
        "evidence": [],
    }


def test_automatic_scan_requires_consent():
    response = client.post(
        "/v1/scan/image",
        files={"file": ("sample.png", png_bytes(), "image/png")},
        data={"consent": "false"},
    )
    assert response.status_code == 403


def test_automatic_image_scan_uses_local_detector(monkeypatch):
    monkeypatch.setattr(api.local_imager_detector, "analyze_images", fake_local_result)
    monkeypatch.setattr(api.provenance_client, "inspect_image", fake_provenance)
    response = client.post(
        "/v1/scan/image",
        files={"file": ("sample.png", png_bytes(), "image/png")},
        data={"consent": "true"},
    )
    assert response.status_code == 200
    body = response.json()
    assert body["detector"]["provider"] == "Local Imager-1-Pro"
    assert body["risk_level"] == "HIGH"
    assert body["local_detector"]["frames_analyzed"] == 1
    assert body["privacy"]["raw_media_retained_by_prism"] is False
    assert body["privacy"]["training_use_by_prism"] is False


def test_video_scan_uses_sampled_frames_not_a_fake_video_verdict(monkeypatch):
    from PIL import Image
    frame = io.BytesIO()
    Image.new("RGB", (64, 64), (100, 100, 100)).save(frame, format="JPEG")
    monkeypatch.setattr(api, "_extract_video_keyframes", lambda data, seconds, count: [(i, frame.getvalue()) for i in range(6)])
    monkeypatch.setattr(api.local_imager_detector, "analyze_images", fake_local_result)
    monkeypatch.setattr(
        api.gpttrace_video_detector,
        "analyze_video_bytes",
        lambda data, seconds: {
            "provider": "Local GPTTrace v8",
            "status": "completed",
            "primary_logit": 2.8,
            "served_threshold": 2.0797,
            "balanced_threshold": -0.0452,
            "ai_at_served": True,
            "ai_at_balanced": True,
            "frames_analyzed": 16,
            "logits_are_probabilities": False,
        },
    )
    response = client.post(
        "/v1/scan/video",
        files={"file": ("sample.mp4", b"not-a-real-video-decoder-is-mocked", "video/mp4")},
        data={"consent": "true"},
    )
    assert response.status_code == 200
    body = response.json()
    assert body["local_detector"]["frames_analyzed"] == 6
    assert body["modality"] == "video"
    assert body["risk_level"] == "HIGH"
    assert body["video_ai_detector"]["provider"] == "Local GPTTrace v8"
    assert body["video_ai_detector"]["logits_are_probabilities"] is False
    assert any("audio track" in item for item in body["limitations"])


def test_missing_model_returns_inconclusive_not_real(monkeypatch):
    def unavailable(images):
        raise LocalDetectorUnavailable("model weights are not installed")

    monkeypatch.setattr(api.local_imager_detector, "analyze_images", unavailable)
    monkeypatch.setattr(api.provenance_client, "inspect_image", fake_provenance)
    response = client.post(
        "/v1/scan/image",
        files={"file": ("sample.png", png_bytes(), "image/png")},
        data={"consent": "true"},
    )
    assert response.status_code == 200
    body = response.json()
    assert body["risk_level"] == "INCONCLUSIVE"
    assert body["verdict"] == "AUTHENTICITY NOT DETERMINED"


def test_capabilities_disclose_real_active_pipeline():
    payload = client.get("/v1/capabilities").json()
    assert payload["media_forensics"]["image"] == "local_imager_1_pro"
    assert payload["media_forensics"]["user_media_training"] is False
    assert payload["local_ai_image_detector"]["weights_license"] == "Apache-2.0"
    assert payload["local_ai_video_detector"]["weights_license"] == "CC BY-SA 4.0"
    assert payload["local_ai_video_detector"]["scope"].startswith("Fully AI-generated video")
    assert "cloud_multimodal_understanding" not in payload

@pytest.mark.asyncio
async def test_sightengine_image_response_parses_documented_type_fields(monkeypatch):
    from app.forensics.sightengine import SightengineClient

    class FakeResponse:
        def raise_for_status(self):
            return None

        def json(self):
            return {
                "status": "success",
                "request": {"id": "req_image", "operations": 2},
                "type": {"ai_generated": 0.81, "deepfake": 0.12},
            }

    class FakeClient:
        def __init__(self, *args, **kwargs):
            pass

        async def __aenter__(self):
            return self

        async def __aexit__(self, *args):
            return None

        async def post(self, endpoint, data, files):
            assert endpoint.endswith("/check.json")
            assert data["models"] == "genai,deepfake"
            assert files["media"][1] == b"pixels"
            return FakeResponse()

    import app.forensics.sightengine as sightengine
    monkeypatch.setattr(sightengine.httpx, "AsyncClient", FakeClient)
    client = SightengineClient("user", "secret")
    result = await client.analyze("image", b"pixels", "image.jpg", "image/jpeg")
    assert result["ai_generated_score"] == 0.81
    assert result["deepfake_score"] == 0.12
    assert result["frames_analyzed"] == 1


@pytest.mark.asyncio
async def test_sightengine_video_response_aggregates_frame_scores(monkeypatch):
    from app.forensics.sightengine import SightengineClient

    class FakeResponse:
        def raise_for_status(self):
            return None

        def json(self):
            return {
                "status": "success",
                "request": {"id": "req_video", "operations": 9},
                "data": {"frames": [
                    {"info": {"position": 0}, "type": {"ai_generated": 0.2, "deepfake": 0.1}},
                    {"info": {"position": 1}, "type": {"ai_generated": 0.7, "deepfake": 0.9}},
                ]},
            }

    class FakeClient:
        def __init__(self, *args, **kwargs):
            pass

        async def __aenter__(self):
            return self

        async def __aexit__(self, *args):
            return None

        async def post(self, endpoint, data, files):
            assert endpoint.endswith("/video/check-sync.json")
            return FakeResponse()

    import app.forensics.sightengine as sightengine
    monkeypatch.setattr(sightengine.httpx, "AsyncClient", FakeClient)
    client = SightengineClient("user", "secret")
    result = await client.analyze("video", b"video", "clip.mp4", "video/mp4")
    assert result["ai_generated_score"] == 0.7
    assert result["deepfake_score"] == 0.9
    assert result["frames_analyzed"] == 2
    assert result["deepfake_frame_scores"] == [0.1, 0.9]


def test_gpttrace_uses_publisher_thresholds_and_logit_semantics():
    import numpy as np
    from app.forensics.gpttrace_video import GptTraceVideoDetector

    class FakeSession:
        def run(self, names, feed):
            assert feed["frames"].shape == (1, 16, 448, 448, 3)
            return [
                np.array([1.3], dtype=np.float32),
                np.array([[2.2] * 16], dtype=np.float32),
            ]

    detector = GptTraceVideoDetector(
        session=FakeSession(),
        config={"primary": "frames", "thresholds": {"frames": {"served": 2.0797, "balanced": -0.0452}}},
    )
    detector._sample = lambda path, max_seconds: (
        np.zeros((16, 448, 448, 3), dtype=np.uint8),
        {"frames_analyzed": 16, "analyzed_window_seconds": 30.0},
    )
    result = detector.analyze_video_bytes(b"demo-video", max_seconds=30)
    assert result["primary_logit"] == 2.2
    assert result["ai_at_served"] is True
    assert result["ai_at_balanced"] is True
    assert result["logits_are_probabilities"] is False

def test_gdelt_query_redacts_contact_and_account_identifiers():
    from app.forensics.news_search import GDELTSearch

    query = GDELTSearch._query(
        "Breaking news about a bank fraud claim. Contact victim@example.com "
        "or +91 98765 43210. UPI: user@okaxis. Reference account 123456789012. Authorities investigate."
    )
    assert "victim" not in query
    assert "example" not in query
    assert "okaxis" not in query
    assert "98765" not in query
    assert "123456789012" not in query
    assert "authorities" in query.lower()
