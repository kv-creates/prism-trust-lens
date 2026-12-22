from datetime import date
import re
from typing import Any
from urllib.parse import urlparse

import httpx

CLAIMS_SEARCH_URL = "https://factchecktools.googleapis.com/v1alpha1/claims:search"


class FactCheckUnavailable(Exception):
    """Provider configuration, transport, or response was unavailable."""


def _clean_date(value: str | None) -> str | None:
    if not value:
        return None
    try:
        return date.fromisoformat(value[:10]).isoformat()
    except ValueError:
        return None


def normalize_claim_reviews(payload: dict[str, Any]) -> list[dict[str, str | None]]:
    if not isinstance(payload, dict):
        raise ValueError("Fact-check response must be an object")
    claims = payload.get("claims", [])
    if not isinstance(claims, list):
        raise ValueError("Fact-check claims must be a list")
    results = []
    for claim in claims:
        if not isinstance(claim, dict):
            continue
        reviews = claim.get("claimReview", [])
        if not isinstance(reviews, list):
            continue
        for review in reviews:
            if not isinstance(review, dict):
                continue
            url = review.get("url")
            if not isinstance(url, str) or urlparse(url).scheme != "https":
                continue
            results.append({
                "title": str(review.get("title") or claim.get("text") or "Untitled fact-check"),
                "publisher": str((review.get("publisher") or {}).get("name") or "Unknown publisher"),
                "rating": str(review.get("textualRating") or "Rating not provided by publisher"),
                "review_date": _clean_date(review.get("reviewDate")),
                "url": url,
            })
    return results


class GoogleFactCheckClient:
    def __init__(self, api_key: str | None, timeout: float = 4.0, transport: httpx.AsyncBaseTransport | None = None):
        self.api_key = api_key
        self.timeout = timeout
        self.transport = transport

    async def search(self, query: str, language: str) -> list[dict[str, str | None]]:
        if not self.api_key:
            raise FactCheckUnavailable("Fact-check provider is not configured")
        try:
            async with httpx.AsyncClient(timeout=self.timeout, transport=self.transport) as client:
                response = await client.get(CLAIMS_SEARCH_URL, params={
                    "query": sanitize_query(query),
                    "languageCode": language,
                    "pageSize": 5,
                    "key": self.api_key,
                })
            response.raise_for_status()
            return normalize_claim_reviews(response.json())
        except (httpx.HTTPError, ValueError, TypeError, AttributeError) as exc:
            raise FactCheckUnavailable("Fact-check provider request failed") from exc


def sanitize_query(text: str) -> str:
    """Remove common direct identifiers before sending a claim to the provider."""
    text = re.sub(r"\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}\b", "[redacted email]", text, flags=re.I)
    text = re.sub(r"(?<!\w)(?:\+?\d[\d ()-]{7,}\d)(?!\w)", "[redacted number]", text)
    text = re.sub(r"\b(?:account|acct|upi)\s*(?:no\.?|number|id)?\s*[:#-]?\s*[\w.@-]{5,}",
                  "[redacted account]", text, flags=re.I)
    return text.strip()[:500]
