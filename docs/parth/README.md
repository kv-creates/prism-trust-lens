# Parth backend and evidence handoff

The API is launched from `services/api` with `uvicorn app.main:app --reload --host 127.0.0.1 --port 8000`. Local base URL: `http://127.0.0.1:8000`; health endpoint: `/health`.

Set `PRISM_FACTCHECK_API_KEY` in the server environment for live online checks. Without it, online lookup returns `unavailable`; offline mode returns `not_checked_offline`. No published result returns `no_match`, with an explicit statement that this does not prove the claim true.

The implementation uses the playbook's version 1.0 request/response fields because the repository currently has no frozen schema artifact. Krishna should confirm the generated OpenAPI contract before integration. No pre-cached fixture is currently returned as live data.

Evaluation instructions and currently not-measured status are in `reports/performance/README.md`. The holdout set must remain blind; provide one frozen prediction per case to the evaluator after model freeze.
