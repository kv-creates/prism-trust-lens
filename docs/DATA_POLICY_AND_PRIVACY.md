# PRISM QuickLens — data policy and privacy safeguards

**Scope:** the Android 2.0.0 offline media scan. This document does not describe the separate retained API research prototype.

## Runtime data flow

The shipped Android scan path performs media screening locally:

- The user selects/shares an image or video, or explicitly approves a one-time screen capture using Android's MediaProjection consent.
- Selected media is decoded on-device. Video inspection samples up to six evenly spaced frames from the first 90 seconds.
- Detectra v3, face detection, Deep-Fake Detector v2, OCR, and the local English scam-wording model run on the device.
- The Android manifest includes removal directives for INTERNET and ACCESS_NETWORK_STATE; the merged release manifest must be checked as part of release validation.
- The Android media flow does not upload selected media or OCR text to a PRISM endpoint, and it does not require a cloud inference API key.

## Data retained locally

- Original media is not intentionally stored as a scan-history attachment.
- Camera/screen media may be staged temporarily in app-private cache.
- The media cache is bounded to 32 MB and contains stale-file cleanup logic for files older than 24 hours.
- Local scan history may store text previews and risk/result summaries using Room. These are local app data, not remote records.
- The user can clear scan history from the app's privacy/settings flow. Temporary media cache is managed separately by the app.

Do not use personal, confidential, or sensitive content in public demo screenshots.

## Model packaging and build-time network access

The two vision models are retrieved by Gradle from pinned Hugging Face revisions when a build needs the model asset:

| Model | Pinned revision | SHA-256 |
|---|---|---|
| Detectra v3 | d8709d3 | 1414b9aafaa01a644ed706224973f09b53a1388282104409862df9893b1b962b |
| Deep-Fake Detector v2 | 4ea3d66dfb1bedca29727c6a0c6fa061d5f3f9c9 | d3ac808c1e632abe7d62160e67db63d10f6a952ebc0507cf3b6d5cd0de4a2594 |

Gradle verifies the downloaded file's expected size and SHA-256 before packaging it into the APK. This is a **build-time** network dependency. The installed application uses the packaged assets and does not download models while scanning.

## Screen capture and overlay permissions

- The floating lens requires the Android overlay permission and is user-enabled.
- A screen scan requires the Android system's MediaProjection consent flow for one frame.
- PRISM does not claim continuous screen recording or AccessibilityService-based reading.
- Users can revoke Android permissions through system settings.

## Responsible interpretation

Model output is a signal, not a forensic verdict. A high signal does not by itself prove fraud or intentional manipulation; a low signal does not prove that media is genuine. PRISM does not use a model result to identify a person or determine intent.

## Separate research prototype

The services/api/ code is not packaged into the Android app. Any future online evidence service would need a separate data-flow review, explicit user choice, retention policy, server security review, and updated privacy notice before it could be described as part of the Android product.
