# PRISM API contract v1

This is the shared boundary between the Android client (Krishna) and online
verification service (Paarth/Parth). The backend must return uncertainty instead
of manufacturing evidence.

## Request

POST /api/v1/verify, JSON:

    {
      "schema_version": "1.0",
      "request_id": "client-generated-id",
      "input_type": "TEXT",
      "extracted_text": "user-selected content",
      "language_hint": "en",
      "include_web_verification": true
    }

- input_type: TEXT, IMAGE_TEXT, URL, or QR.
- extracted_text: text the user explicitly selected, shared or extracted by local OCR.
- include_web_verification: explicit opt-in; false by default.
- Maximum extracted text length: 12,000 characters.

## Response

    {
      "schema_version": "1.0",
      "request_id": "client-generated-id",
      "overall_status": "UNVERIFIED",
      "scam_risk": {"label": "UNVERIFIED", "score": 0.0, "reasons": []},
      "claim_verification": {"status": "NOT_CHECKED", "evidence": []},
      "media_authenticity": {"status": "NOT_ASSESSED"},
      "recommended_actions": [
        "Verify the sender using an independently obtained official contact."
      ],
      "limitations": [
        "No trusted-source provider has been configured and evaluated."
      ],
      "provider_status": "not_configured"
    }

Allowed overall_status values when real evidence engines are integrated:
HIGH_RISK, MISLEADING_CONTRADICTED, EVIDENCE_SUPPORTS, UNVERIFIED.

Claim verification values: SUPPORTED, CONTRADICTED, MISLEADING, UNVERIFIABLE,
NOT_CHECKED. Media authenticity values: AUTHENTIC, MANIPULATED, SUSPICIOUS,
NOT_ASSESSED.

## Safety rules

1. Never map a missing provider, timeout or empty result to SUPPORTED.
2. Every evidence item must include publisher, URL, publication/updated date,
   retrieval timestamp and a short supporting excerpt before it can affect a verdict.
3. Distinguish claim credibility from scam/manipulation risk.
4. No automatic upload of raw screenshots, audio or video.
5. The client must fall back to its offline result if the API is unavailable.
6. Language-specific claims require separately measured evaluation.
