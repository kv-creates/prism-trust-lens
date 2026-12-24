# PRISM active media model cards

## A. Imager-1-Pro — image AI-generation screening

- Upstream: https://huggingface.co/Imagers/imager-1-pro
- Architecture: ConvNeXt-Base image classifier, 89M parameters; 224×224 RGB input.
- Weight license stated by upstream: Apache-2.0.
- Task labels: `0 = Real`, `1 = AI-generated`.
- Training described upstream: Defactify, including real photographs and AI images from DALL·E 3, Midjourney v6, SDXL and Stable Diffusion 3.
- Deployment: local inference inside the PRISM API container; image weights are bundled into the Docker image.

### Evidence and limitations

The upstream card reports 99.33% validation accuracy, 99.60% F1 for the AI class, 99.78% AUC and 99.00% TPR at 1% FPR. These are publisher-reported validation metrics, not measurements performed by PRISM. The same upstream card describes the release as a **base model** and distinguishes it from the publisher's separately verified production-ready model. PRISM has not run an independent out-of-distribution benchmark on real social-media screenshots, recaptured screens, heavy crops, recompressed WhatsApp media or new image generators.

The model card does not provide a complete per-image rights audit for Defactify. PRISM has not independently verified every underlying training sample licence. Apache-2.0 on the model weights should not be presented as proof that every upstream training image is openly licensed.

Intended use: one AI-generation signal for an image. Not proof of fraud, truth, provenance, identity, or authenticity. Scores are model outputs and are not calibrated probabilities that the image is fake.

## B. GPTTrace AI-video detector v8 — fully generated video

- Upstream: https://huggingface.co/nakas/gpttrace-video-v8
- Architecture: PE-Core-L/14 frame features plus temporal transformer; 16 frames at 448×448.
- Weight license stated by upstream: CC BY-SA 4.0. Attribution file is downloaded into the deployed container at `/opt/models/gpttrace-video/ATTRIBUTION.md`.
- Deployment: local ONNX Runtime inference with FFmpeg decoding. No per-request Gemini call or external inference API is used for this detector.
- Output: clip logit and 16 frame logits. PRISM displays the primary median frame logit and upstream `served` / `balanced` operating points. **Logits are not probabilities.**
- Sampling: 8 native-fps frames plus 8 frames sampled at 4 fps, centred in the analyzed window (up to PRISM's 30-second scan window).

### Intended task and limitations

GPTTrace targets fully AI-generated video, including text-to-video and image-to-video. The publisher reports ~2 seconds per clip on GPU and ~55 seconds per clip on CPU for its full 1.3 GB graph. The included local launcher installs CPU PyTorch by default, so video scans may take tens of seconds on a CPU.

The publisher explicitly reports near-chance FaceForensics++ face-swap results, weak performance on partial edits, and false alarms on some polished stock footage. It must **not** be described as a universal deepfake or face-swap detector. The current model does not inspect audio, voice cloning or lip-sync.

The publisher states that its training mix includes real and generated videos from sources whose licences it considers commercially permissive. It also discloses that three groups (752 clips) were withdrawn after training when a later review found children and public figures in source footage; the released weights were not retrained. PRISM has not independently audited each source item. Use the weight license and attribution file, and disclose this provenance caveat in the hackathon submission.

## C. Optional Sightengine specialist models

- Upstream: https://sightengine.com/docs/deepfake-detection and https://sightengine.com/docs/ai-generated-video-detection
- `genai`: AI-generated image/video signals.
- `deepfake`: face-swap / AI-manipulated face signals on images and video frames.
- API credentials required; server-side only. The video analysis is a provider service and may be subject to plan limits/charges.
- These are separate signals: `genai` means entire media is AI-generated; `deepfake` means a face has been swapped or modified in otherwise real media.

PRISM does not claim independent benchmark performance for Sightengine. Provider scores are returned as reported and are not calibrated probabilities of fraud.

## D. Public evidence adapters

- isGenAI private check: C2PA/metadata/provenance and known-copy evidence for supported images. It is not a deepfake classifier and its copy corpus is not the entire internet.
- GDELT DOC 2.0: monitored public-news context search using OCR text. It is not exhaustive web search or a truth classifier.
- Google Fact Check Tools: optional published fact-check references when configured.
- Google Cloud Vision Web Detection: optional reverse-image/public-page matches when configured; requires a server-side API key.

## E. PRISM output policy

PRISM returns `HIGH`, `ELEVATED`, `NO_STRONG_INDICATORS` or `INCONCLUSIVE` from available model signals. The UI must keep model type, score semantics and limitations visible. If no model returns a result, the API returns `INCONCLUSIVE`, never `REAL`. A missing provenance record, fact-check match or web-search result does not prove authenticity.

## References

- Imager-1-Pro model card: https://huggingface.co/Imagers/imager-1-pro
- GPTTrace v8 model card, benchmarks, weak spots and attribution: https://huggingface.co/nakas/gpttrace-video-v8
- Sightengine deepfake documentation: https://sightengine.com/docs/deepfake-detection
- Sightengine AI-video documentation: https://sightengine.com/docs/ai-generated-video-detection