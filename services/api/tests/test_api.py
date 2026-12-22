from fastapi.testclient import TestClient

from app.main import app, factcheck_client
from app.factcheck import FactCheckUnavailable, normalize_claim_reviews, sanitize_query

client = TestClient(app)


def payload(mode="online"):
    return {"schema_version": "1.0", "scan_id": "demo-1", "text": "Your parcel is blocked. Pay today.",
            "language": "en", "mode": mode,
            "client_risk": {"label": "high", "signals": ["URGENT_PAYMENT"]}}


def test_health():
    assert client.get("/health").json() == {"status": "ok"}


def test_offline_response_matches_contract():
    response = client.post("/v1/analyze", json=payload("offline"))
    assert response.status_code == 200
    result = response.json()
    assert result["claim_check"]["status"] == "not_checked_offline"
    assert result["risk"]["signals"][0]["code"] == "URGENT_PAYMENT"
    assert result["media_authenticity"]["status"] == "not_assessed"


def test_no_match_is_not_truth_verdict(monkeypatch):
    async def search(*args): return []
    monkeypatch.setattr(factcheck_client, "search", search)
    result = client.post("/v1/analyze", json=payload()).json()
    assert result["claim_check"]["status"] == "no_match"
    assert "does not prove" in result["claim_check"]["explanation"]


def test_unavailable_is_graceful(monkeypatch):
    async def search(*args): raise FactCheckUnavailable("private detail")
    monkeypatch.setattr(factcheck_client, "search", search)
    assert client.post("/v1/analyze", json=payload()).json()["claim_check"]["status"] == "unavailable"


def test_normalizes_review_and_rejects_non_https_url():
    value = {"claims": [{"text": "claim", "claimReview": [
        {"title": "Review", "publisher": {"name": "Example"}, "textualRating": "False",
         "reviewDate": "2026-01-02T00:00:00Z", "url": "https://example.org/review"},
        {"url": "http://unsafe.example"}]}]}
    assert normalize_claim_reviews(value) == [{"title": "Review", "publisher": "Example", "rating": "False",
                                              "review_date": "2026-01-02", "url": "https://example.org/review"}]


def test_external_query_redacts_common_identifiers():
    cleaned = sanitize_query("Contact 555-123-4567 or person@example.com UPI ID abc12345")
    assert "555-123-4567" not in cleaned and "person@example.com" not in cleaned and "abc12345" not in cleaned
