# Problem Definition

**Project:** PRISM  
**Hackathon:** HackNova'27 2.0 — TrustAI PS 4.3

## The problem

People encounter suspicious messages, screenshots and media through everyday apps. Messages can create urgency, impersonate trusted organisations or pressure someone to share credentials or transfer money. Users often have to leave the conversation and work out what to trust.

A useful response needs to distinguish different questions:
- Does the text contain scam or manipulation signals?
- Is there a published fact-check review for a factual claim?
- Has an image, audio clip or video been manipulated?
- Is there verifiable source or provenance information?

A single real/fake output can hide the fact that one of these questions was not checked. Personal messages and screenshots should not be uploaded automatically as the default way to obtain help.

## PRISM's product thesis

PRISM is a user-controlled contextual lens. Users inspect selected text, shared content, an image or one Android-consented current-screen frame. OCR and an English scam-signal model run locally; optional online lookup can add published fact-check references. The Trust Card keeps risk signals, external evidence and unassessed media dimensions separate.

## Refined PS 4.3 problem statement

> Citizens need a privacy-respecting way to inspect suspicious digital content and understand which risk signals can be assessed locally, which claims require independent evidence, and which media checks remain unavailable — without being misled by a single opaque fake/real score.

## Current proof-of-concept scope

- Android floating lens and contextual action panel.
- User-selected text through PROCESS_TEXT, Share or manual entry.
- User-selected image/screenshot and camera photo.
- One visible screen frame after explicit Android MediaProjection consent.
- On-device Latin OCR.
- Offline English scam/manipulation signal assessment.
- Optional published fact-check references through FastAPI /v1/analyze when enabled and configured.
- Trust Card with distinct matched / no-match / unavailable / not-checked / not-assessed states.

## Known gaps

- No pixel-level image manipulation or deepfake model.
- No audio, voice-clone or video forensics.
- No Content Credentials/C2PA provenance validation.
- No whole-page or scroll-aware screen reasoning.
- No general visual reasoning over arbitrary screen elements.
- Hindi/Marathi model and OCR performance has not been measured.
- Offline classifier uses synthetic data only and is not real-world validated.
- Optional online lookup requires a hosted/reachable backend and provider key.

These are future engineering and evaluation targets, not completed features.

## Guiding constraints

- User initiated: inspect only content the user selects, shares or explicitly captures.
- Privacy first: no silent screen monitoring or automatic media upload.
- Separate scam risk, published claim reviews, media authenticity and provenance.
- LOW_RISK must never be displayed as verified safe.
- NO_MATCH does not establish truth; UNAVAILABLE preserves uncertainty.
