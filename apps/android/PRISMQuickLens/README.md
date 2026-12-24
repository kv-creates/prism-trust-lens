# PRISM QuickLens — Android implementation

Package: com.prism.quicklens  
App version: 2.0.0  
Hackathon alignment: HackNova'27 2.0 · TrustAI · PS 4.3

This module is the active Android application and the only packaged inference runtime. The separate services/api/ directory is a retained research prototype; it is not required by the Android scan flow.

## User flow

1. The user selects or shares an image/video, or approves a one-time Android screen capture.
2. PRISM decodes the selected content locally. Videos are sampled at up to six evenly spaced moments from the first 90 seconds.
3. Detectra v3 evaluates the full image or each sampled frame for an AI-generated-image signal.
4. Bundled ML Kit face detection identifies visible faces. Up to two face crops per frame are passed to Deep-Fake Detector v2.
5. Bundled ML Kit OCR reads visible text. The local English scam-wording model evaluates extracted text.
6. The app combines the available signals into a short human-readable result. A low model signal is not presented as proof of authenticity.

No prompt entry is required for image/video scans.

## Active on-device stack

| Component | Task | Runtime |
|---|---|---|
| Detectra v3 | AI-generated image screening | ONNX Runtime Android |
| Deep-Fake Detector v2 | Face-manipulation screening on locally detected face crops | ONNX Runtime Android |
| ML Kit face detection | Find face regions | Bundled ML Kit |
| ML Kit text recognition | Extract visible text | Bundled ML Kit |
| scam_model.json | English scam-wording risk signal | Local Kotlin implementation |
| Room / Preferences DataStore | Local scan history and settings | AndroidX |

## Offline boundary

- The manifest removes INTERNET and ACCESS_NETWORK_STATE permissions during manifest merging.
- The installed Android scan path does not call a remote inference endpoint and does not require a server URL or API key.
- The two ONNX weights are downloaded from pinned Hugging Face revisions during the Gradle build, SHA-256 checked, and packaged in the APK.
- At runtime, model files are read from APK assets and copied into app-private cache for ONNX Runtime.
- User-selected media and extracted OCR text stay on the device. Temporary media uses app-private cache; local scan history may retain text previews and result summaries.

## Build

Requirements: JDK 17, Android SDK 34, Gradle 8.7.

~~~bash
gradle --no-daemon clean testDebugUnitTest lintDebug assembleDebug
~~~

Output:

~~~text
app/build/outputs/apk/debug/app-debug.apk
~~~

## Tests

~~~bash
gradle --no-daemon testDebugUnitTest
gradle --no-daemon lintDebug
gradle --no-daemon assembleDebug
gradle --no-daemon connectedDebugAndroidTest
~~~

The Android instrumentation test is intended to load both bundled vision models and execute inference. The most recent recorded hosted CI attempt did not get as far as executing instrumentation tests because the emulator test-APK installation failed. See [the validation record](../../../docs/VALIDATION.md).

## Supported scope

- User-enabled floating lens and contextual action panel.
- Photo/video picker and Android share-sheet entry points.
- Android-authorized one-frame screen capture.
- AI-generated image screening.
- Face-manipulation screening on detected face crops.
- Six-moment video inspection with image models.
- Local OCR and English scam-wording signals.
- Plain-language results and local scan history.

Not included in this build: audio/voice-clone analysis, temporal video forensics, lip-sync detection, C2PA provenance verification, reverse-image search, online claim verification, and validated Hindi/Marathi scam detection.

## Technical documentation

- [System architecture](../../../docs/architecture/system-overview.md)
- [On-device model card](../../../docs/MODEL_CARD_ON_DEVICE.md)
- [Privacy and data policy](../../../docs/DATA_POLICY_AND_PRIVACY.md)
- [Third-party notices](../../../docs/THIRD_PARTY_NOTICES.md)
