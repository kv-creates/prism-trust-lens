# PRISM on-device vision model cards

This document records the two specialist vision models packaged in the Android app, along with their upstream task, license and preprocessing. Model-card metrics are upstream-reported and have not been independently reproduced by PRISM.

## 1. Detectra v3 — AI-generated image screening

- Upstream: https://huggingface.co/TensorFold/detectra-v1
- File: `model.onnx`
- Revision: `d8709d3`
- License: MIT
- Architecture: ViT-S/16, 384×384 input, single output logit.
- Task: classify a full image as AI-generated vs. not AI-generated.
- Source card describes training/evaluation across modern image generators and includes non-photographic real content such as artwork, anime, memes and screenshots.

### Input preparation

The shortest image edge is resized to 440 px, then a centered 384×384 crop is taken. RGB values are scaled to [0,1] and normalized with ImageNet mean/std. The output logit is passed through sigmoid to obtain the model's AI-generated signal.

The model card reports 97.0% balanced accuracy on its WildRF test and 99.4% balanced accuracy on its modern-generator evaluation at the publisher's 0.65 operating point. These are the publisher's results; PRISM has not reproduced them on an independent India-focused or device-specific dataset.

## 2. Deep-Fake Detector v2 — face-manipulation screening

- Upstream: https://huggingface.co/onnx-community/Deep-Fake-Detector-v2-Model-ONNX
- File: `onnx/model_q4f16.onnx`
- Revision: `4ea3d66dfb1bedca29727c6a0c6fa061d5f3f9c9`
- License: Apache-2.0
- Architecture: ViT-base, 224×224 RGB input, two output classes.
- Output labels: index 0 = Realism, index 1 = Deepfake.
- Task: binary face-image classification.

### Input preparation

PRISM first finds faces with bundled ML Kit face detection, then crops the detected face region with a small margin. The crop is resized to 224×224. RGB channel values are scaled to [0,1] and normalized to [-1,1]. The model's two logits are converted to a softmax score; class 1 is treated as the deepfake signal.

The upstream model card reports 92.12% accuracy on its stated evaluation set. It reports class-wise precision/recall separately; those numbers are not PRISM results and are not a guarantee for an arbitrary phone image.

## 3. Video processing

PRISM selects six evenly spaced frames from the first 90 seconds of the video. Each sampled frame is checked by Detectra v3; detected faces are separately checked by Deep-Fake Detector v2. The app aggregates the per-frame scores using a median before writing the plain-language result.

This is a multi-frame inspection flow built from image models. It is not a dedicated temporal video network and does not inspect audio tracks. The user-facing screen does not expose raw tensor values or engineering logs.

## 4. Runtime and privacy

- ONNX Runtime Android: `com.microsoft.onnxruntime:onnxruntime-android:1.32.0`.
- Face detection: bundled ML Kit `com.google.mlkit:face-detection:16.1.7`.
- OCR: bundled ML Kit `com.google.mlkit:text-recognition:16.0.1`.
- Models are downloaded during Gradle build, checked against pinned SHA-256 digests and bundled in the APK.
- At runtime, model files are copied from APK assets to app-private cache before ONNX Runtime opens them.
- The Android manifest removes Internet and network-state permissions. No media inference is sent to an API.

## 5. Responsible interpretation

The UI uses human-readable categories such as “Likely”, “Possible”, “No strong signs found” and “Couldn't get a clear result”. It does not present a screening score as proof that content is genuine, fraudulent or manipulated. A human should verify high-impact claims with a trusted original source.
