"""No-key private provenance/evidence check through isGenAI.

This is not a deepfake classifier. It reports available C2PA/metadata and
known-copy evidence only. The provider documents shared capacity and a small
per-IP AI-likelihood quota, so failures remain non-fatal and explicit.
"""
from __future__ import annotations

from typing import Any

import httpx


class ProvenanceUnavailable(RuntimeError):
    pass


class IsGenAIClient:
    endpoint = "https://isgenai.com/v1/check"

    async def inspect_image(self, media: bytes, filename: str, mime_type: str) -> dict[str, Any]:
        if not media:
            raise ValueError("No image bytes supplied.")
        try:
            async with httpx.AsyncClient(timeout=25.0) as client:
                response = await client.post(
                    self.endpoint,
                    data={"privacy": "private", "public_receipt": "false"},
                    files={"file": (filename or "selected-image.jpg", media, mime_type)},
                    headers={"Accept": "application/json"},
                )
                response.raise_for_status()
                payload = response.json()
        except (httpx.HTTPError, ValueError, TypeError) as exc:
            raise ProvenanceUnavailable("The public provenance service is busy or unavailable.") from exc

        verdict = payload.get("verdict") or {}
        case = payload.get("case") or {}
        content = payload.get("content") or {}
        evidence = []
        for item in (payload.get("evidence") or [])[:8]:
            if isinstance(item, dict):
                evidence.append({
                    "source": item.get("source"),
                    "mechanism": item.get("mechanism"),
                    "outcome": item.get("outcome"),
                    "strength": item.get("strength"),
                    "summary": item.get("summary"),
                })
        variants = payload.get("variants") or {}
        adapter_runs = []
        for item in (payload.get("adapter_runs") or [])[:12]:
            if isinstance(item, dict):
                details = item.get("details") or {}
                adapter_runs.append({
                    "adapter": item.get("adapter"),
                    "status": item.get("status"),
                    "outcome": item.get("outcome"),
                    "duration_ms": item.get("duration_ms"),
                    "message": item.get("message"),
                    "details": details if isinstance(details, dict) else {},
                })
        public_result = payload.get("public_result") or {}
        image_diagnostics = payload.get("image_diagnostics") or {}
        return {
            "provider": "isGenAI",
            "status": "completed",
            "public_headline": public_result.get("headline"),
            "public_summary": public_result.get("summary"),
            "public_caveat": public_result.get("caveat"),
            "adapter_runs": adapter_runs,
            "image_diagnostics": image_diagnostics if isinstance(image_diagnostics, dict) else {},
            "disclosures": (payload.get("disclosures") or [])[:8],
            "verdict_code": verdict.get("code"),
            "label": verdict.get("label"),
            "summary": verdict.get("summary"),
            "confidence": verdict.get("confidence"),
            "case_url": case.get("url"),
            "earliest_known_source": case.get("earliest_known_source"),
            "sha256": content.get("sha256"),
            "evidence": evidence,
            "known_copy_matches": {
                "exact": variants.get("exact_matches", 0),
                "near_duplicates": variants.get("near_duplicates", 0),
                "possible_variants": variants.get("possible_variants", 0),
                "items": (variants.get("items") or [])[:5],
                "scope": "Matches are limited to the provider's own corpus, not the entire internet.",
            },
            "limitations": (payload.get("limitations") or [])[:5],
            "scope": "Private provenance and available evidence check; not a pixel-level deepfake classifier.",
        }
