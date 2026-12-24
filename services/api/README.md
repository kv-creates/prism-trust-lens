# PRISM multimodal API

FastAPI service for opt-in published fact-check references, automatic media screening using specialist provider adapters, provenance evidence, and optional public-news/web matching.

## Routes
- `GET /health` and `GET /v1/capabilities`
- `POST /v1/analyze` — optional published fact-check lookup for selected text.
- `POST /v1/forensics/{image|video|audio}` — multipart `file` plus `consent=true`; bounded artifact screening.
- `POST /v1/visual-search/{image|video}` — multipart `file` plus a separate `consent=true`; Google Cloud Vision Web Detection references. Videos are represented by four sampled keyframes from the first 30 seconds.
- `POST /v1/scan/{image|video}` — one-call automatic scan. Accepts `file`, `consent=true`, and optional OCR-derived `context_text`. Combines configured Sightengine image/video AI-generation and face-deepfake scores, private isGenAI provenance evidence for supported images, optional Google Cloud Vision matches, GDELT public-news search and optional Google Fact Check references.

## Run locally
```bash
python -m pip install -r requirements.txt
python train_forensics.py --train-per-class 300 --test-per-class 150 --seed 20261224
python -m pytest -q
uvicorn app.main:app --host 127.0.0.1 --port 8000
```
Linux CI installs eSpeak/eSpeak NG so audio generation uses machine-generated TTS where available.

Set `PRISM_SIGHTENGINE_API_USER` and `PRISM_SIGHTENGINE_API_SECRET` only in the server environment to enable specialist AI-generated/deepfake image and video models. The video models are not part of Sightengine's free plan. Optional Google Cloud Vision and Google Fact Check credentials enable additional evidence/search. isGenAI provenance and GDELT news search do not require API keys. Keep all credentials out of APKs and logs. See `.env.example`.

The Gemini route provides general multimodal reasoning, not a specialist deepfake classifier and not a validated authenticity score. Specialist forensic models require separately licensed weights, a documented training/evaluation protocol, and a deployed inference service.\n\nUploads are limited to 25 MiB and are not persisted by the API. Uploads are limited to 25 MiB. Every online scan requires explicit user consent. Provider availability, rate limits and subscription entitlements remain external dependencies. A missing provider result is shown as inconclusive, never as proof of authenticity. Web matches are candidates, not proof of origin or authenticity. Model scope and known limits are in `models/forensics_model_card.json` and `../../docs/MODEL_CARD_MULTIMODAL.md`.
