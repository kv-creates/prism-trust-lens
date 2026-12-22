# PRISM QuickLens API

This service implements the playbook's initial schema version 1.0 shape. The repository does not yet contain a frozen shared schema (`contracts/analysis-response.schema.json`); Krishna must confirm the shared API contract with Parth before Android integration, and Parth must not change field names unilaterally. The API forwards the client risk label/signals and adds optional published fact-check evidence. It does not independently classify text or make truth judgments.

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

`GET /health` returns service status. `POST /v1/analyze` accepts extracted user-selected text, language, mode, scan ID, and local risk. Unknown fields, blank required strings, and invalid enum values return HTTP 422; text over `PRISM_MAX_TEXT_CHARACTERS` (default 5000) returns HTTP 413. Offline mode skips lookup. Missing key, timeout, quota, malformed response, or provider errors produce `unavailable`; no results produce `no_match`, which means only that no matching published review was found. Either way the client-provided risk result is preserved. A publisher rating is returned verbatim and is never converted to a PRISM truth label.

The request body, raw text, and API key are not logged. The service does not retain submitted text. External lookup sends at most 500 characters of redacted query text. Use HTTPS for remote deployments; localhost is intended for local integration only.

## Illustrative examples

Handoff-ready request/response fixtures for `POST /v1/analyze` are in [`examples/`](examples/README.md):

- [`examples/matched.json`](examples/matched.json) — published review found, publisher rating preserved verbatim.
- [`examples/no_match.json`](examples/no_match.json) — no matching published review; explicitly not a truth verdict.
- [`examples/unavailable.json`](examples/unavailable.json) — provider unavailable, local risk result preserved.

These are synthetic illustrative fixtures for mocking only, not live Google Fact Check Tools results and not a frozen shared contract. They use the reserved `example.org` domain and are validated by `tests/test_examples.py` against the current Pydantic models and mocked endpoint behavior.
