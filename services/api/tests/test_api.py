import asyncio

import httpx
import pytest
from fastapi.testclient import TestClient

from app.config import settings
from app.factcheck import (
    FactCheckUnavailable,
    GoogleFactCheckClient,
    MAX_QUERY_CHARACTERS,
    normalize_claim_reviews,
    sanitize_query,
)
from app.main import app, factcheck_client

client = TestClient(app)


def payload(mode="online"):
    return {"schema_version": "1.0", "scan_id": "demo-1", "text": "Your parcel is blocked. Pay today.",
            "language": "en", "mode": mode,
            "client_risk": {"label": "high", "signals": ["URGENT_PAYMENT"]}}


def use_provider(monkeypatch, handler, api_key="server-only-test-key"):
    """Point the app's provider client at an in-memory transport for one test."""
    monkeypatch.setattr(factcheck_client, "api_key", api_key)
    monkeypatch.setattr(factcheck_client, "transport", httpx.MockTransport(handler))


def test_health():
    health = client.get("/health").json()
    assert health["status"] == "ok"
    assert health["local_ai_image_model"]["provider"] == "Imager-1-Pro"
    assert health["local_ai_video_model"]["provider"] == "GPTTrace v8"
    assert health["visual_web_search"] in {"configured", "not_configured"}


def test_offline_response_matches_contract(monkeypatch):
    def should_not_call(request):
        raise AssertionError("Offline mode must not contact the fact-check provider")

    use_provider(monkeypatch, should_not_call)
    response = client.post("/v1/analyze", json=payload("offline"))
    assert response.status_code == 200
    result = response.json()
    assert set(result) == {"schema_version", "scan_id", "risk", "claim_check",
                           "media_authenticity", "recommended_actions", "limitations"}
    assert result["schema_version"] == "1.0"
    assert result["scan_id"] == "demo-1"
    assert result["risk"]["label"] == "high"
    assert result["risk"]["signals"] == [
        {"code": "URGENT_PAYMENT", "explanation": "Reported by the on-device risk assessment"}
    ]
    assert result["claim_check"]["status"] == "not_checked_offline"
    assert result["claim_check"]["matches"] == []
    assert result["media_authenticity"] == {"status": "not_assessed", "signals": []}
    assert result["recommended_actions"]
    assert result["limitations"]


@pytest.mark.parametrize("mutation", [
    {"scan_id": ""},
    {"scan_id": "   "},
    {"text": ""},
    {"text": "  \t\n "},
    {"language": "e"},
    {"mode": "auto"},
    {"schema_version": "2.0"},
    {"client_risk": {"label": "critical", "signals": []}},
    {"unexpected_field": "ignored?"},
])
def test_rejects_invalid_requests(mutation):
    body = payload()
    body.update(mutation)
    response = client.post("/v1/analyze", json=body)
    assert response.status_code == 422
    assert "detail" in response.json()


@pytest.mark.parametrize("removed", ["scan_id", "text", "language", "client_risk"])
def test_rejects_missing_required_fields(removed):
    body = payload()
    del body[removed]
    assert client.post("/v1/analyze", json=body).status_code == 422


def test_text_exceeding_limit_returns_413(monkeypatch):
    def should_not_call(request):
        raise AssertionError("Oversized text must not be sent to the provider")

    use_provider(monkeypatch, should_not_call)
    response = client.post("/v1/analyze", json={**payload(), "text": "a" * (settings.max_text_characters + 1)})
    assert response.status_code == 413
    assert response.json()["detail"]


def test_no_match_is_not_truth_verdict(monkeypatch):
    async def search(*args): return []
    monkeypatch.setattr(factcheck_client, "search", search)
    result = client.post("/v1/analyze", json=payload()).json()
    assert result["claim_check"]["status"] == "no_match"
    assert result["claim_check"]["matches"] == []
    assert "does not prove" in result["claim_check"]["explanation"]
    assert "does not establish" in " ".join(result["limitations"])
    assert result["risk"]["label"] == "high"


def test_unavailable_is_graceful(monkeypatch):
    async def search(*args): raise FactCheckUnavailable("private detail")
    monkeypatch.setattr(factcheck_client, "search", search)
    response = client.post("/v1/analyze", json=payload())
    assert response.status_code == 200
    result = response.json()
    assert result["claim_check"]["status"] == "unavailable"
    assert result["claim_check"]["matches"] == []
    assert "private detail" not in str(result)
    assert result["risk"]["label"] == "high"
    assert result["risk"]["signals"][0]["code"] == "URGENT_PAYMENT"
    assert any("local assessment remains available" in item for item in result["limitations"])


def test_missing_api_key_is_unavailable_without_network(monkeypatch):
    def should_not_call(request):
        raise AssertionError("No network request without a configured API key")

    use_provider(monkeypatch, should_not_call, api_key=None)
    result = client.post("/v1/analyze", json=payload()).json()
    assert result["claim_check"]["status"] == "unavailable"
    assert result["risk"]["label"] == "high"


