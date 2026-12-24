"""Optional specialist synthetic-media classifier powered by Sightengine.

Credentials stay on the server. The adapter is intentionally fail-closed:
an absent provider is reported as unavailable, never as a clean/real result.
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

    async def analyze(self, modality: str, media: bytes, filename: str, mime_type: str) -> dict[str, Any]:
        if not self.configured:
            raise SightengineUnavailable("Sightengine credentials are not configured.")
        if modality not in {"image", "video"}:
            raise ValueError("Sightengine media screen supports image and video.")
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

        if payload.get("status") != "success":
            raise SightengineUnavailable("The specialist media-analysis provider did not return a successful result.")

        frames = ((payload.get("data") or {}).get("frames") or [])
        if modality == "image":
            frame_types = [payload.get("type") or {}]
        else:
            frame_types = [frame.get("type") or {} for frame in frames if isinstance(frame, dict)]

        def max_score(key: str):
            values = []
            for item in frame_types:
                try:
                    value = float(item.get(key))
                    if 0.0 <= value <= 1.0:
                        values.append(value)
                except (TypeError, ValueError):
                    pass
            return round(max(values), 4) if values else None

        ai_score = max_score("ai_generated")
        deepfake_score = max_score("deepfake")
        return {
            "provider": "Sightengine",
            "status": "completed",
            "ai_generated_score": ai_score,
            "deepfake_score": deepfake_score,
            "frames_analyzed": len(frame_types),
            "request_id": (payload.get("request") or {}).get("id"),
            "operations": (payload.get("request") or {}).get("operations"),
            "scope": (
                "Image pixel analysis; AI-generated and face-manipulation indicators."
                if modality == "image"
                else "Video frames sampled by provider; visual AI-generation and face-manipulation indicators. Audio is not assessed."
            ),
        }
