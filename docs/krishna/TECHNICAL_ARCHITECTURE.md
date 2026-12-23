# PRISM Technical Architecture

**Hackathon:** HackNova'27 2.0 — TrustAI PS 4.3

## Architecture overview

PRISM is an Android-first, user-controlled trust lens. The current proof of concept contains:

1. **Input layer:** Android PROCESS_TEXT, ACTION_SEND, photo picker, camera photo and manual text.
2. **OCR layer:** bundled ML Kit Latin text recognition for user-selected images.
3. **Offline model:** exported TF-IDF + Logistic Regression English scam/manipulation classifier.
4. **Result layer:** Trust Card with independent scam-risk, media-authenticity, claim-credibility and provenance fields.
5. **Local data:** Room scan history and Jetpack Preferences DataStore settings.
6. **Backend boundary:** FastAPI scaffold plus JSON API contract. The Android UI does not yet call the service; the service returns UNVERIFIED until a provider is connected.

## Responsibility split

### Krishna — Android and offline ML

- Android UI, overlay and lifecycle.
- User-controlled content entry and permission flow.
- On-device OCR and offline scam classifier.
- Model training/export/evaluation scripts.
- Trust Card and privacy UX.
- Android unit tests, build and integration.

### Paarth — backend and responsible-AI evaluation

- FastAPI verification backend.
- Trusted-source retrieval and claim verification.
- Evidence provenance and corroboration.
- Backend security, timeouts, rate limiting and safe URL handling.
- Fairness and red-team evaluation.
- Backend tests, model/system card and evaluation reports.

## Offline model

- Model type: TF-IDF + Logistic Regression.
- Features: English unigrams and bigrams, sublinear term frequency, IDF weighting and L2 normalization.
- Input to classifier: plain text or text extracted from a selected image.
- Output: LOW_RISK / MEDIUM_RISK / HIGH_RISK or UNVERIFIED scam-signal assessment.
- Dataset: synthetic examples only.
- Available held-out test set: 68 synthetic samples.
- Reported synthetic metrics: precision 0.86, recall 0.8958, F1 0.8776, FPR 0.35.
- These metrics are not estimates of real-world performance.

## Result semantics

The current offline model only assesses scam/manipulation signals. It does not assess factual truth or media authenticity. The Trust Card therefore keeps the dimensions separate:

- Scam risk: model output.
- Media authenticity: NOT_ASSESSED.
- Claim credibility: NOT_CHECKED.
- Provenance: NOT_CHECKED.

A LOW_RISK output does not imply safety. A MEDIUM_RISK output does not imply the claim is false.

## API boundary

The shared contract is documented in `docs/API_CONTRACT.md`.

- `GET /health`: confirms service availability and provider configuration.
- `POST /api/v1/verify`: accepts user-approved extracted text and returns structured assessment fields.
- Current scaffold response: `UNVERIFIED`, empty evidence, provider_status `not_configured`.
- No source search, claim verdict or Android online integration is active yet.

## Privacy and platform boundaries

- No AccessibilityService.
- No background screen/clipboard reading.
- Overlay uses Android's user-granted `SYSTEM_ALERT_WINDOW`.
- The visible floating overlay is run as a `specialUse` foreground service.
- Selected text and shared media are user-initiated.
- Live MediaProjection screen capture is not implemented.
