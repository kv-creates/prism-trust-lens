# Android ↔ FastAPI Integration Contract

**Owners:** Krishna — Android client; Paarth — FastAPI and evidence provider  
**Source of truth:** docs/API_CONTRACT.md, services/api/app/schemas.py and services/api/app/main.py.

## Current status

The Android client is wired to the version 1.0 analysis contract at POST /v1/analyze. The integration is optional and disabled by default. It runs only when the user enables the online lookup setting and the Android build has a non-empty PRISM_API_BASE_URL.

The offline scam-risk model always runs first. The backend preserves the client-provided risk label and signals; Android keeps its local model result as the source of record for scam-risk assessment.

## Request

The version 1.0 request contains:
- schema_version
- scan_id
- user-reviewed text
- language
- mode set to online
- client_risk label and local model signals

Text is capped at 5,000 characters in the Android client. Only reviewed text is sent; image and screen-capture bitmaps are not sent. The client risk label is low, medium, high or unknown.

## Response

The response contains risk, claim_check, media_authenticity, recommended_actions and limitations.

- matched: show published ClaimReview references and publisher ratings as reported.
- no_match: show that no matching published review was returned; do not imply truth.
- unavailable: preserve the local risk result and disclose that online lookup failed.
- not_checked_offline or unknown: show that no online result was obtained.

The API does not authenticate image, audio or video media. media_authenticity remains not_assessed.

## Build configuration

The API base URL is compiled into BuildConfig using the Gradle property PRISM_API_BASE_URL. It is intentionally empty by default.

For an Android emulator, build with:
    ./gradlew -PPRISM_API_BASE_URL=http://10.0.2.2:8000 assembleDebug

Use gradlew.bat on Windows. A physical device needs a reachable development-host LAN address or HTTPS deployment. Release builds disallow cleartext traffic; use HTTPS outside local debug development.

## Privacy and failure behaviour

- Offline inference does not call the backend.
- Optional online lookup receives only reviewed text.
- Server-side provider credentials are never shipped in the APK.
- Provider failure, timeout, missing key or no result must not override local risk or become a truth verdict.
- Backend request text and provider keys must not be logged or retained.

## Remaining validation

- Exercise matched, no-match, unavailable, timeout and malformed-response states end-to-end.
- Test on a physical Android device against a reachable HTTPS API.
- Review provider coverage, publisher quality, source links and redaction behaviour.
- Keep media forensics and provenance out of scope until separate systems are implemented and evaluated.
