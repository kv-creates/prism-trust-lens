# Problem Definition

**Project:** PRISM  
**Hackathon:** HackNova'27 2.0 — TrustAI PS 4.3

## The problem

People encounter suspicious messages, screenshots, AI-made pictures and manipulated videos inside everyday apps. Messages can create urgency, impersonate trusted organisations or pressure someone to share credentials or transfer money. Deepfakes and AI-generated media make it harder to judge content at a glance.

A useful response should help people understand two different kinds of risk:
- Is the media likely AI-generated or has a visible face possibly been manipulated?
- Does the text contain scam or manipulation signals?

The experience should be quick, readable and privacy-respecting. A user should not need to leave a conversation, upload a private image or type a prompt just to request a basic media check.

## PRISM's product thesis

PRISM is a user-controlled contextual lens. A user selects or shares a photo/video, or approves a one-time screen capture. Bundled vision models, face detection, OCR and English scam-wording analysis run locally. The output is a short explanation that distinguishes AI-generation signals, face-editing signals and suspicious wording.

## Refined PS 4.3 problem statement

> Citizens need a fast, privacy-first way to inspect suspicious digital content and recognize possible AI-generated media, face manipulation and scam signals without handing personal content to a remote service or interpreting an opaque real/fake score.

## Current Android proof-of-concept scope

- Floating lens and user-invoked contextual action panel.
- Photo/video picker and Android share-sheet entry points.
- One Android-consented current-screen frame.
- On-device AI-generated image screening using Detectra v3.
- On-device face-region detection and face-manipulation screening using Deep-Fake Detector v2.
- Six-moment video inspection using the two image models.
- On-device Latin OCR and offline English scam-wording model.
- Plain-language result card.
- Local scan history and privacy controls.
- No network permission or remote media inference.

## Separate evidence capabilities

Published fact-check references and source/provenance checks are distinct from image-model signals. The optional API prototype in `services/api/` is separate; it is not needed for the on-device media scan.

## Remaining research targets

- Dedicated temporal video model and lip-sync analysis.
- Audio and voice-clone model suitable for mobile deployment.
- Content Credentials/C2PA provenance validation.
- Whole-page or scroll-aware screen reasoning.
- Hindi/Marathi model and OCR evaluation.
- Independent, consented test set covering Indian social-media media formats, codecs, screen captures and current image/video generators.

These targets are not described as shipped features. The current app does not claim to prove that any item is genuine or fake.

## Guiding constraints

- User initiated: inspect only content the user selects, shares or explicitly captures.
- Privacy first: no silent screen monitoring or automatic media upload.
- Explain AI-generation, face-editing and scam-wording signals separately.
- Do not show a low-risk signal as proof of safety.
- Keep every scan local to the device.
