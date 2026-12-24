# PRISM QuickLens — third-party notices and licensing

This document inventories the two model-weight files fetched by the Android build and the principal inference libraries used by the Android module. It is not legal advice or a substitute for retaining upstream license files and reviewing all transitive dependencies before redistribution.

## Bundled model weights

| Asset | Upstream source | Pinned revision | Upstream license declaration | SHA-256 |
|---|---|---|---|---|
| Detectra v3 model.onnx | [TensorFold/detectra-v1](https://huggingface.co/TensorFold/detectra-v1) | d8709d3 | MIT | 1414b9aafaa01a644ed706224973f09b53a1388282104409862df9893b1b962b |
| Deep-Fake Detector v2 model_q4f16.onnx | [onnx-community/Deep-Fake-Detector-v2-Model-ONNX](https://huggingface.co/onnx-community/Deep-Fake-Detector-v2-Model-ONNX) | 4ea3d66dfb1bedca29727c6a0c6fa061d5f3f9c9 | Apache-2.0 | d3ac808c1e632abe7d62160e67db63d10f6a952ebc0507cf3b6d5cd0de4a2594 |

The Android Gradle build downloads each file from its pinned revision and verifies its SHA-256 digest before packaging. The checksums identify the expected model files; they do not independently certify model quality or training-data rights.

### Model provenance caveats

- The upstream model repositories provide their own license declarations. Preserve the applicable upstream license and attribution material when redistributing model files.
- A license attached to model weights does not automatically establish the licensing or consent status of every training image used upstream.
- PRISM has not independently audited the underlying training datasets for either model.
- Metrics in upstream model cards remain publisher-reported and are not PRISM evaluation results.

## Principal Android inference dependencies

| Dependency | Version | Purpose | Reference |
|---|---:|---|---|
| Microsoft ONNX Runtime Android | 1.32.0 | Local ONNX inference | [ONNX Runtime](https://onnxruntime.ai/) |
| Google ML Kit face detection | 16.1.7 | Local face localization | [Android documentation](https://developers.google.com/ml-kit/vision/face-detection/android) |
| Google ML Kit text recognition | 16.0.1 | Local OCR | [Android documentation](https://developers.google.com/ml-kit/vision/text-recognition/v2/android) |

AndroidX, Kotlin, Gradle plugins, and other direct/transitive dependencies are declared in the Android module's Gradle files. Their respective license notices remain applicable. Generate and review a complete dependency-license inventory before publishing a signed release.

## PRISM source-code licensing

There is currently no root LICENSE file in this repository. Do not assume that PRISM's source code is licensed under MIT, Apache-2.0, or another open-source license. A source-code license must be selected and added by the project owner before granting downstream reuse rights.

## Review before release

- [ ] Preserve the upstream model licenses and notices for both weights.
- [ ] Re-check the exact model revisions and SHA-256 values in app/build.gradle.kts.
- [ ] Generate a complete direct and transitive Android dependency license report.
- [ ] Review the model training-data provenance statements in both upstream model cards.
- [ ] Add a root source-code license only after the project owner chooses the intended terms.