@pytest.mark.parametrize("handler", [
    lambda request: httpx.Response(429, json={"error": "quota"}),
    lambda request: httpx.Response(503, text="upstream unavailable"),
    lambda request: (_ for _ in ()).throw(httpx.ReadTimeout("timed out")),
    lambda request: (_ for _ in ()).throw(httpx.ConnectError("connection failed")),
    lambda request: httpx.Response(200, text="not json"),
])
def test_provider_failures_preserve_local_risk(monkeypatch, handler):
    use_provider(monkeypatch, handler)
    result = client.post("/v1/analyze", json=payload()).json()
    assert result["claim_check"]["status"] == "unavailable"
    assert result["risk"]["label"] == "high"
    assert any("local assessment remains available" in item for item in result["limitations"])


def test_matched_response_keeps_publisher_rating_verbatim(monkeypatch):
    async def handler(request):
        return httpx.Response(200, json={"claims": [{"text": "claim", "claimReview": [
            {"title": "Review of a claim", "publisher": {"name": "Example Publisher"},
             "textualRating": "Mixture of True and False", "reviewDate": "2026-02-03",
             "url": "https://publisher.example/review"}]}]})

    use_provider(monkeypatch, handler)
    result = client.post("/v1/analyze", json=payload()).json()
    assert result["claim_check"]["status"] == "matched"
    assert result["claim_check"]["matches"] == [{
        "title": "Review of a claim",
        "publisher": "Example Publisher",
        "rating": "Mixture of True and False",
        "review_date": "2026-02-03",
        "url": "https://publisher.example/review",
    }]
    assert result["risk"]["label"] == "high"


def test_normalizes_review_and_rejects_non_https_url():
    value = {"claims": [{"text": "claim", "claimReview": [
        {"title": "Review", "publisher": {"name": "Example"}, "textualRating": "False",
         "reviewDate": "2026-01-02T00:00:00Z", "url": "https://example.org/review"},
        {"url": "http://unsafe.example"},
        {"url": "https:"},
    ]}]}
    assert normalize_claim_reviews(value) == [{"title": "Review", "publisher": "Example", "rating": "False",
                                              "review_date": "2026-01-02", "url": "https://example.org/review"}]


def test_normalization_tolerates_malformed_review_fields():
    value = {"claims": [
        "not a claim",
        {"text": "claim", "claimReview": [
            "not a review",
            {"url": "https://example.org/review", "publisher": "unexpected string",
             "title": {"unexpected": "object"}, "textualRating": 42, "reviewDate": 20260102},
        ]},
    ]}
    assert normalize_claim_reviews(value) == [{
        "title": "claim", "publisher": "Unknown publisher",
        "rating": "Rating not provided by publisher", "review_date": None,
        "url": "https://example.org/review",
    }]


def test_external_query_redacts_common_identifiers():
    cleaned = sanitize_query("Contact 555-123-4567 or person@example.com UPI ID abc12345")
    assert "555-123-4567" not in cleaned and "person@example.com" not in cleaned and "abc12345" not in cleaned


def test_provider_sends_redacted_bounded_query_and_normalizes_result():
    seen = {}

    async def handler(request):
        seen.update(request.url.params)
        assert "555-123-4567" not in request.url.params["query"]
        assert "server-only-test-key" == request.url.params["key"]
        return httpx.Response(200, json={"claims": [{"text": "claim", "claimReview": [
            {"title": "Review", "publisher": {"name": "Publisher"}, "textualRating": "Mixed",
             "reviewDate": "2026-02-03", "url": "https://publisher.example/review"}]}]})

    transport = httpx.MockTransport(handler)
    provider = GoogleFactCheckClient("server-only-test-key", transport=transport)
    result = asyncio.run(provider.search("Call 555-123-4567 about this claim " + "x" * 1000, "en"))
    assert result[0]["publisher"] == "Publisher"
    assert len(seen["query"]) <= MAX_QUERY_CHARACTERS
    assert seen["languageCode"] == "en"
    assert seen["pageSize"] == "5"


def test_malformed_provider_payload_is_unavailable():
    def handler(request):
        return httpx.Response(200, json={"claims": "unexpected"})

    provider = GoogleFactCheckClient("test-key", transport=httpx.MockTransport(handler))
    with pytest.raises(FactCheckUnavailable):
        asyncio.run(provider.search("claim text", "en"))


def test_logs_exclude_submitted_text_and_api_key(monkeypatch, caplog):
    secret_text = "PRIVATE-SENTENCE-9999 person@example.com"
    secret_key = "SERVER-ONLY-SECRET-KEY"

    async def search(*args):
        return []

    monkeypatch.setattr(factcheck_client, "api_key", secret_key)
    monkeypatch.setattr(factcheck_client, "search", search)
    with caplog.at_level("INFO", logger="prism.api"):
        client.post("/v1/analyze", json={**payload(), "text": secret_text})
    assert "PRIVATE-SENTENCE-9999" not in caplog.text
    assert "person@example.com" not in caplog.text
    assert secret_key not in caplog.text
