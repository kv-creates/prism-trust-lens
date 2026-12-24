# PRISM multimodal API

FastAPI service for opt-in published fact-check references, synthetic-media forensic screening and optional public-web visual matching.

## Routes
- `GET /health` and `GET /v1/capabilities`
- `POST /v1/analyze` — optional published fact-check lookup for selected text.
- `POST /v1/forensics/{image|video|audio}` — multipart `file` plus `consent=true`; bounded artifact screening.
- `POST /v1/visual-search/{image|video}` — multipart `file` plus a separate `consent=true`; Google Cloud Vision Web Detection references. Videos are represented by four sampled keyframes from the first 30 seconds.

## Run locally
```bash
python -m pip install -r requirements.txt
python train_forensics.py --train-per-class 300 --test-per-class 150 --seed 20261224
python -m pytest -q
uvicorn app.main:app --host 127.0.0.1 --port 8000
```
Linux CI installs eSpeak/eSpeak NG so audio generation uses machine-generated TTS where available.

Set `PRISM_FACTCHECK_API_KEY` and `PRISM_VISION_API_KEY` only in the server environment. Keep keys out of APKs and logs. See `.env.example`.

Uploads are limited to 25 MiB and are not persisted by the API. Provider visual search requires separate consent. Web matches are candidates, not proof of origin or authenticity. Model scope and known limits are in `models/forensics_model_card.json` and `../../docs/MODEL_CARD_MULTIMODAL.md`.
