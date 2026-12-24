<div align="center">

# PRISM QuickLens

**An Android proof of concept for on-device screening of AI-generated images, possible face manipulation, and scam-like text.**

HackNova'27 2.0 · TrustAI · Problem Statement 4.3

![Android](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/language-Kotlin-7F52FF?logo=kotlin&logoColor=white)
![ONNX Runtime](https://img.shields.io/badge/vision-ONNX%20Runtime-005CED)
![Processing](https://img.shields.io/badge/media%20inference-on--device-167D58)

[Android app](apps/android/PRISMQuickLens/README.md) · [Architecture](docs/architecture/system-overview.md) · [Model cards](docs/MODEL_CARD_ON_DEVICE.md) · [Privacy](docs/DATA_POLICY_AND_PRIVACY.md) · [Validation](docs/VALIDATION.md)

</div>

---

## What it is

PRISM QuickLens is a user-initiated Android media-screening app. A person can select or share a photo or video, use the floating lens, or approve a one-frame screen capture through Android's system consent flow. The Android scan path runs its vision, face-localisation, OCR, and English text-risk checks locally.

PRISM reports **separate screening signals**, not a universal real/fake verdict. A model result is not proof that content is authentic, manipulated, fraudulent, or safe.

## Implemented Android scope

| Area | What the current Android app does |
|---|---|
| AI-generated image screening | Runs the bundled Detectra v3 ONNX image classifier on a selected image or sampled video frame. |
| Face-manipulation screening | Uses bundled ML Kit face detection to locate faces, then runs Deep-Fake Detector v2 on selected face crops. Face localisation itself does not determine whether a face is fake. |
| Video screening | Samples up to six evenly spaced frames from the first 90 seconds and applies the image and face-crop checks to those frames. |
| Visible text | Uses bundled ML Kit Latin-script OCR and a local English scam-wording model. OCR extracts text; it does not authenticate image pixels. |
| Contextual entry points | Includes the floating lens, supported share/picker flows, and one-frame screen capture after Android MediaProjection consent. |
| Local records | Stores scan summaries and settings locally. History may include text previews and result summaries. |

### What is deliberately not claimed

- No audio, voice-clone, lip-sync, or temporal video-forensics model is part of the Android scan.
- Video analysis does not inspect every frame; a manipulation between sampled frames may be missed.
- No reverse-image search, news search, public fact-check lookup, or C2PA credential verification is part of the current Android offline scan.
- Hindi and Marathi scam-classifier performance is not validated. The OCR dependency is configured for Latin script.
- The vision models have not been independently benchmarked by PRISM on a representative, held-out real-world dataset. Upstream model-card metrics are not PRISM results.
- The local scam-wording model was developed with synthetic examples. Its model card records a material false-positive rate on its small synthetic test split; this is not a real-world performance estimate.
- The repository does not contain a signed Play Store release build or a root source-code licence.

## How Android analysis flows

~~~mermaid
flowchart TD
    A["User selects / shares media"] --> B["Local decode"]
    B --> C["Photo or sampled video frames"]
    C --> D["Detectra v3<br/>AI-image screening"]
    C --> E["Bundled ML Kit face detection"]
    E --> F["Selected face crops"]
    F --> G["Deep-Fake Detector v2<br/>face-crop screening"]
    C --> H["Bundled ML Kit OCR"]
    H --> I["Local English scam-wording model"]
    D --> J["Separate screening signals"]
    G --> J
    I --> J
    J --> K["Human-readable result"]
~~~

**Video sampling boundary:** up to six evenly spaced frames are extracted from the first 90 seconds. The Android app applies image-level models to those frames; it does not run a dedicated temporal video network.

## Models and runtime

| Component | Role in Android | Version / configuration |
|---|---|---|
| Detectra v3 | AI-generated-image screening | ViT-S/16, 384 × 384, ONNX |
| Deep-Fake Detector v2 | Face-crop manipulation screening | ViT-Base, 224 × 224, ONNX |
| ONNX Runtime Android | Executes both vision models locally | 1.32.0 |
| ML Kit face detection | Finds face regions for the face model | 16.1.7, bundled dependency |
| ML Kit text recognition | Extracts visible Latin-script text | 16.0.1, bundled dependency |
| Local scam-wording model | English text-risk signal | scam_model.json, evaluated by Kotlin code |
| Room / Preferences DataStore | Local scan history and settings | AndroidX |

The two ONNX weight files are retrieved by Gradle from pinned Hugging Face revisions, checked against fixed SHA-256 digests, and packaged into the APK. This requires network access during a first build if the model files are not already cached. Model weights are not downloaded by the installed app during a scan.

Model provenance, preprocessing notes, upstream licence declarations, and limitations are recorded in [the Android model card](docs/MODEL_CARD_ON_DEVICE.md) and [third-party notices](docs/THIRD_PARTY_NOTICES.md). Upstream licence declarations do not establish that every training item was licensed or consented.

## Privacy boundary

- Media screening is user-initiated; screen capture requires Android's MediaProjection consent.
- The Android media path is designed to perform inference locally and does not call the separate FastAPI research prototype.
- The manifest contains merge directives removing INTERNET and ACCESS_NETWORK_STATE permissions. Verify the **merged manifest of the exact release variant** before distribution; the source manifest alone is not a release audit.
- Selected media and OCR text are processed in the app. Temporary files may be staged in app-private cache.
- Local scan history can retain text previews and result summaries until the user clears it.
- Model weights are fetched at build time, not at scan time.

Read [DATA_POLICY_AND_PRIVACY.md](docs/DATA_POLICY_AND_PRIVACY.md) for the Android data-flow description. The separate API prototype has its own external-provider and upload behaviour; it is not part of this Android privacy boundary.

## Get the Android app running

### Requirements

- JDK 17
- Android SDK 34
- Android device or emulator running Android 8.0 (API 26) or later
- Network access for the initial Gradle dependency/model download, unless all required dependencies and model files are already cached

The repository includes Gradle bootstrap scripts configured for Gradle 8.7. On macOS/Linux:

~~~bash
cd apps/android/PRISMQuickLens
chmod +x gradlew
./gradlew --version
./gradlew clean testDebugUnitTest lintDebug assembleDebug
~~~

On Windows:

~~~powershell
cd apps/android/PRISMQuickLens
.\gradlew.bat --version
.\gradlew.bat clean testDebugUnitTest lintDebug assembleDebug
~~~

The debug APK is generated at:

~~~text
app/build/outputs/apk/debug/app-debug.apk
~~~

Install on a connected device:

~~~bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
~~~

This is a **debug APK**, not a Play Store release. Its bundled vision weights make the APK substantially larger than a typical utility app. If Android reports a signing-certificate conflict with an older locally installed debug build, uninstall that older build before installing this one.

### Android test tasks

~~~bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
./gradlew connectedDebugAndroidTest
~~~

The connected instrumentation test is intended to open both ONNX models and execute inference on a compatible emulator or physical device. Check the current workflow and [validation record](docs/VALIDATION.md) for its actual result; a successful compile or APK upload does not mean the instrumentation test passed.

## Working evidence

- [Android CI workflow](https://github.com/kv-creates/prism-trust-lens/actions/workflows/prism-android-ci.yml) records unit tests, lint, APK packaging, artifact upload, and the separate emulator instrumentation attempt.
- [VALIDATION.md](docs/VALIDATION.md) records job-level evidence and explicitly distinguishes completed checks from incomplete emulator tests.
- GitHub Actions debug artifacts are temporary and expire according to the workflow's retention setting. Use the Artifacts panel on the relevant run.

No benchmark numbers are presented here as PRISM's measured real-world accuracy. No genuine screenshots from the current running app have been committed yet. The SVG concepts from the early design phase were removed from the submission tree rather than shown as live app evidence. Follow [SCREENSHOT_CAPTURE.md](docs/SCREENSHOT_CAPTURE.md) to add authentic device captures.

## Repository map

~~~text
prism-trust-lens/
├── .github/
│   └── workflows/
│       └── prism-android-ci.yml       Android build + Python test workflow
├── apps/
│   └── android/
│       └── PRISMQuickLens/
│           ├── app/
│           │   └── src/
│           │       ├── main/
│           │       │   ├── assets/    Packaged local text-model asset
│           │       │   ├── kotlin/
│           │       │   │   └── com/prism/quicklens/
│           │       │   │       ├── database/  Room entities and DAO
│           │       │   │       ├── di/        Dependency wiring
│           │       │   │       ├── ml/        ONNX and local text inference
│           │       │   │       ├── model/     App and scan data models
│           │       │   │       ├── storage/   Cache and settings storage
│           │       │   │       └── ui/        Main, floating lens and capture UI
│           │       │   └── res/       Layouts, icons, themes and resources
│           │       ├── test/          JVM unit tests
│           │       └── androidTest/   On-device ONNX smoke/inference test
│           ├── gradle/                Version catalogue + wrapper config
│           ├── gradlew                Verified Gradle 8.7 bootstrap (Unix)
│           ├── gradlew.bat            Verified Gradle 8.7 bootstrap (Windows)
│           └── README.md              Android build and implementation notes
├── docs/
│   ├── architecture/                  Active Android architecture
│   ├── assets/screenshots/            Reserved for genuine app captures
│   ├── api/README.md                  Status of separate API research
│   ├── DATA_POLICY_AND_PRIVACY.md     Android data-flow and privacy boundary
│   ├── EVALUATION_MULTIMODAL.md        Archived synthetic prototype evaluation
│   ├── INDEX.md                       Documentation guide
│   ├── MODEL_CARD_MULTIMODAL.md       Retained API prototype model provenance
│   ├── MODEL_CARD_ON_DEVICE.md        Two vision models used by Android
│   ├── REFERENCES.md                  Papers, standards and official docs
│   ├── ROUND1_SUBMISSION.md            Hackathon technical brief
│   ├── SCREENSHOT_CAPTURE.md           Device screenshot checklist
│   ├── THIRD_PARTY_NOTICES.md          Model/dependency licensing notes
│   └── VALIDATION.md                  Dated build/test evidence
├── ml/
│   ├── data/                          Text-model training/test examples
│   ├── models/scam_model.json         Exported text-model artifact
│   ├── scripts/                       Prepare, train, export and evaluate
│   ├── README.md                      Text-model pipeline notes
│   └── test_fixtures.json             Model-pipeline test fixture
├── reports/
│   ├── fairness/                      Exploratory synthetic-slice protocol
│   ├── performance/                   Evaluation instructions and status
│   ├── privacy/                       API-prototype privacy checklist
│   ├── model-card.md                  Local English scam-wording model card
│   ├── api-prototype-model-card.md    Separate API model-card draft
│   └── README.md                      Report index
├── services/
│   ├── api/
│   │   ├── app/                       API endpoints and forensics adapters
│   │   ├── evaluation/                API evaluation notes
│   │   ├── examples/                  Illustrative response fixtures
│   │   ├── tests/                     API tests
│   │   └── README.md                  Separate FastAPI research prototype
│   ├── online_verification/README.md  Published-claim lookup policy
│   └── README.md                      Service index
├── tests/
│   └── evaluation/                    Blind synthetic holdout + evaluator tests
├── .gitignore
├── CONTRIBUTING.md
├── README.md
└── SECURITY.md
~~~

The empty iOS, generic deployment, and trust-engine placeholders have been removed: they contained no implementation. Empty .gitkeep scaffolding and tracked Python bytecode have also been removed. The active Android app and the retained research/evaluation code remain.

## Research references

The project documentation references the following work as technical and evaluation context:

- Dosovitskiy et al., *An Image is Worth 16×16 Words* (ICLR 2021) — Vision Transformer architecture.
- Park & Owens, *Community Forensics* (CVPR 2025) — generalisation across image generators.
- Rössler et al., *FaceForensics++* (ICCV 2019) — face-manipulation benchmark context.
- Yan et al., *DeepfakeBench* (NeurIPS 2023) — reproducible deepfake-evaluation methodology.
- NIST AI RMF 1.0 — voluntary AI risk-management framework.
- C2PA Technical Specifications — content provenance standard; C2PA verification is not implemented in this Android scan.

See [REFERENCES.md](docs/REFERENCES.md). These publications are not PRISM test results and do not imply that PRISM was trained or benchmarked on their datasets.

## Licensing and redistribution

There is currently **no root LICENSE file**. PRISM application source code should therefore not be assumed to be available under MIT, Apache-2.0, or any other open-source licence. The two upstream model repositories declare separate licences for their model weights; see [THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md). Review all source, model, and dependency terms before redistributing a build.

---

<div align="center">

**PRISM QuickLens** · User-initiated screening · Local Android inference · Explicit uncertainty

</div>
