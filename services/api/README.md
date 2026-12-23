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

The request body, raw text, and API key are not logged. The service does not retain submitted text. External lookup sends at most 500 characters of redacted query text.

## Local development and Android emulator integration

The API binds to `127.0.0.1` by default when run with `uvicorn app.main:app --host 127.0.0.1 --port 8000`. That local loopback address is reachable from the development host machine only.

From the development host, check health:

```powershell
Invoke-RestMethod http://127.0.0.1:8000/health
```

An Android emulator treats `10.0.2.2` as an alias to the development host's loopback interface (`127.0.0.1`), so the emulator can reach the loopback-only server at:

```text
http://10.0.2.2:8000/health
```

No server bind change is required for emulator access; do not bind to `0.0.0.0` merely to reach an emulator.

A physical Android device needs the development machine's LAN IP address (for example `http://<dev-machine-lan-ip>:8000/health`) and suitable local network/firewall setup. If a broader bind is used for physical-device testing, bind only as broadly as needed (for example `--host 0.0.0.0`), label it development-only, and understand that it exposes the local API on every network interface of the development machine. Do not use a `0.0.0.0` bind as a public deployment configuration.

Android integration has not been tested against a physical device. For remote deployment, use HTTPS, restrict bind addresses, and add operational access controls.

No CORS configuration or other server code changes are added here unless a concrete integration need is demonstrated.

## Illustrative examples

Handoff-ready request/response fixtures for `POST /v1/analyze` are in [`examples/`](examples/README.md):

- [`examples/matched.json`](examples/matched.json) — published review found, publisher rating preserved verbatim.
- [`examples/no_match.json`](examples/no_match.json) — no matching published review; explicitly not a truth verdict.
- [`examples/unavailable.json`](examples/unavailable.json) — provider unavailable, local risk result preserved.

These are synthetic illustrative fixtures for mocking only, not live Google Fact Check Tools results and not a frozen shared contract. They use the reserved `example.org` domain and are validated by `tests/test_examples.py` against the current Pydantic models and mocked endpoint behavior.
