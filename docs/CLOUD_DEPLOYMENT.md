# PRISM hosted analysis service

## Local inference model

The API image bundles **Imager-1-Pro** (`Imagers/imager-1-pro`) from Hugging Face. It is an Apache-2.0 ConvNeXt-Base image classifier (89M parameters), trained on Defactify. The model card reports AI-generated image detection. PRISM runs it locally inside the API container after the media upload; it does not call Gemini or an external image-classification endpoint for this model. The Android app no longer depends on Gemini Nano.

For video, the API samples six frames from the first 30 seconds and classifies each frame as an AI-generated-image signal. This is not a dedicated face-swap, lip-sync, or voice-clone detector. Optional Sightengine credentials add its specialist video/deepfake models.

The published model metrics are from the model publisher's validation split. Treat outputs as model signals, not calibrated probabilities of truth. Screenshots, heavy edits, out-of-distribution generators, and video compression can affect results.

## Cloud Run (Mumbai)

GitHub itself is not a persistent Python inference host. This repository includes a Cloud Run container and a manual GitHub Actions deployment workflow. It deploys in `asia-south1` (Mumbai) with 4 vCPU, 8 GiB memory and one minimum instance so the service stays warm. **A minimum instance incurs cloud charges even when idle.** Cloud Run requires a Google Cloud project, billing, Artifact Registry/Cloud Build permissions, and Workload Identity Federation.

One-time setup:
1. Create/select a Google Cloud project and enable Cloud Run, Cloud Build, Artifact Registry, IAM Credentials and Service Usage APIs.
2. Configure Workload Identity Federation for GitHub Actions and grant its service account permission to build/push images and deploy Cloud Run services.
3. Add these GitHub repository secrets:
   - `GCP_PROJECT_ID`
   - `GCP_WORKLOAD_IDENTITY_PROVIDER`
   - `GCP_SERVICE_ACCOUNT`
4. Run **Actions → PRISM Cloud Run Deploy → Run workflow**. The workflow creates the Artifact Registry repository if needed, deploys `prism-api`, and prints the HTTPS service URL.
5. Set repository variable `PRISM_API_BASE_URL` to that URL (without a trailing slash). The Android CI reads this variable into the APK. Rebuild the APK after setting it.

Optional Sightengine video/face deepfake provider:
- Store API user and secret in Google Secret Manager as `PRISM_SIGHTENGINE_API_USER` and `PRISM_SIGHTENGINE_API_SECRET`.
- Grant the Cloud Run runtime service account Secret Accessor on those secrets.
- Update the deployment command to map them with `--set-secrets`. Do not store provider secrets in the APK or source code.

The no-key isGenAI endpoint is used only for private provenance/evidence checks on images, not as a deepfake classifier. GDELT DOC 2.0 provides public-news context, not exhaustive internet search. External APIs have their own rate limits and availability; failures are shown as unavailable/inconclusive.

## Data and privacy

No user submission is used for training. The local model's pre-existing training data and license are documented by its publisher. PRISM does not persist raw uploaded media. Each scan requires explicit consent because server-side inference and external evidence checks transmit selected media to providers.
