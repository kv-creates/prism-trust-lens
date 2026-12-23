from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health_is_explicit_about_missing_provider():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ok"
    assert response.json()["evidence_provider"] == "not_configured"


def test_verify_returns_unverified_without_fabricated_evidence():
    response = client.post(
        "/api/v1/verify",
        json={
            "request_id": "round1-test-001",
            "input_type": "TEXT",
            "extracted_text": "URGENT: verify your account now",
            "language_hint": "en",
            "include_web_verification": True,
        },
    )
    assert response.status_code == 200
    payload = response.json()
    assert payload["overall_status"] == "UNVERIFIED"
    assert payload["claim_verification"]["status"] == "NOT_CHECKED"
    assert payload["claim_verification"]["evidence"] == []
    assert payload["provider_status"] == "not_configured"
    assert payload["request_id"] == "round1-test-001"


def test_empty_content_is_rejected():
    response = client.post(
        "/api/v1/verify",
        json={"request_id": "empty", "extracted_text": ""},
    )
    assert response.status_code == 422
