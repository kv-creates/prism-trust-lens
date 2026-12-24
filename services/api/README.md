# PRISM multimodal API

FastAPI service for automatic one-tap media scans, local model inference, public provenance evidence and optional provider integrations.

## Routes
- `GET /health` and `GET /v1/capabilities`
- `POST /v1/scan/{image|video}` — one-call scan; multipart `file`, `consent=true`, optional OCR-derived `context_text`.
- `POST /v1/visual-search/{image|video}` — optional Google Cloud Vision Web Detection matches.
- `POST /v1/analyze` — published fact-check lookup for supplied text.

## Local models
- **Image:** `Imagers/imager-1-pro`, ConvNeXt-Base, 89M parameters, Apache-2.0 weights. Upstream card describes Defactify (real photos and generated images from DALL·E 3, Midjourney v6, SDXL and SD3). It is a publisher-reported base model, not the verified production model, and PRISM has not independently reproduced its validation metrics.
- **Video:** `nakas/gpttrace-video-v8`, PE-Core-L temporal ONNX detector, CC BY-SA 4.0 weights. It samples 16 frames from the video centre and targets fully AI-generated video, not classic face swaps. CPU inference is heavy (~55 seconds per clip per upstream).

Both models are loaded locally inside the API process. The Cloud Run Dockerfile downloads and bundles their weights at build time, so per-request inference does not call Gemini or a model API.

## Optional integrations
- Sightengine `genai,deepfake` adds provider AI-generated image/video and face-manipulation signals; server-side API user and secret required.
- isGenAI supplies private provenance/known-copy evidence for supported images; no API key, but not a deepfake detector and not exhaustive internet search.
- GDELT DOC 2.0 provides monitored public-news search from OCR-derived text; no API key, not whole-web search.
- Google Cloud Vision Web Detection and Google Fact Check Tools are optional and need server-side credentials.

## Run locally
```bash
python -m pip install -r requirements.txt
python -m pip install -r requirements-inference.txt
uvicorn app.main:app --host 127.0.0.1 --port 8000
```

The first model load downloads weights unless `PRISM_LOCAL_MODEL_PATH` and `PRISM_GPTTRACE_MODEL_PATH` point to local copies. The deployment Dockerfile bundles both models.

## Configuration

Set `PRISM_SIGHTENGINE_API_USER` and `PRISM_SIGHTENGINE_API_SECRET` only on the server for optional specialist AI/deepfake checks. Sightengine video use is subject to plan limits. `PRISM_VISION_API_KEY` enables visual-web matches. `PRISM_FACTCHECK_API_KEY` enables published fact-check lookup. GDELT and isGenAI do not need these keys.

Uploads are limited to 25 MiB. Every scan requires explicit user consent. PRISM does not persist raw media or use user uploads for training. A missing model/provider result is `INCONCLUSIVE`, never `REAL`. Visual/news matches are leads, not proof.