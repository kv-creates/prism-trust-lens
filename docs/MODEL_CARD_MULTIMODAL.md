# Retained API prototype — separate model cards

> **Important scope boundary:** this file documents the optional server-side research prototype under services/api/. These models and services are **not packaged in the Android 2.0.0 APK** and are not part of the offline Android media scan. The active Android model card is [MODEL_CARD_ON_DEVICE.md](MODEL_CARD_ON_DEVICE.md).

The sections below are retained for research traceability. They must not be cited as capabilities of the shipped Android build.

## A. Imager-1-Pro — prototype image screening

- Upstream: https://huggingface.co/Imagers/imager-1-pro
- Architecture: ConvNeXt-Base image classifier, 89M parameters; 224 × 224 RGB input.
- License stated by upstream: Apache-2.0.
- Deployment in the prototype: local inference inside the API container.

The upstream card reports validation metrics. These are publisher-reported and have not been reproduced by PRISM. The model card describes the release as a base model and distinguishes it from the publisher's separately verified production model. PRISM has not independently benchmarked this model for social-media screenshots, recaptured screens, heavy crops, messaging-app recompression, or unseen generators.

## B. GPTTrace AI-video detector v8 — prototype video screening

- Upstream: https://huggingface.co/nakas/gpttrace-video-v8
- Architecture: PE-Core-L/14 frame features plus temporal transformer.
- License stated by upstream: CC BY-SA 4.0.
- Deployment in the prototype: local ONNX Runtime inference with FFmpeg decoding.

The publisher documents limitations on face-swap and partial-edit detection. It must not be described as a universal deepfake detector. The publisher also documents provenance caveats for portions of the training mix; PRISM has not independently audited every source item.

## C. Optional provider integrations

The prototype documentation also describes optional external services. They require server-side configuration and are not required or called by the Android offline scan. Their availability, terms, and potential charges must be checked before any deployment.

## D. Interpretation

Provider/model scores are not calibrated probabilities of fraud. An absent provenance record, no fact-check match, or no web-search result does not prove authenticity.

See [the Android model card](MODEL_CARD_ON_DEVICE.md) for the two models actually bundled with PRISM QuickLens.
