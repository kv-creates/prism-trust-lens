# PRISM QuickLens — active Android architecture

**Current implementation:** Android 2.0.0, offline media screening.  
**Not in this diagram:** the retained FastAPI research prototype under services/api/.

## Data flow

~~~mermaid
flowchart TD
    A["User-selected photo / video / one screen frame"] --> B["Android local media decoder"]
    B --> C["Single photo or up to 6 video frames"]
    C --> D["Detectra v3<br/>AI-image signal"]
    C --> E["ML Kit face detector"]
    E --> F["Up to 2 largest face crops per frame"]
    F --> G["Deep-Fake Detector v2<br/>face signal"]
    C --> H["ML Kit OCR"]
    H --> I["scam_model.json<br/>English text signal"]
    D --> J["Plain-language result"]
    G --> J
    I --> J
    J --> K["Local scan history"]
~~~

## Runtime components

| Component | Runtime | Responsibility |
|---|---|---|
| PrismMultimodalActivity | Android / Kotlin | User-selected media flow, decoding, video sampling, OCR orchestration, result presentation |
| OfflineMediaDetector | ONNX Runtime Android | Runs AI-image and face-manipulation models |
| Detectra v3 | ONNX / ViT-S/16 | Image-level AI-generation signal |
| Deep-Fake Detector v2 | ONNX / ViT-Base | Face-crop manipulation signal |
| ML Kit face detection | Bundled ML Kit | Finds face boxes; does not classify faces as fake |
| ML Kit text recognition | Bundled ML Kit | Extracts visible Latin-script text |
| scam_model.json | Kotlin implementation | English scam-wording risk signal |
| Room | AndroidX | Local scan-history records |

## Video contract

The app samples up to six evenly spaced frames from the first 90 seconds. Each sampled frame receives an AI-image check. Detected faces are cropped and checked separately, with a maximum of two face crops per frame. Scores are aggregated into an image/face screening summary.

This is **not** a dedicated temporal video detector. The Android scan does not analyze audio, voice cloning, lip-sync, or every frame of the source video.

## Model output contract

The app maps model signals into cautious, human-readable categories. The model outputs are not calibrated probabilities of fraud or proof of authenticity. Missing/invalid model output is treated as inconclusive rather than as a positive authenticity claim.

The active preprocessing, model revisions, licenses, and upstream-reported metrics are in [MODEL_CARD_ON_DEVICE.md](../MODEL_CARD_ON_DEVICE.md).

## Network and privacy boundary

The Android manifest removes INTERNET and ACCESS_NETWORK_STATE permissions during manifest merging. Model weights are fetched by Gradle at build time, SHA-256 verified, and bundled into the APK. Runtime inference reads packaged model assets locally.

Selected media and OCR text are not sent to a PRISM server by the Android media path. Temporary media is staged in app-private cache; local scan history may retain text previews and result summaries.

## Separate backend prototype

services/api/ is retained for research and is not imported by the Android scan flow. Its model cards and service documentation must not be used as evidence of what is running inside the Android APK.
