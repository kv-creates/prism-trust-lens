# PRISM QuickLens — automatic media trust checker

**HackNova'27 2.0 · TrustAI · Problem Statement 4.3**

PRISM is an Android media-checking assistant with one action: select or share an image/video, approve its one-time scan, and receive an evidence report. The report combines model-specific AI-generation signals, provenance clues, public-source matches, OCR-extracted claim context and published fact-check references where configured.

## What the current implementation does

- **Image AI-generation screening:** locally hosted Imager-1-Pro (ConvNeXt-Base, 89M parameters) in the PRISM API container. The model is open-weight under Apache-2.0; the upstream card describes a Defactify training set with real photos and AI images generated using DALL·E 3, Midjourney v6, SDXL and SD3. The card's metrics are publisher-reported validation results for a base model, not independent PRISM results or a guarantee on current social-media generators.
- **Video AI-generation screening:** locally hosted GPTTrace v8, a 16-frame temporal ONNX model. It targets fully AI-generated video—not classic face swaps. Outputs are logits with the publisher's conservative and balanced thresholds, not probabilities.
- **Face-swap/deepfake specialist:** optional Sightengine `deepfake` model for image/video face manipulation; it requires server-side API credentials. Sightengine's `genai` model can also provide an additional image/video AI-generation signal. These are optional; the default local models do not require Gemini or a Gemini key.
- **Provenance and source clues:** isGenAI private evidence check for supported images; it is not an AI detector and its known-copy corpus is not the whole internet.
- **Public claim context:** GDELT DOC 2.0 news search, using OCR text from selected content; optional Google Fact Check Tools matches when an API key is configured.
- **Reverse-image matching:** optional Google Cloud Vision Web Detection. Without its server-side credential this panel says not configured; no fake matching results are shown.
- **Privacy:** one-time explicit approval before upload, 25 MiB file limit, short-lived decoder temp files, no raw upload retention by PRISM and no use of user uploads for training.

## One-tap Android flow

1. Choose/share an image or video, or send one user-approved screen capture to PRISM.
2. PRISM extracts visible text automatically with on-device OCR.
3. Approve the one-time online scan and tap **Analyze media**.
4. PRISM returns risk status, detector-specific scores/logits, provenance evidence, public links and limitations.

No manual question prompt is required. A missing model/provider result is `INCONCLUSIVE`; absence of a detection signal is never labelled as proof of real media.

## Local models and scope

| Task | Model/service | What it does not claim |
|---|---|---|
| AI-generated images | Imager-1-Pro | Not a universal detector; publisher card says this is a base model and only reports its own validation split. |
| Fully generated videos | GPTTrace v8 | Not a classic face-swap detector; published FaceForensics++ performance is near chance. |
| Face swaps / manipulated faces | Optional Sightengine `deepfake` | Requires paid/provider credentials; not enabled until configured. |
| Provenance / known copies | isGenAI | Not a deepfake classifier and not exhaustive web search. |
| Claim context | GDELT + optional Fact Check Tools | GDELT covers monitored news sources, not the whole web; no match is not proof of truth. |

### Data policy

PRISM does not fine-tune on user uploads or private social-media content. The active models are public pretrained weights; their upstream training sets include both real examples and synthetic/AI-generated examples because a real-vs-generated classifier needs examples of both classes. The model cards and attribution/licence details are documented in `docs/MODEL_CARD_MULTIMODAL.md`. PRISM has not independently audited every upstream training item, and the Imager model card does not provide a full dataset-level rights audit; do not claim that audit is complete.

### Deployment

`services/api/Dockerfile` bundles both model weights, ONNX Runtime, PyTorch CPU and FFmpeg in the server image. GitHub is the source/build system, not the long-running inference server. The prepared GitHub Actions workflow deploys to Google Cloud Run in Mumbai (`asia-south1`) and builds a new Android APK containing the deployed HTTPS API URL.

Required GitHub repository secrets:
- `GCP_PROJECT_ID`
- `GCP_WORKLOAD_IDENTITY_PROVIDER`
- `GCP_SERVICE_ACCOUNT`

Open **Actions → PRISM Cloud Run Deploy → Run workflow** after configuring Google Cloud Workload Identity Federation, APIs and IAM roles. The `min_instances=1` default keeps one warm instance on a best-effort basis and incurs ongoing charges; set 0 to scale to zero and accept cold starts. Follow `docs/CLOUD_DEPLOYMENT.md` for complete setup and limitations.

## Build and test

Android (from `apps/android/PRISMQuickLens`):
```bash
gradle --no-daemon clean testDebugUnitTest lintDebug assembleDebug
```

Backend:
```bash
python -m pip install -r services/api/requirements.txt
python -m pip install -r services/api/requirements-inference.txt
cd services/api && python -m pytest -q
```

See `docs/MODEL_CARD_MULTIMODAL.md`, `docs/DATA_POLICY_AND_PRIVACY.md` and `docs/CLOUD_DEPLOYMENT.md`.

## Remaining limits

Audio/voice-clone detection is not enabled in the current media scan. The GPTTrace model is slow on CPU (~55 seconds per clip per its publisher), has documented false alarms on some polished stock footage, and is weak on face swaps and partial edits. Imager-1-Pro's reported metrics are not independent PRISM results. Sightengine face/video coverage requires a separate provider account/key. GDELT/isGenAI can rate-limit or become unavailable. No provider searches the entire internet.