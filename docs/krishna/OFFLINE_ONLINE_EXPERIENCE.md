# Offline and Optional Online Experience

**Project:** PRISM QuickLens  
**Current build:** Android offline-first proof of concept

## Default path — on-device

1. The user provides text through Android PROCESS_TEXT, Share, paste/type, image OCR or a user-approved current-screen capture.
2. OCR for selected images and screen captures runs on-device with the bundled ML Kit Latin recognizer.
3. The offline English TF-IDF + Logistic Regression model assesses scam/manipulation language signals.
4. The Trust Card reports the local risk result and keeps claim evidence, media authenticity and provenance separate.
5. Scan history and settings remain on-device.

The offline assessment works without internet and does not send selected text or captured frames to a server.

## Current-screen inspection

- The user taps Inspect current screen from the floating lens.
- The floating lens hides so it is not included in the capture.
- A transparent consent activity launches Android's MediaProjection system dialog while the source app remains visible.
- Each capture requires Android's explicit consent.
- PRISM captures one visible display frame and performs OCR locally.
- The captured bitmap is not sent to the backend. The user reviews extracted text before choosing to analyse it.
- This does not read a full scrollable page, inspect protected/secure content or run continuously.

## Optional online published fact-check lookup

Online lookup is off by default and controlled by the Optional published fact-check lookup setting.

When both conditions are true:
- the user has enabled the setting; and
- the app build contains a configured PRISM API base URL,

the app sends reviewed text (maximum 5,000 characters) to Paarth's FastAPI POST /v1/analyze endpoint. The backend may query Google Fact Check Tools using a server-side key and returns published ClaimReview references.

Android displays publisher, title, publisher rating, review date and source URL as reported. Publisher ratings are not converted into a PRISM true/false verdict.

The default CI APK has no API base URL configured, so the optional online toggle is disabled. A live endpoint and server-side provider key are required for online results.

## Result semantics

| State | Meaning |
|---|---|
| matched | One or more published fact-check references were returned. |
| no_match | No matching published review was found. This does not prove the claim true. |
| unavailable | Provider, configuration or network lookup was unavailable. Local risk remains visible. |
| not_checked_offline | No online lookup was requested. |

A low scam-risk score is not a safety guarantee. A missing fact-check result is not proof of truth. OCR does not authenticate image pixels.

## Current limits — do not claim in the demo

- Whole-page or scroll-aware screen reasoning.
- General visual reasoning over arbitrary screen elements.
- Pixel-level image manipulation or deepfake detection.
- Audio, voice-clone or video forensics.
- Content Credentials/C2PA or other provenance verification.
- Validated Hindi or Marathi model/OCR performance.
- Real-world fraud-detection accuracy.

The current classifier is English-oriented and uses synthetic training/evaluation data. Its reported metrics are not real-world performance estimates.
