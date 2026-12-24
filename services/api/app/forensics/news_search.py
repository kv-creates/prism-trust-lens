"""Keyless public-news context lookup using the GDELT DOC 2.0 API."""
from __future__ import annotations

import re
from typing import Any
from urllib.parse import quote_plus

import httpx


class GDELTUnavailable(RuntimeError):
    pass


class GDELTSearch:
    endpoint = "https://api.gdeltproject.org/api/v2/doc/doc"

    @staticmethod
    def _query(text: str) -> str:
        cleaned = re.sub(r"[^\w\s\-]", " ", text, flags=re.UNICODE)
        words = [word for word in cleaned.split() if len(word) >= 4]
        # OCR can include UI chrome; keep a modest set of meaningful terms.
        return " ".join(words[:14])[:220]

    async def search(self, context_text: str) -> dict[str, Any]:
        query = self._query(context_text)
        if len(query) < 12:
            return {"status": "skipped", "reason": "Not enough readable claim text was found.", "articles": []}
        params = {
            "query": query,
            "mode": "ArtList",
            "format": "json",
            "maxrecords": "8",
            "timespan": "3m",
            "sort": "HybridRel",
        }
        try:
            async with httpx.AsyncClient(timeout=12.0, headers={"User-Agent": "PRISM-QuickLens/2.1"}) as client:
                response = await client.get(self.endpoint, params=params)
                response.raise_for_status()
                payload = response.json()
        except (httpx.HTTPError, ValueError, TypeError) as exc:
            raise GDELTUnavailable("Public-news search is temporarily unavailable.") from exc
        articles = []
        for item in (payload.get("articles") or [])[:8]:
            if not isinstance(item, dict):
                continue
            articles.append({
                "title": item.get("title"),
                "url": item.get("url"),
                "domain": item.get("domain"),
                "source_country": item.get("sourcecountry"),
                "language": item.get("language"),
                "published_at": item.get("seendate"),
            })
        return {
            "status": "completed",
            "provider": "GDELT DOC 2.0",
            "query": query,
            "articles": articles,
            "scope": "Searches GDELT-monitored public news sources over the last three months; not the whole web and not a fact verdict.",
        }
