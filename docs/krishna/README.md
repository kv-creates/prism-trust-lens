# PRISM — Product and Android Proof-of-Concept Package

**Branch:** `feat/krishna-quicklens`  
**Owner:** Krishna — Android and offline ML  
**Backend owner:** Paarth — evidence service and responsible-AI evaluation  
**Event:** HackNova'27 2.0 — TrustAI PS 4.3

## Purpose

This directory contains the PRISM product definition, Android interaction specifications, architecture, privacy design and Round 1 presentation material. The repository also contains a working Android proof of concept: a floating contextual lens, user-selected text/image entry, explicit one-shot full-screen capture, on-device OCR, an English scam-signal model and a Trust Card.

The code is a proof of concept, not a production fraud or deepfake detector. The current model is English-only and was trained/evaluated on synthetic samples. The Android app does not currently perform factual claim verification, media forensics, provenance verification, continuous/background screen monitoring or Hindi/Marathi model inference.

## Current capabilities

- Draggable, user-enabled floating Android lens with contextual action panel.
- Android PROCESS_TEXT selected-text route in supported host apps.
- ACTION_SEND text/image share routes.
- User-consented one-shot full-screen capture using Android MediaProjection; selected image/screenshot picker and camera photo.
- Bundled ML Kit Latin OCR; image pixels are not authenticated.
- Offline TF-IDF + Logistic Regression assessment of English scam/manipulation signals.
- Trust Card that separates scam risk from media authenticity, claim credibility and provenance.
- Local scan history and Preferences DataStore settings.
- FastAPI verification scaffold that deliberately returns UNVERIFIED until a trusted provider is connected.

## Team ownership

### Krishna — Android and offline ML

- Android application, overlay, permissions and input UX.
- On-device OCR and English offline model.
- Model training/export/evaluation scripts and Kotlin parity.
- Trust Card, history, privacy UX, mobile integration and product docs.

### Paarth — backend and responsible-AI evaluation

- FastAPI verification service and trusted-source provider.
- Claim retrieval, corroboration and evidence provenance.
- API safety, failure handling, rate limits and URL protections.
- Fairness evaluation, red-team tests and model/system card.

Paarth's current repository work is recorded in `docs/parth/` and `services/api/`. The `ml/` model pipeline in this branch is Krishna's offline Android model work.

## Directory structure

- `PRODUCT_BRIEF.md` — product intent and current implementation scope.
- `PROBLEM_DEFINITION.md` — PS 4.3 problem framing and constraints.
- `PRODUCT_REQUIREMENTS.md` — implemented requirements and explicit non-goals.
- `ANDROID_USER_JOURNEY.md` — tested-intent user workflow and limits.
- `ANDROID_PERMISSION_FLOW.md` — overlay, picker, share and foreground-service permissions.
- `ANDROID_COMPONENT_SPEC.md` — current mobile UI and interaction system.
- `TRUST_CARD_SPEC.md` — result semantics and uncertainty rules.
- `OFFLINE_ONLINE_EXPERIENCE.md` — current offline path and future API gate.
- `PRIVACY_AND_CONSENT_UX.md` — actual data handling and consent surfaces.
- `ACCESSIBILITY_AND_LOCALISATION.md` — English-only current state and language roadmap.
- `TECHNICAL_ARCHITECTURE.md` — app/model/backend boundaries.
- `API_INTEGRATION_REQUIREMENTS.md` — shared mobile/backend contract.
- `PHASE1_DECK_CONTENT.md` — Round 1 presentation content.
- `DEMO_STORYBOARD.md` — truthful demo walkthrough.
- `IMPLEMENTATION_ROADMAP.md` — two-person next steps.
- `diagrams/` and `mockups/` — conceptual diagrams and static design references, not device screenshots.

## Responsible-AI commitments

- No silent or continuous screen reading; each capture requires Android's explicit MediaProjection consent.
- No AccessibilityService.
- Screen frames are OCR'd on-device and are not automatically uploaded.
- No single combined fake/real score.
- LOW_RISK is not “verified safe”.
- Missing provenance does not prove fakery.
- Unchecked dimensions remain NOT_CHECKED / NOT_ASSESSED.
- Synthetic model metrics are disclosed as synthetic-only, not real-world performance.
- Hindi/Marathi support is not claimed before separate language evaluation.

## Validation and next steps

The GitHub Actions workflow runs Android unit tests, lint, APK assembly and FastAPI tests. The next engineering gates are device-level validation, trusted-source provider integration, evidence corroboration, and independently measured performance and fairness.
