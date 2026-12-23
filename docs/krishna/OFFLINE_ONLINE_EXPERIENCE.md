# Offline and Online Experience

## Current Android proof of concept

**Offline-only in the current scan flow.** The Android app does not upload user text or image content for analysis.

### Text input

1. User provides text through paste/type, Android PROCESS_TEXT or Share.
2. The local TF-IDF + Logistic Regression model assesses English scam/manipulation signals.
3. The app creates a Trust Card.
4. Claim credibility, media authenticity and provenance remain NOT_CHECKED / NOT_ASSESSED.

### Image input

1. User selects an image or screenshot.
2. Bundled ML Kit Latin OCR extracts visible text on-device.
3. User reviews or edits the extracted text.
4. The same English scam-signal model assesses the text.

OCR is not image authentication. No deepfake or pixel-manipulation verdict is produced.

### Limitations

- English-only text classifier.
- Latin OCR only in this build.
- Synthetic training/test data; the checked-in evaluation set contains 68 synthetic held-out samples.
- Reported synthetic metrics: precision 0.86, recall 0.8958, F1 0.8776, false-positive rate 0.35. These are not real-world accuracy figures.
- Hindi/Marathi performance has not been tested.

## Backend scaffold

A FastAPI scaffold exists separately under `services/api/`. It has `GET /health` and `POST /api/v1/verify`. Until a trusted evidence provider is implemented, it deliberately returns UNVERIFIED with no evidence. The Android UI does not yet call this service.

## Planned online mode

Online verification may be added only after:
- The user explicitly opts in for each verification.
- Raw media remains local by default; only user-approved extracted text is sent.
- Every evidence item has source, URL, publication date, retrieval time and excerpt.
- The backend returns UNVERIFIED on provider failure, missing evidence or conflict.
- Timeouts, rate limits, safe URL handling and privacy controls are tested.

Do not describe online claim verification as a current app capability.
