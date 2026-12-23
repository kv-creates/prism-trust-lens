# PRISM Implementation Roadmap

**Hackathon:** HackNova'27 2.0 — TrustAI PS 4.3  
**Team:** Krishna and Paarth

## Current baseline

The repository contains an Android proof of concept, an offline English text-risk model, a FastAPI verification scaffold, a shared API contract and Round 1 documentation.

### Krishna — Android and offline ML

- Android application and visual system.
- Floating contextual lens and overlay permission flow.
- Android selected-text, share, image-picker and camera entry points.
- Bundled on-device Latin OCR.
- Offline TF-IDF + Logistic Regression scam-signal model and model export pipeline.
- Trust Card, local history, privacy controls, Android tests and integration.

### Paarth — backend and responsible-AI evaluation

- FastAPI verification service and provider integration.
- Trusted-source evidence retrieval and claim verification.
- Evidence provenance, corroboration and safe failure behaviour.
- Fairness evaluation protocol and measured language/content slices.
- Backend red-team tests, model/system card and evaluation reports.

The existing API service is a scaffold and currently returns UNVERIFIED. Trusted-source retrieval and claim verdicts are not implemented yet.

## Round 1 submission

- Problem statement and PS 4.3 mapping.
- Distinctive USP and architecture.
- Android proof-of-concept storyboard and screenshots.
- Shared API contract and team responsibility split.
- Model card, fairness plan, limitations and validation plan.
- Clear separation between implemented capabilities and proposed capabilities.

## Phase 2 engineering priorities

1. Validate the Android UI, selected-text action, picker, Share and overlay on representative devices.
2. Add instrumentation and repeatable tests for permission and lifecycle behaviour.
3. Implement a reviewed trusted-source provider behind the FastAPI contract.
4. Add source provenance, independent corroboration and conflict handling.
5. Integrate the online path only with explicit per-scan consent and offline fallback.
6. Build properly licensed/consented evaluation sets and report precision, recall, FPR and calibration by language and input type.
7. Expand media forensics and languages only after separate evaluation.

## Release gates

- No claim of Hindi/Marathi model support before measured validation.
- No factual verdict without traceable trusted evidence.
- No deepfake detection claim before an integrated and evaluated media model.
- No production accuracy claim based only on synthetic data.
- Keep UNVERIFIED as the default when evidence is insufficient.

## Scope note

The existing pre-hackathon proof of concept should be disclosed if event rules restrict pre-existing code as part of a Phase 2 prototype. Use the organisers' instructions to decide what can be reused during the 36-hour build.
