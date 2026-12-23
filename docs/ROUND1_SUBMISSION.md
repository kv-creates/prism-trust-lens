# HackNova'27 — PRISM Round 1 technical brief

## Problem statement

Citizens receive suspicious messages, screenshots and media through everyday
apps, but existing checks are fragmented and often ask users to trust a single
opaque “real/fake” label. PRISM proposes a user-controlled trust lens that
assesses the scam signals it can measure, separates that from factual and media
authenticity checks, and makes uncertainty explicit.

## PS 4.3 alignment

- AI-enabled fraud: local scam/manipulation signal assessment for selected text.
- Misinformation: explicit claim-verification dimension and online evidence
  retrieval boundary; no unsupported verdicts.
- Citizen protection: recommended safe next steps and plain-language explanation.
- Privacy: user-selected inputs, offline default, no silent screen reading.
- Accessibility and reach: Android-first contextual entry point; multilingual
  support is a roadmap item until separately tested.

## Distinctive USP

**A consent-based contextual trust lens, not another chatbot or one-score
deepfake detector.** Android users can invoke PRISM from selected text or the
share sheet, choose a screenshot, or tap the floating lens. The Trust Card keeps
scam risk, claim credibility, media authenticity and provenance separate.

## What exists now

- Android app builds and passes automated unit tests, lint and debug APK assembly.
- Draggable floating lens with contextual action panel.
- Android PROCESS_TEXT selected-text integration (supported host apps).
- Share-to-PRISM and user-selected image/screenshot input.
- Bundled on-device OCR for image text.
- English-only synthetic-data scam-risk model and local Trust Card.
- FastAPI API scaffold, health endpoint, request/response schema and tests.
- Model card and fairness/red-team evaluation protocol.

## What is proposed / not yet implemented

- Trusted-source online evidence retrieval and claim verdicts.
- Deepfake, voice-clone and video forensics.
- Provenance/content-credentials verification.
- Hindi/Marathi model and OCR evaluation.
- MediaProjection live screen capture.
- Production-grade provider security, rate limits and evidence corroboration.

## Demo storyboard (about 90 seconds)

1. Show a sample synthetic scam message and explain the user-selected input.
2. Tap the floating PRISM lens to reveal its compact action panel.
3. Demonstrate selected text through Android's text-selection action, or choose
   a screenshot from the system picker.
4. Show OCR text review, then run the offline model.
5. Show the Trust Card: scam risk is assessed; claim/media/provenance dimensions
   remain explicitly not checked or not assessed.
6. Show API health/docs and explain why the backend returns UNVERIFIED until a
   trusted-source provider is implemented and evaluated.

## Evaluation plan

- Android: unit tests, lint, install/open test on representative Android devices,
  overlay permission flow, PROCESS_TEXT support, picker/share and OCR flows.
- ML: independent synthetic test split; report precision, recall, F1, FPR and
  confusion matrix with dataset limitations.
- Backend: schema validation, safe failure behaviour, empty-evidence handling.
- Responsible AI: language-sliced fairness and red-team tests before making
  multilingual or high-confidence claims.

## Two-person execution

- Krishna: Android UX and overlay, mobile permissions, offline model integration,
  product docs and final integration.
- Paarth/Parth: FastAPI, evidence provider, claim verification, red-team tests,
  fairness evaluation and model/system card.

## Submission statement

PRISM is a working Android proof of concept plus a clearly scoped evidence
verification architecture. The demo must distinguish implemented capabilities
from proposed capabilities. It must never claim that the current synthetic
English classifier detects deepfakes or verifies facts.
