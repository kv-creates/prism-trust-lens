# PRISM — Product and Android Proof-of-Concept Package

**Branch:** main  
**Owner:** Krishna — Android and offline ML  
**Backend owner:** Paarth — evidence service and responsible-AI evaluation  
**Event:** HackNova'27 2.0 — TrustAI PS 4.3

## Purpose

This directory contains PRISM's product definition, Android interaction specifications, architecture, privacy design and Round 1 presentation material. The repository contains an Android proof of concept: a floating contextual lens, selected-text/image entry, one-frame user-consented screen capture, on-device OCR, an English scam-signal model, an optional published fact-check lookup path and a Trust Card.

The code is a proof of concept, not a production fraud or deepfake detector. The current classifier is English-oriented and was evaluated on synthetic samples. The app does not perform pixel-level image/audio/video forensics, provenance verification, continuous screen monitoring, whole-page screen reasoning or validated Hindi/Marathi model inference.

## Current capabilities

- Draggable, user-enabled floating Android lens with contextual action panel.
- Android PROCESS_TEXT and Share entry routes.
- Manual text, image/screenshot picker and camera input.
- User-consented one-frame MediaProjection screen capture.
- Bundled ML Kit Latin OCR for images and screen frames.
- Offline TF-IDF + Logistic Regression assessment of English scam/manipulation signals.
- Optional Android client for Paarth's FastAPI POST /v1/analyze endpoint; requires a configured API URL and provider key.
- Trust Card separating scam risk, published claim checks, media authenticity and provenance.
- Local scan history and Preferences DataStore settings.

## Team ownership

### Krishna — Android and offline ML
- Android app, overlay, permissions and input UX.
- One-frame screen capture and on-device OCR.
- Offline model, training/export pipeline and Kotlin parity.
- Trust Card, local history, privacy UX, API adapter and mobile integration.

### Paarth — backend and responsible-AI evaluation
- FastAPI analysis endpoint and Google Fact Check Tools provider.
- Trusted-source retrieval, bounded queries and safe failure states.
- API safety, backend tests, fairness/red-team evaluation and system/model card.

## Key documents

- PRODUCT_BRIEF.md — proposition, USP and actual implementation scope.
- PROBLEM_DEFINITION.md — PS 4.3 problem framing and constraints.
- PRODUCT_REQUIREMENTS.md — implemented requirements and explicit non-goals.
- ANDROID_USER_JOURNEY.md — current user workflow.
- ANDROID_PERMISSION_FLOW.md — overlay, MediaProjection, picker, Share and foreground services.
- ANDROID_COMPONENT_SPEC.md — visual and interaction system.
- TRUST_CARD_SPEC.md — result semantics and uncertainty rules.
- OFFLINE_ONLINE_EXPERIENCE.md — offline path and optional online evidence.
- PRIVACY_AND_CONSENT_UX.md — data handling and consent surfaces.
- TECHNICAL_ARCHITECTURE.md — app/model/backend boundaries.
- API_INTEGRATION_REQUIREMENTS.md — shared mobile/backend contract.
- PHASE1_DECK_CONTENT.md — Round 1 slide outline.
- DEMO_STORYBOARD.md — truthful 90–120 second demo walkthrough.
- IMPLEMENTATION_ROADMAP.md — two-person next steps.

## Responsible-AI commitments

- Each screen capture requires Android's explicit MediaProjection consent.
- No AccessibilityService or continuous/background screen reading.
- Screen frames are OCR'd on-device and are not automatically uploaded.
- Optional online lookup sends only reviewed text after the user enables it.
- No single combined fake/real score.
- LOW_RISK is not verified safe; NO_MATCH is not verified true.
- Unchecked dimensions remain NOT_CHECKED / NOT_ASSESSED.
- Synthetic model metrics are not real-world performance claims.
- Hindi/Marathi support is not claimed before separate evaluation.

## Validation

GitHub Actions runs Android unit tests, lint, debug APK assembly and FastAPI tests. Device-level validation on physical Android hardware remains a separate release gate.
