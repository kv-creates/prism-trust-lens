"""Optional specialist synthetic-media classifier powered by Sightengine.

Credentials stay on the server. Missing provider results are reported as unavailable,
never as a clean/real result. Response parsing follows Sightengine documented schemas:
image scores in top-level ``type`` and video per-frame scores in ``data.frames``.
"""
from __future__ import annotations

from typing import Any

import httpx


class SightengineUnavailable(RuntimeError):
    pass


class SightengineClient:
    def __init__(self, api_user: str | None, api_secret: str | None, timeout_seconds: float = 55.0):
        self.api_user = (api_user or "").strip()
        self.api_secret = (api_secret or "").strip()
        self.timeout_seconds = timeout_seconds

    @property
    def configured(self) -> bool:
        return bool(self.api_user and self.api_secret)

    @staticmethod
    def _scores(items: list[dict[str, Any]], key: str) -> list[float]:
        values: list[float] = []
        for item in items:
            try:
                value = float(item.get(key))
            except (TypeError, ValueError):
                continue
            if 0.0 <= value <= 1.0:
                values.append(round(value, 6))
        return values

    async def analyze(self, modality: str, media: bytes, filename: str, mime_type: str) -> dict[str, Any]:
        if not self.configured:
            raise SightengineUnavailable("Sightengine credentials are not configured.")
        if modality not in {"image", "video"}:
            raise ValueError("Sightengine media screen supports image and video.")
        if not media:
            raise ValueError("No media was supplied.")
        endpoint = (
            "https://api.sightengine.com/1.0/check.json"
            if modality == "image"
            else "https://api.sightengine.com/1.0/video/check-sync.json"
        )
        data = {
            "models": "genai,deepfake",
            "api_user": self.api_user,
            "api_secret": self.api_secret,
        }
        files = {"media": (filename or ("upload.jpg" if modality == "image" else "upload.mp4"), media, mime_type)}
        try:
            async with httpx.AsyncClient(timeout=self.timeout_seconds) as client:
                response = await client.post(endpoint, data=data, files=files)
                response.raise_for_status()
                payload = response.json()
        except (httpx.HTTPError, ValueError, TypeError) as exc:
            raise SightengineUnavailable("The specialist media-analysis provider is currently unavailable.") from exc

        if not isinstance(payload, dict) or payload.get("status") != "success":
            raise SightengineUnavailable("The specialist media-analysis provider did not return a successful result.")

        if modality == "image":
            score_items = [payload.get("type") or {}]
        else:
            frames = ((payload.get("data") or {}).get("frames") or [])
            score_items = [frame.get("type") or {} for frame in frames if isinstance(frame, dict)]
        if not score_items:
            raise SightengineUnavailable("The specialist provider returned no analyzable image/video frames.")

        ai_scores = self._scores(score_items, "ai_generated")
        deepfake_scores = self._scores(score_items, "deepfake")
        return {
            "provider": "Sightengine",
            "status": "completed",
            "ai_generated_score": max(ai_scores) if ai_scores else None,
            "deepfake_score": max(deepfake_scores) if deepfake_scores else None,
            "ai_generated_frame_scores": ai_scores,
            "deepfake_frame_scores": deepfake_scores,
            "frames_analyzed": len(score_items),
            "request_id": (payload.get("request") or {}).get("id"),
            "operations": (payload.get("request") or {}).get("operations"),
            "scope": (
                "Image pixel analysis; AI-generation and face-swap indicators. Higher provider scores indicate higher model confidence.",
                if modality == "image"
                else "Provider video frames; AI-generated-video and face-swap indicators. Audio and lip-sync are not assessed by this request.",
            ),
        }
