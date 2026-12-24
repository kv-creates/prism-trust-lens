# PRISM multimodal API

FastAPI service for automatic image/video scans, local model inference and public-evidence adapters.

## Routes
- `GET /health` and `GET /v1/capabilities`
- `POST /v1/scan/{image|video}` — multipart `file`, `consent=true`, optional OCR-derived `context_text`.
- `POST /v1/visual-search/{image|video}` — optional Google Cloud Vision Web Detection (credential required).
- `POST /v1/analyze` — published fact-check lookup for supplied text.

## Local models
- **Image:** `Imagers/imager-1-pro`, ConvNeXt-Base, Apache-2.0 weights. The upstream card describes the Defactify dataset and publisher-reported validation. PRISM has not independently reproduced those metrics.
- **Video:** `nakas/gpttrace-video-v8`, PE-Core-L temporal ONNX detector, CC BY-SA 4.0 weights. It samples 16 frames and targets fully AI-generated video, not classic face swaps. CPU inference is heavy.

Both models execute inside this API process on your own machine. They are downloaded from public model repositories when needed; no Gemini or hosted inference API is called for default model inference.

## Free local setup

From the repository root:

- Windows: `powershell -ExecutionPolicy Bypass -File .\deploy\local\start-prism.ps1`
- macOS/Linux: `bash deploy/local/start-prism.sh`

The launcher creates `services/api/.venv`, installs CPU PyTorch and API/inference requirements, then starts Uvicorn on port 8000. First model use downloads the weights and may take time and several GB of disk space. The computer must stay running and share a trusted Wi-Fi network with the Android phone.

See [deploy/local/README.md](../../deploy/local/README.md) for setup and security details.

## Optional external evidence adapters

- isGenAI provides provenance/known-copy clues for supported images; it is not a deepfake detector.
- GDELT DOC 2.0 searches monitored public-news sources using OCR-derived text; no API key, not the whole web.
- Sightengine, Google Cloud Vision and Google Fact Check Tools require credentials and are not needed for the default local model pipeline. Do not put provider secrets in the Android APK.

Uploads are capped at 25 MiB. Scans require explicit user consent. PRISM does not retain raw media or train on user uploads. A missing model/provider result is `INCONCLUSIVE`, never `REAL`.
