"""Opt-in visual web matching through Google Cloud Vision Web Detection.

The service returns external reference candidates only. A match is not proof of
source, truth, ownership, or authenticity.
"""
from __future__ import annotations

import base64
from typing import Any

import httpx

VISION_ENDPOINT = "https://vision.googleapis.com/v1/images:annotate"


class VisualSearchUnavailable(RuntimeError):
    pass


class CloudVisionWebSearch:
    def __init__(self, api_key: str | None, timeout_seconds: float = 12.0):
        self.api_key = (api_key or "").strip()
        self.timeout_seconds = timeout_seconds

    @property
    def configured(self) -> bool:
        return bool(self.api_key)

    async def search(self, image_bytes: bytes, frame_number: int | None = None) -> dict[str, Any]:
        if not self.configured:
            raise VisualSearchUnavailable("Visual web search is not configured on this server.")
        if not image_bytes:
            raise ValueError("No image bytes were supplied.")
        request = {
            "requests": [{
                "image": {"content": base64.b64encode(image_bytes).decode("ascii")},
                "features": [{"type": "WEB_DETECTION", "maxResults": 8}],
            }]
        }
        try:
            async with httpx.AsyncClient(timeout=self.timeout_seconds) as client:
                response = await client.post(
                    VISION_ENDPOINT,
                    params={"key": self.api_key},
                    json=request,
                )
                response.raise_for_status()
                payload = response.json()
        except (httpx.HTTPError, ValueError, TypeError, AttributeError) as exc:
            raise VisualSearchUnavailable("The visual search provider is unavailable.") from exc

        response_item = (payload.get("responses") or [{}])[0]
        if response_item.get("error"):
            raise VisualSearchUnavailable("The visual search provider returned an error.")
        web = response_item.get("webDetection") or {}

        def pick(items, fields):
            result = []
            for item in items or []:
                candidate = {field: item.get(field) for field in fields if item.get(field) is not None}
                if candidate:
                    result.append(candidate)
            return result[:8]

        return {
            "frame_number": frame_number,
            "best_guess_labels": pick(web.get("bestGuessLabels"), ["label", "languageCode"]),
            "web_entities": pick(web.get("webEntities"), ["description", "entityId", "score"]),
            "pages_with_matching_images": pick(web.get("pagesWithMatchingImages"), ["url", "pageTitle", "score"]),
            "full_matching_images": pick(web.get("fullMatchingImages"), ["url", "score"]),
            "partial_matching_images": pick(web.get("partialMatchingImages"), ["url", "score"]),
            "visually_similar_images": pick(web.get("visuallySimilarImages"), ["url", "score"]),
        }
