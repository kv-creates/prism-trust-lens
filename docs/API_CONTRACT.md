# PRISM Android ↔ Backend integration contract

**Status:** Paarth's backend schema is implemented; Android adapter integration is pending.  
**Source of truth:** `services/api/app/schemas.py` and `services/api/app/main.py` on `main`.

This records the backend contract as it exists. The earlier `/api/v1/verify` proposal is not the implemented endpoint.

## Endpoint

- `GET /health`
- `POST /v1/analyze`
- Content type: `application/json`

## Request

```json
{
  "schema_version": "1.0",
  "scan_id": "demo-1",
  "text": "User-selected text to inspect",
  "language": "en",
  "mode": "online",
  "client_risk": {
    "label": "high",
    "signals": ["URGENT_PAYMENT"]
  }
}
```

- `scan_id`: non-empty, maximum 128 characters.
- `text`: non-empty selected text; default configured maximum is 5000 characters.
- `language`: 2–16 character language hint.
- `mode`: `online` or `offline`.
- `client_risk.label`: `low`, `medium`, `high`, or `unknown`.
- `client_risk.signals`: local model signal codes.

## Response

The response contains `schema_version`, `scan_id`, `risk`, `claim_check`, `media_authenticity`, `recommended_actions` and `limitations`. Risk labels and signals are preserved from the client assessment. Claim-check statuses include `matched`, `no_match`, `not_checked_offline` and `unavailable`. Fact-check publisher ratings are returned verbatim; they are not converted into a PRISM truth label.

## Privacy and failure handling

- Offline mode does not contact the fact-check provider.
- Submitted text and API credentials are not logged.
- External lookup uses bounded, redacted query text.
- Missing key, quota, timeout, malformed response or provider failure returns an unavailable claim-check state while preserving local risk.
- No matching published review is not proof of truth.

## Integration gap

Android `PrismApi.kt` currently contains a legacy `/api/v1/verify` DTO and is not connected to this backend schema. Before enabling online verification, update Android request/response models to match this contract and add contract tests against the FastAPI test client. Do not claim Android online verification is integrated until those tests pass.
