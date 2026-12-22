# PRISM QuickLens API

This service implements the playbook's initial schema version 1.0 shape. The repository does not yet contain a frozen shared schema; confirm these fields with Krishna before Android integration. The API forwards the client risk label/signals and adds optional published fact-check evidence. It does not independently classify text or make truth judgments.

## Run

```powershell
cd services/api
py -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
Copy-Item .env.example .env
# Set PRISM_FACTCHECK_API_KEY in .env for live lookups.
uvicorn app.main:app --reload --host 127.0.0.1 --port 8000
```

`GET /health` returns service status. `POST /v1/analyze` accepts extracted user-selected text, language, mode, scan ID, and local risk. Offline mode skips lookup. Missing key, timeout, quota or provider errors produce `unavailable`; no results produce `no_match`, which means only that no matching published review was found. A publisher rating is returned verbatim and is never converted to a PRISM truth label.

The request body, raw text, and API key are not logged. The service does not retain submitted text. Use HTTPS for remote deployments; localhost is intended for local integration only.
