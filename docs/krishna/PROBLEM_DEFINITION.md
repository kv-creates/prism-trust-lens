# Problem Definition

**Project:** PRISM  
**Hackathon:** HackNova'27 2.0 — TrustAI PS 4.3

## The problem

People encounter suspicious messages, screenshots and media through everyday apps. When a message creates urgency, impersonates a trusted organisation or pressures someone to share credentials or send money, the user often has to leave the conversation and work out what to trust.

A useful response needs to distinguish different questions:
- Does the text contain scam or manipulation signals?
- Is a factual claim supported by independent evidence?
- Has an image, audio clip or video been manipulated?
- Is there verifiable source or provenance information?

A single “real/fake” output can hide the fact that one of these questions was not checked. Privacy also matters: personal messages and screenshots should not be uploaded automatically as the default way to obtain help.

## PRISM's product thesis

PRISM proposes a user-controlled contextual lens: users explicitly select text or choose an image, and receive a plain-language result that separates scam-risk signals from factual and media-authenticity checks. Offline processing reduces dependence on connectivity and avoids unnecessary content uploads.

## Refined PS 4.3 problem statement

> Citizens need a privacy-respecting way to inspect suspicious digital content and understand which risk signals can be assessed locally, which claims require independent evidence, and which media checks remain unavailable — without being misled by a single opaque fake/real score.

## Current proof-of-concept scope

- Android floating lens and contextual action panel.
- User-selected text through Android PROCESS_TEXT, Share or paste/type.
- User-selected screenshot/image input and camera photo.
- On-device Latin OCR for extracting visible text.
- Offline English scam/manipulation signal assessment.
- Trust Card with explicit NOT_CHECKED / NOT_ASSESSED states.

## Known gaps

- No factual claim verification against trusted sources is active.
- No image/video/audio deepfake or voice-clone model is integrated.
- No content-provenance validation is active.
- Hindi/Marathi model performance has not been measured.
- Live screen capture is not implemented.

These are future validation and engineering targets. The current proof of concept does not claim to solve them.

## Guiding constraints

- User initiated: inspect only what the user selects or shares.
- Privacy first: no silent screen monitoring or automatic uploads.
- Separate scam risk, claim credibility, media authenticity and provenance.
- LOW_RISK must never be displayed as verified safe.
- UNVERIFIED is a valid result when evidence is absent or insufficient.
