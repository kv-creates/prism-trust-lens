# PRISM API scaffold

FastAPI boundary for optional online evidence verification.

## Status

This is a contract-ready scaffold, not a live fact-checking engine. It returns
UNVERIFIED and empty evidence until a trusted-source provider is integrated,
reviewed and evaluated. It does not scrape arbitrary URLs or claim to validate facts.

## Run

    python -m venv .venv
    pip install -r requirements.txt
    uvicorn app.main:app --reload --port 8000

Routes:
- GET /health
- POST /api/v1/verify
- GET /docs

Run tests with pytest -q.
