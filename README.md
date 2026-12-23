# PRISM QuickLens

**HackNova'27 2.0 · TrustAI · PS 4.3**  
**Android proof of concept · Offline-first · User-controlled**

PRISM is a contextual trust lens for inspecting suspicious content that a user explicitly selects, shares, types or chooses as an image. It separates scam/manipulation signals from factual claim checks and media authenticity instead of collapsing everything into one “real/fake” score.

## Repository contents

- **Android app:** `apps/android/PRISMQuickLens/` — floating lens, contextual actions, selected-text/share entry points, image picker/camera, on-device OCR, offline English scam-signal model, Trust Card and local history.
- **Backend:** `services/api/` — Paarth's FastAPI service with optional Google Fact Check Tools lookup, request validation, redacted/bounded query handling, explicit no-match/unavailable states and tests.
- **API and architecture:** `docs/api/`, `docs/architecture/`, `docs/API_CONTRACT.md`.
- **Product/demo package:** `docs/krishna/` and `docs/ROUND1_SUBMISSION.md`.
- **Model documentation:** `reports/model_card.md`, `reports/model-card.md`.
- **Evaluation:** `reports/fairness/`, `reports/performance/`, `tests/parth/`.

## Current Android capabilities

1. Draggable floating lens and contextual action panel with a direct current-screen inspection action.
2. Selected text via Android `PROCESS_TEXT` on supported host apps.
3. Android Share actions for text and images.
4. User-consented one-shot full-screen capture through Android MediaProjection, plus selected image/screenshot and camera photo.
5. Bundled on-device ML Kit Latin OCR for selected images and the captured screen frame.
6. Offline English TF-IDF + Logistic Regression scam/manipulation signal assessment.
7. Trust Card that distinguishes assessed scam risk from claim/media/provenance dimensions that have not been checked.
8. Local Room scan history and Preferences DataStore settings.

**Integration status:** Android scanning currently uses the offline model. The Android online adapter still uses an older DTO and is not yet wired to Paarth's current `POST /v1/analyze` schema. See [the integration contract](docs/API_CONTRACT.md).

## Backend

Paarth's implementation on `main` is retained. It exposes `GET /health` and `POST /v1/analyze`, optionally using Google Fact Check Tools. Offline requests skip provider lookup. A missing key, provider error or no matching review never becomes a truth verdict. The backend preserves the on-device risk label/signals. See [services/api/README.md](services/api/README.md).

## Responsible-AI boundaries

- Screen capture requires Android's explicit MediaProjection consent for each session; there is no silent screen reading, clipboard polling or AccessibilityService.
- Captured screen frames are OCR'd on-device and are not uploaded by the current Android flow.
- LOW risk is not “verified safe”.
- No fact-check match does not prove a claim true.
- OCR extracts text; it does not authenticate image pixels.
- The offline classifier is English-only. Hindi/Marathi model performance is not claimed.
- Synthetic-only model metrics are not real-world accuracy.
- Media forensics and provenance verification are not implemented in the current Android build.

## Build and validation

GitHub Actions runs Android unit tests, lint, APK assembly and backend API tests. See [PRISM QuickLens CI](https://github.com/kv-creates/prism-trust-lens/actions). For Android setup, see [the Android README](apps/android/PRISMQuickLens/README.md); for backend setup, see [the API README](services/api/README.md).

## Team ownership

- **Krishna:** Android UI/overlay, offline model, OCR, mobile integration and product/demo documentation.
- **Paarth:** FastAPI backend, trusted-source fact-check integration, API safety and evaluation/fairness work.

The feature branch is `feat/krishna-quicklens`. Paarth's current backend and evaluation files from `main` are preserved rather than replaced by the earlier scaffold.
