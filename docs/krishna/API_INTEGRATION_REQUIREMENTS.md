# API Integration Requirements

**Mobile owner:** Krishna  
**Backend owner:** Paarth  
**Contract:** `docs/API_CONTRACT.md`

## Current integration status

The FastAPI service scaffold is in `services/api/`. The Android app has a network-client boundary in `PrismApi.kt`, but the current scan flow is offline-only and does not call the API.

The service currently:
- Provides `GET /health`.
- Provides `POST /api/v1/verify`.
- Validates request shape and content length.
- Returns `UNVERIFIED`, empty evidence and `provider_status=not_configured`.
- Does not fetch sources, verify claims or inspect media.

## Ownership

### Krishna

- Android request/response integration.
- Per-scan consent UX and offline fallback.
- Local OCR and offline scam-risk assessment.
- Ensure no raw image/audio/video is uploaded by default.
- Map backend fields to Trust Card without merging dimensions.

### Paarth

- Trusted-source provider and retrieval layer.
- Claim verification and independent corroboration.
- Evidence provenance: publisher, URL, publication/updated date, retrieval time and excerpt.
- Safe URL handling, source controls, rate limits and timeouts.
- Fairness and red-team evaluation.
- Backend test suite and model/system card.

## Required request

`POST /api/v1/verify` accepts schema version, request ID, input type, extracted text, language hint and explicit online-verification flag. The mobile client should send only user-approved text, not the raw selected image.

## Required response behaviour

- Missing provider, timeout, empty sources or conflicting sources must produce UNVERIFIED.
- No evidence may be invented.
- Claim credibility and scam risk must remain separate.
- Every evidence item must be independently inspectable.
- The app must retain its offline result if online verification fails.
- A language-specific capability can be exposed only after evaluation on that language.

## Integration gate

Do not switch on online verification in the Android UI until a real provider is connected, tested, documented and reviewed for privacy and evidence quality.
