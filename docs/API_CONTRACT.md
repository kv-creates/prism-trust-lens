# PRISM Android ↔ Backend integration contract

**Status:** Android's optional online adapter now targets the backend's version 1.0 schema.  
**Source of truth:** \`services/api/app/schemas.py\` and \`services/api/app/main.py\`.

The former Android \`/api/v1/verify\` DTO is obsolete. Android uses \`POST /v1/analyze\`.

## Endpoint

- \`GET /health\`
- \`POST /v1/analyze\`
- Content type: \`application/json\`

## Request

\`\`\`json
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
\`\`\`

- \`scan_id\`: non-empty, maximum 128 characters.
- \`text\`: non-empty selected text; default configured maximum is 5000 characters.
- \`language\`: 2–16 character language hint.
- \`mode\`: \`online\` or \`offline\`.
- \`client_risk.label\`: \`low\`, \`medium\`, \`high\`, or \`unknown\`.
- \`client_risk.signals\`: local model signal codes/reasons.

Android sends requests only after the user enables **Optional published fact-check lookup** and a base URL has been compiled into the build. The local classifier always runs first. At most the first 5,000 characters are sent.

## Response

The response contains \`schema_version\`, \`scan_id\`, \`risk\`, \`claim_check\`, \`media_authenticity\`, \`recommended_actions\` and \`limitations\`.

- The backend preserves the client-provided risk label/signals; the Android Trust Card keeps the local model's score as its risk source of record.
- Claim-check statuses include \`matched\`, \`no_match\`, \`not_checked_offline\` and \`unavailable\`.
- A \`matched\` response displays publisher, review title, publisher rating, date and URL as published references. These ratings are not converted into a PRISM truth label.
- \`no_match\` means only that no matching published review was found.
- Media authenticity remains \`not_assessed\`; the backend does not perform image, audio or video forensics.

## Privacy and failure handling

- Offline mode does not contact the fact-check provider.
- Submitted text and API credentials are not logged by the backend.
- External lookup uses bounded, redacted query text.
- Missing key, quota, timeout, malformed response or provider failure returns an unavailable claim-check state while preserving local risk.
- Android's screen-capture flow OCRs the one captured frame on-device. It sends extracted text only when the user separately enables online lookup.
- No matching published review is not proof of truth.

## Android build configuration

The API base URL is intentionally empty by default. For a local Android emulator:

\`\`\`bash
cd apps/android/PRISMQuickLens
./gradlew -PPRISM_API_BASE_URL=http://10.0.2.2:8000 assembleDebug
\`\`\`

Windows: use \`gradlew.bat\`. Debug builds allow HTTP for local development; release builds disallow cleartext traffic. A physical device needs a reachable LAN host or HTTPS deployment. Never ship a release build with an unencrypted public endpoint.

## Remaining validation

- Verify the Android client against a running backend and a configured Google Fact Check Tools provider.
- Exercise \`matched\`, \`no_match\`, \`unavailable\` and network-timeout states end-to-end.
- Validate on a physical Android device.
- Do not claim media forensics, provenance verification or factual truth classification until separate implementations and evaluations exist.
