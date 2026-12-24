# PRISM QuickLens — on-device model cards

**Model-card scope:** Android 2.0.0 offline media path.  
**Evaluation note:** the metrics below are publisher-reported upstream results. PRISM has not independently reproduced them or measured device-specific precision/recall.

PRISM uses two specialist vision models. They answer different questions and must not be collapsed into one generic "fake probability."

## 1. Detectra v3 — AI-generated image screening

- **Upstream model:** [TensorFold/detectra-v1](https://huggingface.co/TensorFold/detectra-v1)
- **Pinned revision:** d8709d3
- **File:** model.onnx
- **License declared by upstream:** MIT
- **Architecture:** ViT-S/16, 384 × 384 input, single output logit.
- **Task:** image-level classification for AI-generated imagery.
- **Base model lineage:** upstream card describes fine-tuning from Community Forensics ViT-S.

### Input preparation

1. Resize the shortest image edge to 440 px using bilinear interpolation.
2. Take a centered 384 × 384 crop.
3. Convert RGB values to [0, 1].
4. Normalize channels with ImageNet mean and standard deviation.
5. Apply sigmoid to the output logit to obtain the model's AI-generated signal.

### Upstream evaluation

The publisher reports 97.0% balanced accuracy on its WildRF test and 99.4% balanced accuracy on its modern-generator evaluation at the publisher's 0.65 operating point. The publisher describes held-out generator categories and non-photographic real examples in its card.

These are **not PRISM benchmark results**. PRISM has not reproduced the results on an independent India-focused or device-specific dataset, and has not published a calibrated threshold study for phone screenshots, recompressed messaging-app media, crops, filters, or current unseen generators.

### Integrity

Expected SHA-256:

~~~text
1414b9aafaa01a644ed706224973f09b53a1388282104409862df9893b1b962b
~~~

## 2. Deep-Fake Detector v2 — face-manipulation screening

- **Upstream model:** [onnx-community/Deep-Fake-Detector-v2-Model-ONNX](https://huggingface.co/onnx-community/Deep-Fake-Detector-v2-Model-ONNX)
- **Pinned revision:** 4ea3d66dfb1bedca29727c6a0c6fa061d5f3f9c9
- **File:** onnx/model_q4f16.onnx
- **License declared by upstream:** Apache-2.0
- **Architecture:** ViT-Base, 224 × 224 RGB input, two output classes.
- **Output labels:** index 0 = Realism; index 1 = Deepfake.
- **Task:** face-image classification.

### Input preparation

1. Bundled ML Kit face detection identifies candidate face boxes locally.
2. PRISM crops the detected face region with a small margin.
3. The crop is resized to 224 × 224.
4. RGB channel values are scaled to [0, 1] and normalized to [-1, 1].
5. The two logits are converted to a softmax score; class 1 is treated as the deepfake signal.

The app limits processing to the two largest detected faces per frame.

### Upstream evaluation

The upstream card reports 92.12% accuracy on its stated evaluation set and provides class-wise metrics. These values have not been independently reproduced by PRISM and do not guarantee performance on arbitrary identities, compression levels, camera captures, demographic groups, or manipulation methods.

### Integrity

Expected SHA-256:

~~~text
d3ac808c1e632abe7d62160e67db63d10f6a952ebc0507cf3b6d5cd0de4a2594
~~~

## 3. Video processing

PRISM samples up to six evenly spaced frames from the first 90 seconds of a selected video. Detectra v3 screens each sampled frame; detected faces are passed to Deep-Fake Detector v2.

This is an image-model sampling strategy, not a temporal video network. It does not inspect every frame, audio tracks, voice cloning, lip-sync, or temporal consistency. A video may contain manipulations between sampled frames that PRISM does not observe.

## 4. Text extraction and scam wording

- **OCR:** bundled ML Kit Latin text recognition.
- **Text signal:** local scam_model.json evaluated by the Kotlin implementation.
- **Language:** English-oriented. Hindi, Marathi, and code-switched language performance is not validated.
- **Meaning:** a wording-risk signal only. It is not fact-checking, sender identification, or a determination of malicious intent.

The text model card and its synthetic-only evaluation caveats are in [reports/model-card.md](../reports/model-card.md).

## 5. Runtime and privacy

- ONNX Runtime Android: com.microsoft.onnxruntime:onnxruntime-android:1.32.0.
- Face detection: bundled ML Kit com.google.mlkit:face-detection:16.1.7.
- OCR: bundled ML Kit com.google.mlkit:text-recognition:16.0.1.
- Gradle retrieves model files from the pinned revisions only when a valid local file is unavailable.
- Downloaded files are checked against the SHA-256 values above before packaging.
- At runtime, model files are copied from APK assets into app-private cache before ONNX Runtime opens them.
- The Android manifest includes removal directives for Internet and network-state permissions. The Android media scan does not call a cloud inference API.

## 6. Responsible interpretation

The UI uses cautious categories such as likely, possible/mixed, no strong signs found, or unable to get a clear result. These are screening explanations, not calibrated probabilities.

- A strong model signal is not proof of fraud or manipulation.
- A low signal is not proof that content is genuine.
- A model that cannot analyze a file must not be represented as having verified it.
- The result should prompt source checking for high-impact claims, not replace it.

## 7. Model provenance references

- Detectra v3 model card: https://huggingface.co/TensorFold/detectra-v1
- Deep-Fake Detector v2 model card: https://huggingface.co/onnx-community/Deep-Fake-Detector-v2-Model-ONNX
- Community Forensics paper: https://openaccess.thecvf.com/content/CVPR2025/html/Park_Community_Forensics_Using_Thousands_of_Generators_to_Train_Fake_Image_Detectors_CVPR_2025_paper.html
- FaceForensics++ paper: https://arxiv.org/abs/1901.08971
- DeepfakeBench paper: https://arxiv.org/abs/2307.01426
