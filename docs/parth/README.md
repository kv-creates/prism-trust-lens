# Parth backend and evidence handoff

The API is launched from `services/api` with `uvicorn app.main:app --reload --host 127.0.0.1 --port 8000`. Local base URL: `http://127.0.0.1:8000`; health endpoint: `/health`.

Set `PRISM_FACTCHECK_API_KEY` in the server environment for live online checks. Without it, or on provider timeout/error, online lookup returns `unavailable`; offline mode returns `not_checked_offline`. No published result returns `no_match`, with an explicit statement that this does not prove the claim true. Invalid requests return HTTP 422 and oversized text returns HTTP 413; successful responses always preserve the client-provided risk result.

The implementation uses the playbook's version 1.0 request/response fields because no frozen shared contract or OpenAPI artifact has been supplied in the repository. Krishna should confirm the generated OpenAPI contract before integration; any agreed field changes should be made under `services/api/**` and documented here. No pre-cached fixture is currently returned as live data.

Evaluation instructions and currently not-measured status are in `reports/performance/README.md`. The holdout set must remain blind; provide one frozen prediction per case to the evaluator after model freeze.
