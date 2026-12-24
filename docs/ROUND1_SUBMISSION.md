# HackNova'27 — PRISM Round 1 technical brief

## Problem statement

Citizens encounter AI-enabled scams and misinformation in messages, social feeds, screenshots and shared media. It is difficult to judge whether a picture is AI-generated, a face has been altered, or a message is trying to pressure someone into an unsafe action. Existing checks are fragmented and often require users to upload content to another service.

## Proposed solution

**PRISM — Privacy-first Reality Intelligence & Safety Monitor** is an Android contextual trust lens. Users select/share a photo or video, or approve one screen frame. PRISM checks the image for AI-generation signals, checks detected faces for possible manipulation, samples video at multiple moments, and reads visible text for scam-like wording. The vision models, face detection and OCR run on-device.

The media flow needs no typed prompt, cloud inference key or API server.

## PS 4.3 alignment

- **AI-enabled fraud:** local English text model highlights scam wording such as urgency, impersonation and payment pressure.
- **AI-generated media:** an offline image model checks photos and sampled video frames.
- **Deepfake faces:** local face detection finds face regions; a separate face classifier checks for signs of manipulation.
- **Citizen protection:** PRISM explains its findings in plain English and suggests checking the original source before sharing.
- **Privacy:** user-initiated inputs, local inference, one-shot MediaProjection consent and no network permission in the shipped APK.
- **Responsible AI:** AI-generation, face-manipulation and text-scam signals are distinct rather than a single opaque true/false label.

## Distinctive USP

**An in-context, fully offline media trust check with two specialist vision models.**

Rather than asking users to paste a prompt into a chatbot, PRISM accepts the photo or video they are already looking at. One model checks for broad AI-generated imagery; another checks detected faces for manipulation. The same pipeline samples video at multiple moments and reports the result in human language.

## What is implemented in the Android proof of concept

- Draggable floating lens and contextual action panel.
- Android selected-text handoff for compatible apps.
- Photo/video picker and Android share-sheet routes.
- User-approved Android MediaProjection capture of one currently visible frame.
- Detectra v3 on-device AI-image screening.
- Deep-Fake Detector v2 on-device face-manipulation screening.
- Six-moment video review using both vision models.
- Bundled ML Kit face detection and Latin OCR.
- Offline English TF-IDF + Logistic Regression scam-wording signal model.
- Plain-language results and local scan history.
- No media upload or remote model inference.

## Scope kept separate

- Published fact-check lookup and source/provenance services are separate from the local vision pipeline.
- Audio/voice-clone analysis and dedicated temporal/lip-sync video models remain research targets.
- Hindi/Marathi OCR and scam-language performance need independent evaluation.
- The app's model scores are screening signals, not a guarantee or proof of authenticity.

## Demo storyboard (90–120 seconds)

1. Open the floating PRISM lens and show the contextual action panel.
2. Share a synthetic AI-generated image to PRISM and run the local scan.
3. Show the AI-generated image and face-manipulation findings.
4. Share a short synthetic deepfake video and show the multi-moment review.
5. Show scam-wording signals from text visible in a sample image.
6. Turn off Wi-Fi/mobile data and repeat a scan to demonstrate the on-device workflow.

## Evaluation plan

- **Android:** automated tests/lint/build, emulator model-load and inference tests, install/open checks on physical devices, overlay permission, MediaProjection grant/cancel/stop, share/picker flows, OCR and background/rotation behaviour.
- **ML:** evaluate on independent, representative and consented real/fake media; report precision, recall, F1, false-positive rate, calibration and subgroup results. Upstream model-card metrics are not PRISM accuracy.
- **Privacy:** verify merged manifest contains no Internet/network permission; verify selected media and OCR text are not sent to a service.
- **Responsible AI:** test false positives, manipulated media from different generators/codecs, accessibility and harms from over-trusting model outputs.

## Two-person execution

- **Krishna:** Android UX/overlay, screen capture/OCR, local inference pipeline, integration and demo.
- **Paarth:** backend research, optional trusted-source retrieval, evaluation datasets and red-team tests.

## Submission statement

PRISM is an offline-first Android proof of concept that brings media authenticity screening into the context where people encounter suspicious content. It uses separate on-device models for AI-generated images and manipulated faces, extends the checks across sampled video frames, and adds a local scam-wording signal for readable text.
