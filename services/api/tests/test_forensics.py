import io

from fastapi.testclient import TestClient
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
    response = client.post(
        "/v1/scan/video",
        files={"file": ("sample.mp4", b"not-a-real-video-decoder-is-mocked", "video/mp4")},
        data={"consent": "true"},
    )
    assert response.status_code == 200
    body = response.json()
    assert body["local_detector"]["frames_analyzed"] == 6
    assert body["modality"] == "video"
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
    assert "cloud_multimodal_understanding" not in payload
