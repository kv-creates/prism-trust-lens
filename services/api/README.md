# PRISM API — retained research prototype

**Status:** separate backend research code. It is not bundled into, called by, or required by the current PRISM QuickLens Android application. No production deployment is claimed.

The Android implementation and its local inference path are documented in the [root README](../../README.md) and [active Android architecture](../../docs/architecture/system-overview.md). This service has a different trust boundary: it accepts text/media requests and can use configured local or external evidence providers. Do not describe its capabilities as features of the offline Android APK.

## Contents

- app/main.py — FastAPI endpoints and request orchestration.
- app/factcheck.py — published ClaimReview lookup client.
- app/forensics/ — retained image/video, provenance, news-search and provider adapters.
- examples/ — illustrative response fixtures; these are not live provider results.
- evaluation/ — research/evaluation notes.
- tests/ — API and provider tests.
- Dockerfile — container build definition; this is not evidence of a deployed service.

Provider-backed functionality depends on server-side configuration, valid credentials where required, network access, provider terms, and provider availability. No API key is included in the repository. Review .env.example, docs/MODEL_CARD_MULTIMODAL.md, and docs/THIRD_PARTY_NOTICES.md before enabling a provider.

## Local development

Requirements: Python 3.11 or a compatible supported Python version, and the packages in requirements.txt.

From this directory:

~~~bash
python -m venv .venv
~~~

Activate the environment, then install and run:

~~~bash
python -m pip install -r requirements.txt
uvicorn app.main:app --host 127.0.0.1 --port 8000
~~~

Health endpoint:

~~~text
http://127.0.0.1:8000/health
~~~

Run the API tests from this directory:

~~~bash
python -m pytest -q
~~~

The CI workflow executes this test suite independently of the Android build.

## Privacy and deployment boundary

- This API is not the runtime used by the current Android APK.
- Some API routes accept uploaded media. Routes that invoke external search or provider analysis require an explicit consent field, and selected content may be forwarded to the configured third-party provider.
- Do not expose a local development server publicly. A public deployment needs HTTPS, secret management, access controls, rate limits, retention/logging review, provider-term review, and security testing.
- Example responses are illustrative fixtures. They must not be presented as live fact-check, news-search, or forensic results.
- The API is experimental and has not been represented as a production-ready public service.

See the [Android data policy](../../docs/DATA_POLICY_AND_PRIVACY.md) only for the Android app's local scan. The API prototype has a distinct data flow and must be reviewed separately.
