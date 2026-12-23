# PRISM Product Brief

**Project:** PRISM — Privacy-first Reality Intelligence & Safety Monitor  
**Hackathon:** HackNova'27 2.0 — TrustAI PS 4.3  
**Platform:** Android proof of concept  
**Status:** Working prototype with explicitly scoped capabilities

## One-line proposition

An Android contextual trust lens that lets people inspect selected messages or screenshots using an offline English scam/manipulation signal model — without silently reading other apps or uploading content by default.

## What PRISM is

PRISM is a user-controlled inspection workflow, not a chatbot and not a universal deepfake detector. The user taps a floating lens, supplies text through Android's text-selection/share actions or manually, or chooses an image. Images are processed with on-device OCR; the extracted text can then be assessed by the offline English scam-signal model.

The Trust Card separates four dimensions instead of merging them into one “real/fake” score:

| Dimension | Intended question | Current Android status |
|---|---|---|
| Scam / manipulation risk | Are urgency, impersonation, credential or payment-pressure signals present? | **Assessed for English text** |
| Claim credibility | Is the factual claim supported, contradicted, misleading or unknown? | **Not checked** — no trusted-source provider connected |
| Media authenticity | Are image/audio/video manipulation indicators present? | **Not assessed** — OCR is not media authentication |
| Media provenance | Are content credentials or source-history indicators available? | **Not checked** |

The four product-level result states are HIGH RISK, MISLEADING / CONTRADICTED, EVIDENCE SUPPORTS and UNVERIFIED. The current offline classifier only supplies a scam-risk signal; LOW_RISK never means factually verified or safe.

## Core principles

- **User initiated:** users select or share every item; no background screen reading.
- **Privacy first:** current OCR and model assessment run on-device; no automatic content upload.
- **Offline first:** the current Android scan flow works without a network.
- **Evidence aware:** the future evidence service must expose sources, dates and corroboration before returning factual verdicts.
- **Transparent uncertainty:** NOT_CHECKED and NOT_ASSESSED are valid outcomes.
- **Language honesty:** current model is English-only and bundled OCR uses Latin script. Hindi/Marathi support is a validation target, not a current claim.
- **No false certainty:** synthetic model metrics are not presented as real-world accuracy.

## What is implemented

- Draggable floating lens with animated contextual action panel.
- Android PROCESS_TEXT selected-text entry point in supported apps.
- ACTION_SEND text/image share routes.
- Manual text input, image/screenshot picker and camera photo.
- Bundled on-device ML Kit Latin OCR.
- Offline English TF-IDF + Logistic Regression scam-signal assessment.
- Trust Card with separate assessed/unassessed dimensions.
- Room scan history and Preferences DataStore settings.
- FastAPI health/verify scaffold and shared API contract; current backend returns UNVERIFIED.

## Not implemented in this build

- Live MediaProjection screen capture.
- AccessibilityService or hidden screen scraping (intentionally excluded).
- Deepfake, voice-clone, video or pixel-level image forensics.
- Trusted-source factual claim verification or provenance validation.
- Hindi/Marathi model or OCR evaluation.
- Android online-verification integration.

## Round 1 success criteria

- A working, demonstrable Android user flow.
- Clear PS 4.3 mapping and distinctive contextual-lens USP.
- Reproducible model limitations and synthetic-only evaluation disclosure.
- Backend contract and separate two-person workstreams.
- A defensible roadmap for evidence retrieval, fairness and media forensics.
