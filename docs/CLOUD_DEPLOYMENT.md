# PRISM hosted analysis service

## What runs in the container

The API Docker image bundles two open-weight models and local dependencies:

- **Imager-1-Pro** (`Imagers/imager-1-pro`): Apache-2.0 ConvNeXt-Base, 89M parameters, for AI-generated image screening. Its published card describes a Defactify training set containing real photographs and AI images. Its headline validation scores are publisher-reported, for a base model, and have not been independently reproduced by PRISM.
- **GPTTrace v8** (`nakas/gpttrace-video-v8`): CC BY-SA 4.0 temporal model with 1.3 GB FP32 ONNX weights for fully AI-generated video screening. It uses 16 frames and returns logits, not probabilities. It is not a classic face-swap detector, and its model card lists false positives and data-provenance caveats. The image bundles the upstream `ATTRIBUTION.md` file.

Both weights are downloaded into the immutable Docker image at build time. Inference happens locally inside the PRISM API container; requests do not call Gemini. User media is processed for the scan and is not saved by PRISM or used for training.

## Google Cloud Run (Mumbai)

GitHub stores the code and builds the Android package; it is not the always-running model server. The prepared GitHub Actions workflow builds `services/api/Dockerfile`, pushes the image to Artifact Registry and deploys `prism-api` to Cloud Run in `asia-south1` (Mumbai). It then health-checks the API and builds an APK with the live HTTPS URL embedded.

### One-time Google Cloud setup

1. Create/select a Google Cloud project and attach a billing account.
2. Enable Cloud Run, Artifact Registry and IAM Credentials APIs.
3. Create a Workload Identity Pool/provider for GitHub Actions. Restrict its principal mapping to this GitHub repository and branch.
4. Create a deployment service account and grant the minimum required roles for pushing Artifact Registry images and deploying Cloud Run (`roles/artifactregistry.writer`, `roles/run.developer`, and `roles/iam.serviceAccountUser` on the runtime service account). Because the workflow creates the Artifact Registry repository when missing, grant `roles/artifactregistry.admin` for initial setup or create the `prism` Docker repository in `asia-south1` first, then downgrade the deploy account to writer. Follow the official Google Workload Identity Federation deployment guide.
5. In GitHub **Settings → Secrets and variables → Actions**, add repository secrets:
   - `GCP_PROJECT_ID` — Google Cloud project ID
   - `GCP_WORKLOAD_IDENTITY_PROVIDER` — full Workload Identity Provider resource name
   - `GCP_SERVICE_ACCOUNT` — deployment service-account email
6. Merge the code to `main`, then open **Actions → PRISM Cloud Run Deploy → Run workflow**.
7. Keep the default `min_instances=1` for a warm endpoint, or choose `0` to scale to zero. A warm minimum instance incurs ongoing charges; Cloud Run minimums are best-effort and do not guarantee zero cold starts.
8. The workflow outputs the deployed endpoint and publishes a `PRISM-QuickLens-cloud-configured` APK artifact. Download that artifact from the workflow run and install it.

### Runtime settings

- 4 vCPU, 8 GiB memory, concurrency 1, 300-second request timeout, max 3 instances.
- Maximum upload size: 25 MiB. Video model analyzes a centred 16-frame sample from a maximum 30-second scan window.
- The public API has a best-effort in-memory per-IP rate limit (8 scans/minute/instance). It is a demo safeguard, not authentication or a globally coordinated quota.
- First model load initializes weights from the container filesystem. Large video-model startup/inference takes longer than the image model.

### Optional provider credentials

Default model inference requires no Gemini key, no external model provider key and no user media dataset. Optional extras:

- `PRISM_SIGHTENGINE_API_USER` and `PRISM_SIGHTENGINE_API_SECRET`: add AI-generated and face-deepfake specialist scores; keep these in Google Secret Manager and map them as Cloud Run secrets. Video usage may be paid.
- `PRISM_VISION_API_KEY`: Google Cloud Vision Web Detection reverse-image/public-page matches.
- `PRISM_FACTCHECK_API_KEY`: Google Fact Check Tools lookup. GDELT DOC 2.0 and isGenAI provenance adapter do not require these keys, but can rate-limit or be unavailable.

Never commit provider keys or package them into the APK.

## Other hosting options

Hugging Face Spaces is another place to host a demo, but free CPU/Docker and ZeroGPU access have different account, queue, quota and sleeping rules; it is not a guaranteed always-on inference endpoint. This repository does not silently point the Android APK at a third-party public demo. The current repeatable deployment path is Cloud Run and requires the Google Cloud setup above.

## Privacy and result semantics

Every online scan requires explicit approval. PRISM does not persist raw media or train on user submissions. The enabled provider list is returned with the scan result. Providers have their own processing and retention policies. Visual/news matches are leads, not proof. Missing detector results return `INCONCLUSIVE`, never `REAL`.