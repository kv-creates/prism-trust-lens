# PRISM QuickLens API

Paarth's FastAPI service implements schema version 1.0 at \`POST /v1/analyze\`. It preserves the Android client's local risk label/signals and optionally adds published fact-check references from Google Fact Check Tools. It does not independently classify scam risk, judge factual truth or authenticate media.

## Run locally

    cd services/api
    py -m venv .venv
    .\.venv\Scripts\Activate.ps1
    pip install -r requirements.txt
    Copy-Item .env.example .env
    # Set PRISM_FACTCHECK_API_KEY in .env for live lookups.
    uvicorn app.main:app --reload --host 127.0.0.1 --port 8000

\`GET /health\` returns process health. \`POST /v1/analyze\` accepts reviewed user-selected text, language, mode, scan ID and local risk. Unknown fields, blank required strings and invalid enum values return HTTP 422; text over \`PRISM_MAX_TEXT_CHARACTERS\` (default 5000) returns HTTP 413.

- Offline mode skips provider lookup.
- A missing key, timeout, quota, malformed response or provider failure returns \`unavailable\`.
- No results return \`no_match\`, which means only that no matching published review was found.
- A publisher rating is returned verbatim and is never converted into a PRISM truth label.

The request body, raw text and API key are not logged. The service does not retain submitted text. External lookup sends at most 500 characters of redacted query text.

## Android emulator integration

Keep the API bound to \`127.0.0.1\` for emulator-only development. Check service health on the development host:

    Invoke-RestMethod http://127.0.0.1:8000/health

Build the Android debug app from \`apps/android/PRISMQuickLens\` with the emulator host alias:

    ./gradlew -PPRISM_API_BASE_URL=http://10.0.2.2:8000 assembleDebug

On Windows use \`gradlew.bat\`. The API URL is empty by default and the optional lookup toggle is disabled until the URL is compiled into the app. Debug builds allow HTTP for local development only.

A physical Android device needs the development machine's LAN IP address (and suitable firewall rules) or a deployed HTTPS endpoint. A production deployment must use HTTPS, access controls, rate limits, secret management and monitoring. Do not expose a development server by binding to \`0.0.0.0\` without understanding the network exposure.

## API semantics

- \`matched\`: published fact-check references were found; title, publisher, date, rating and URL are returned.
- \`no_match\`: no matching published review was found; this does not establish truth.
- \`unavailable\`: the provider or network lookup failed; local scam-risk assessment remains available.
- \`not_checked_offline\`: caller requested offline mode.

The API never promotes a publisher's rating into a PRISM truth label. Android renders the provider's rating as a source statement and keeps it separate from the local model score.

## Fixtures and tests

Illustrative fixtures for \`POST /v1/analyze\` are in \`examples/\`:

- \`matched.json\` — published review found; publisher rating preserved verbatim.
- \`no_match.json\` — no matching published review; not a truth verdict.
- \`unavailable.json\` — provider unavailable; local risk preserved.

These are synthetic fixtures for tests, not live provider output. They use the reserved \`example.org\` domain. Run:

    python -m pytest -q
