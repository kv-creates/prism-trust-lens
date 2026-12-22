import json
from pathlib import Path
from urllib.parse import urlparse

import httpx
import pytest
from fastapi.testclient import TestClient

from app.main import app, factcheck_client
from app.schemas import AnalyzeRequest, AnalyzeResponse

EXAMPLES_DIR = Path(__file__).resolve().parents[1] / "examples"
EXAMPLE_NAMES = ("matched", "no_match", "unavailable")
client = TestClient(app)


def load_example(name: str) -> dict:
    data = json.loads((EXAMPLES_DIR / f"{name}.json").read_text(encoding="utf-8"))
    assert "Illustrative" in data["fixture_notice"]
    assert "not a live provider result" in data["fixture_notice"]
    return data


@pytest.mark.parametrize("name", EXAMPLE_NAMES)
def test_example_request_and_response_validate_against_current_models(name: str):
    data = load_example(name)
    request = AnalyzeRequest.model_validate(data["request"])
    response = AnalyzeResponse.model_validate(data["response"])
    assert response.scan_id == request.scan_id
    assert response.risk.label == request.client_risk.label
    assert response.risk.score_internal is None
    assert response.media_authenticity.status == "not_assessed"
    for match in response.claim_check.matches:
        parsed = urlparse(match.url)
        assert parsed.scheme == "https" and parsed.hostname == "example.org"


def test_matched_example_preserves_publisher_rating_text():
    response = AnalyzeResponse.model_validate(load_example("matched")["response"])
    assert response.claim_check.status == "matched"
    assert len(response.claim_check.matches) == 1
    assert response.claim_check.matches[0].rating == "Mixture of True and False"
    assert "as reported" in response.claim_check.explanation


def test_no_match_example_never_implies_truth():
    response = AnalyzeResponse.model_validate(load_example("no_match")["response"])
    assert response.claim_check.status == "no_match"
    assert response.claim_check.matches == []
    assert "does not prove the claim true" in response.claim_check.explanation
    assert "A missing fact-check match does not establish that a claim is true." in response.limitations


def test_unavailable_example_preserves_local_risk():
    data = load_example("unavailable")
    request = AnalyzeRequest.model_validate(data["request"])
    response = AnalyzeResponse.model_validate(data["response"])
    assert response.claim_check.status == "unavailable"
    assert response.claim_check.matches == []
    assert response.risk.label == request.client_risk.label
    assert [s.code for s in response.risk.signals] == request.client_risk.signals
    assert "local assessment remains available" in " ".join(response.limitations)


@pytest.mark.parametrize("name", EXAMPLE_NAMES)
def test_examples_match_api_behavior_with_mock_provider(name: str, monkeypatch):
    data = load_example(name)

    if name == "matched":
        match = data["response"]["claim_check"]["matches"][0]
        payload = {"claims": [{"text": "example claim", "claimReview": [{
            "title": match["title"],
            "publisher": {"name": match["publisher"]},
            "textualRating": match["rating"],
            "reviewDate": match["review_date"],
            "url": match["url"],
        }]}]}
        response = httpx.Response(200, json=payload)
    elif name == "no_match":
        response = httpx.Response(200, json={"claims": []})
    else:
        response = httpx.Response(503, text="upstream unavailable")

    def handler(request):
        assert "example.org" not in str(request.url)
        return response

    monkeypatch.setattr(factcheck_client, "api_key", "mock-only-key")
    monkeypatch.setattr(factcheck_client, "transport", httpx.MockTransport(handler))

    result = client.post("/v1/analyze", json=data["request"])
    assert result.status_code == 200
    assert result.json() == data["response"]
