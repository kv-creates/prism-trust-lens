<div align="center">

# PRISM QuickLens

**An offline Android trust lens for suspicious images, videos, faces, and visible text.**

HackNova'27 2.0 · TrustAI · Problem Statement 4.3

![Android](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/language-Kotlin-7F52FF?logo=kotlin&logoColor=white)
![ONNX Runtime](https://img.shields.io/badge/vision-ONNX%20Runtime-005CED)
![Privacy](https://img.shields.io/badge/media%20processing-on%20device-167D58)

[Android implementation](apps/android/PRISMQuickLens/README.md) · [On-device model card](docs/MODEL_CARD_ON_DEVICE.md) · [Privacy policy](docs/DATA_POLICY_AND_PRIVACY.md) · [Validation record](docs/VALIDATION.md)

</div>

---

## Overview

PRISM QuickLens is a user-initiated Android app for checking media in the context where it is encountered. A user can select or share an image or video, or explicitly approve a one-time screen capture. PRISM analyzes the selected content locally and presents a short explanation of the signals it found.

The Android scan path does not require a cloud endpoint, an API key, or a typed prompt.

## What PRISM checks

| Capability | Implementation |
|---|---|
| AI-generated image screening | Detectra v3 vision transformer, bundled as ONNX |
| Face-manipulation screening | Local face detection followed by Deep-Fake Detector v2 on face crops |
| Video inspection | Up to six evenly spaced frames from the first 90 seconds; image and face checks run on sampled frames |
| Visible-text screening | Bundled ML Kit OCR plus a local English scam-wording model |
| Contextual access | Floating lens, Android share sheet, photo/video picker, and one-frame screen capture after Android consent |
| Privacy | On-device inference; the app removes Internet and network-state permissions from the merged manifest |

PRISM keeps the image-generation signal, face-manipulation signal, and text-risk signal separate. A screening result is not a claim that a person, message, or media file is definitively authentic or fraudulent.

## How the scan works

~~~mermaid
flowchart TD
    A["User selects or shares media"] --> B["Local media decoding"]
    B --> C["Image / sampled video frames"]
    C --> D["Detectra v3<br/>AI-generated image signal"]
    C --> E["Bundled ML Kit face detection"]
    E --> F["Up to 2 face crops per frame"]
    F --> G["Deep-Fake Detector v2<br/>face-manipulation signal"]
    C --> H["Bundled ML Kit OCR"]
    H --> I["Local English scam-wording model"]
    D --> J["Evidence-aware result"]
    G --> J
    I --> J
    J --> K["Human-readable findings<br/>and explicit unknowns"]
~~~

### Processing details

1. **Input:** The user chooses a photo/video or grants Android's system permission for a one-time screen frame.
2. **Frame preparation:** A photo is analyzed as an image. A video is sampled at up to six evenly spaced moments within the first 90 seconds.
3. **AI-image signal:** Detectra v3 scores the full image or each sampled video frame for signs of AI generation.
4. **Face signal:** Bundled ML Kit locates faces locally. Up to two largest detected face regions per frame are cropped and passed to the separate face-manipulation model.
5. **Text signal:** Bundled OCR reads visible text. A local English-language model checks the extracted wording for scam-like patterns.
6. **Explanation:** PRISM turns available signals into plain-language findings. Missing or inconclusive signals are not silently treated as proof of authenticity.

## Product screenshots

**Runtime screenshot status:** genuine captures from a running Android device have not yet been committed to this repository. The older SVGs under docs/krishna/mockups/ are concept mockups from an earlier design stage; they are deliberately not presented as screenshots or implementation evidence.

Use the [screenshot capture checklist](docs/SCREENSHOT_CAPTURE.md) to add real, reproducible captures of the current 2.0.0 app. The repository currently includes the source, model cards, architecture, and automated build evidence, but not device screenshots.

## Privacy and data handling

- The Android manifest contains removal directives for Internet and network-state permissions; verify the merged manifest for every release build.
- Selected media, face crops, video frames, and OCR text are processed on the device. The Android scan path does not upload media to a PRISM server.
- Vision model weights are fetched from pinned upstream revisions at **build time**, verified by SHA-256, and packaged into the APK. An installed app does not download model weights when scanning.
- Temporary media is staged in app-private cache with a 32 MB media-cache limit and stale-file cleanup.
- Local scan history may retain text previews and risk summaries. It is separate from the original media file.
- Screen inspection is one-frame and user-consented through Android's MediaProjection flow. PRISM does not claim continuous screen recording or background surveillance.

See [DATA_POLICY_AND_PRIVACY.md](docs/DATA_POLICY_AND_PRIVACY.md) for the full data-flow description.

## Technology

| Layer | Technology |
|---|---|
| Android app | Kotlin, Android SDK 34, minimum Android API 26 |
| Vision inference | ONNX Runtime Android 1.32.0 |
| AI-image model | Detectra v3 (ViT-S/16, 384 × 384) |
| Face model | Deep-Fake Detector v2 (ViT-Base, 224 × 224) |
| Face localization | Google ML Kit face detection 16.1.7 |
| OCR | Google ML Kit text recognition 16.0.1 |
| Scam wording | Local model asset evaluated through Kotlin |
| Local persistence | Room and Preferences DataStore |

Both vision models are downloaded from pinned Hugging Face revisions by Gradle and checked against fixed SHA-256 digests before they enter the APK. See [the model card](docs/MODEL_CARD_ON_DEVICE.md) and [third-party notices](docs/THIRD_PARTY_NOTICES.md).

## Build and install

### Requirements

- Android Studio with Android SDK 34
- JDK 17
- Gradle 8.7 (the project wrapper is configured for Gradle 8.7)
- Internet access for the first build, so Gradle can retrieve the pinned model weights and dependencies

### Build a debug APK

From the repository root:

~~~bash
cd apps/android/PRISMQuickLens
gradle --no-daemon clean testDebugUnitTest lintDebug assembleDebug
~~~

The APK is written to:

~~~text
app/build/outputs/apk/debug/app-debug.apk
~~~

Install it on a connected Android device:

~~~bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
~~~

The artifact produced by CI is a **debug build**, not a Play Store release. If Android reports a signature conflict with an older local build, uninstall the previous PRISM package before installing the new debug APK.

The ONNX weights make the APK substantially larger than a typical utility app. Allow several hundred megabytes for build outputs and installation.

### Run the test tasks

~~~bash
gradle --no-daemon testDebugUnitTest
gradle --no-daemon lintDebug
gradle --no-daemon assembleDebug
gradle --no-daemon connectedDebugAndroidTest
~~~

The final command runs the instrumented model-load/inference test on a connected emulator or device. The current CI runner has not completed that step; see the dated [validation record](docs/VALIDATION.md) instead of assuming it passed.

## Working proof and build artifacts

- [GitHub Actions history](https://github.com/kv-creates/prism-trust-lens/actions/workflows/prism-android-ci.yml) contains the build, unit-test, lint, APK packaging, backend prototype test, and attempted emulator instrumentation runs.
- The workflow uploads a PRISM-QuickLens-debug artifact after the Android build/test/lint stages. GitHub Actions artifacts are temporary and expire; the latest available artifact is linked from its workflow run.
- [Validation record](docs/VALIDATION.md) documents exactly which CI stages passed and which Android emulator stage did not execute successfully.

A green compile or unit-test result is not equivalent to an independent deepfake benchmark, a full-device QA pass, or proof that a model can detect every manipulation.

## Model scope and limitations

PRISM is a screening aid, not a forensic authority.

| Area | Current boundary |
|---|---|
| AI-generated images | Detectra v3 classifies image-level signals; distribution shift, edits, crops, screenshots, and new generators can affect results |
| Manipulated faces | The face model evaluates detected face crops; it does not establish identity or detect every kind of image edit |
| Video | Six sampled frames are checked with image models; there is no dedicated temporal video network |
| Audio | Voice cloning, synthetic speech, and audio/video synchronization are not analyzed by this Android scan path |
| Text | Scam wording is English-oriented; Hindi, Marathi, and code-switched performance is not validated |
| Provenance and fact-checking | C2PA credentials, reverse-image search, news search, and published fact-check lookup are not part of this offline scan |
| Verdicts | A low signal means only that the model did not produce a strong signal; it does not verify that media is genuine |

Publisher-reported model metrics are identified as such in the model card. PRISM has not independently reproduced those numbers or established device-specific, India-focused precision/recall.

## Research and standards

The implementation and its limitations are documented against primary research and standards, including:

- Vision Transformers: Dosovitskiy et al., *An Image is Worth 16×16 Words* (ICLR 2021).
- Generalization in AI-image detection: Park & Owens, *Community Forensics* (CVPR 2025).
- Deepfake evaluation protocol: Yan et al., *DeepfakeBench* (NeurIPS 2023).
- Face-manipulation benchmark context: Rössler et al., *FaceForensics++* (ICCV 2019).
- Responsible AI risk practices: NIST AI RMF 1.0.
- Content provenance: C2PA Technical Specifications.

These works provide research and governance context. They are not independent validation results for PRISM. See [REFERENCES.md](docs/REFERENCES.md).

## Repository map

~~~text
.
├── apps/android/PRISMQuickLens/   Android application and tests
├── docs/
│   ├── architecture/              System architecture
│   ├── DATA_POLICY_AND_PRIVACY.md Data handling and privacy
│   ├── MODEL_CARD_ON_DEVICE.md    Active Android model card
│   ├── MODEL_CARD_MULTIMODAL.md   Separate retained API prototype models
│   ├── REFERENCES.md              Papers, standards, and official docs
│   ├── SCREENSHOT_CAPTURE.md       Device screenshot procedure
│   ├── THIRD_PARTY_NOTICES.md     Model/dependency licensing notes
│   └── VALIDATION.md              Dated build/test evidence
├── reports/                       Evaluation and fairness reporting notes
├── services/api/                  Separate research API prototype
└── tests/                         Backend and evaluation tests
~~~

The static GitHub Pages brochure has been removed because it duplicated this README and contained outdated TFLite-era claims. The Android application does not depend on a website.

## Licensing

The repository does not currently contain a root LICENSE file, so the PRISM source code should not be assumed to be MIT-, Apache-, or otherwise open-licensed. The two downloaded model weights carry their own upstream license declarations. Review [THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md) before redistribution.

---

<div align="center">

**PRISM QuickLens** · User-initiated checks · Local inference · Explicit uncertainty

</div>
