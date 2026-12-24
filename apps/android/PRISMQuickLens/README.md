# PRISM QuickLens — Android implementation

| Property | Value |
|---|---|
| Package | com.prism.quicklens |
| App version | 2.0.0 |
| Platform | Android 8.0+ (API 26+) |
| Compile / target SDK | 34 / 34 |
| Build tool | Gradle 8.7 |
| Hackathon alignment | HackNova'27 2.0 · TrustAI · PS 4.3 |

This is the active Android application. The FastAPI code under services/api/ is retained separately for research and tests; it is not required by, or integrated into, the current Android scan path.

## User flow and analysis

1. The user selects or shares an image/video, uses the floating lens, or approves a one-frame screen capture through Android's MediaProjection consent.
2. PRISM decodes selected media locally. Videos are sampled at up to six evenly spaced moments from the first 90 seconds.
3. Detectra v3 evaluates the image or each sampled video frame for AI-generated-image signals.
4. Bundled ML Kit face detection locates faces. Up to two selected face crops per frame are evaluated by Deep-Fake Detector v2.
5. Bundled ML Kit OCR extracts visible Latin-script text. The local English scam-wording model evaluates extracted wording.
6. Available signals are presented separately in a human-readable result. A low model score is not proof of authenticity.

Media scans do not require a typed prompt.

## Active on-device stack

| Component | Task | Runtime |
|---|---|---|
| Detectra v3 | AI-generated-image screening | ONNX Runtime Android |
| Deep-Fake Detector v2 | Face-crop manipulation screening | ONNX Runtime Android |
| ML Kit face detection | Face localisation | Bundled ML Kit dependency |
| ML Kit text recognition | Visible Latin-script OCR | Bundled ML Kit dependency |
| scam_model.json | English scam-wording risk signal | Local Kotlin implementation |
| Room / Preferences DataStore | Local scan history and settings | AndroidX |

## Offline and privacy boundary

- The installed Android media path does not call the separate API prototype or a remote inference endpoint.
- The source manifest includes merge directives removing Internet and network-state permissions. Check the merged manifest of the exact release build before distribution.
- The two ONNX weights are downloaded from pinned Hugging Face revisions during Gradle builds, verified by SHA-256, and packaged into the APK.
- At runtime, model files are read from APK assets and staged in app-private cache for ONNX Runtime.
- User-selected media and extracted OCR text are processed locally. Local scan history may retain text previews and result summaries.

## Build

Requirements: JDK 17 and Android SDK 34. The checked-in launcher scripts bootstrap Gradle 8.7.

macOS/Linux:

~~~bash
chmod +x gradlew
./gradlew clean testDebugUnitTest lintDebug assembleDebug
~~~

Windows:

~~~powershell
.\gradlew.bat clean testDebugUnitTest lintDebug assembleDebug
~~~

APK output:

~~~text
app/build/outputs/apk/debug/app-debug.apk
~~~

This is a debug build, not a signed Play Store release.

## Tests

~~~bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
./gradlew connectedDebugAndroidTest
~~~

The instrumentation test is intended to load both bundled ONNX models and execute inference. Its result must be read from the linked [GitHub Actions workflow](https://github.com/kv-creates/prism-trust-lens/actions/workflows/prism-android-ci.yml); do not infer that it passed from a successful compile or APK upload. See [VALIDATION.md](../../../docs/VALIDATION.md).

## Supported scope and exclusions

The current app includes the floating lens, supported picker/share flows, one-frame user-consented capture, image screening, face-crop screening, sampled-frame video screening, local OCR, English scam-wording screening, and local scan history.

It does not include audio/voice-clone analysis, temporal video forensics, lip-sync detection, C2PA provenance verification, reverse-image search, online claim verification, or validated Hindi/Marathi scam classification.

## Technical documentation

- [System architecture](../../../docs/architecture/system-overview.md)
- [On-device model card](../../../docs/MODEL_CARD_ON_DEVICE.md)
- [Privacy and data policy](../../../docs/DATA_POLICY_AND_PRIVACY.md)
- [Third-party notices](../../../docs/THIRD_PARTY_NOTICES.md)
- [Validation record](../../../docs/VALIDATION.md)
