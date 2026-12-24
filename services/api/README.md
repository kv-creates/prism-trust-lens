# PRISM multimodal API

FastAPI service for the one-tap PRISM scan. The primary AI-generation signal comes from the locally hosted Imager-1-Pro open-weight classifier. Optional external adapters add face-deepfake/video detection, image provenance, public-web visual matches and public-news/fact-check context.

## Routes
- `GET /health` and `GET /v1/capabilities`
- `POST /v1/scan/{image|video}` — one-call media scan; multipart `file`, `consent=true`, optional OCR-derived `context_text`.
- `POST /v1/visual-search/{image|video}` — optional Google Cloud Vision Web Detection references.
- `POST /v1/analyze` — published fact-check lookup for supplied text.

## Local model
`Imagers/imager-1-pro` (Apache-2.0, 89M ConvNeXt-Base) is loaded locally by the API process. It was trained by its publisher on Defactify, which includes authentic and AI-generated examples. Its weights are downloaded into the Cloud Run container image at build time. Video scans sample six frames from the first 30 seconds and run the image model on those frames.

This is an AI-generated-image detector, not a universal deepfake detector. It does not independently identify face swaps, lip-sync changes, voice clones, or audio synthesis. An optional Sightengine adapter can add dedicated AI-generated-video and face-deepfake scores when paid provider credentials are configured. The adapter is not required for the local image model.

## Run locally
```bash
python -m pip install -r requirements.txt
python -m pip install -r requirements-inference.txt
uvicorn app.main:app --host 127.0.0.1 --port 8000
```

The first local-model request downloads the public model from Hugging Face unless `PRISM_LOCAL_MODEL_PATH` points to a local copy. The Cloud Run Dockerfile bundles it into the image.

## Optional providers
Set `PRISM_SIGHTENGINE_API_USER` and `PRISM_SIGHTENGINE_API_SECRET` only in the server environment to enable the specialist AI-generated media / face-deepfake models. Sightengine video detection is not part of its free plan. Optional Google Cloud Vision and Google Fact Check credentials enable additional evidence/search. isGenAI provenance and GDELT news search do not require API keys. See `.env.example` and `../../docs/CLOUD_DEPLOYMENT.md`.

Uploads are limited to 25 MiB. Every online scan requires explicit user consent. PRISM does not persist raw uploaded media or use user submissions for training. A missing model result is `INCONCLUSIVE`, never `REAL`. Visual/news matches are evidence leads, not proof of authenticity.
