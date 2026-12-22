# Parth backend and evidence handoff

The API is launched from `services/api` with `uvicorn app.main:app --reload --host 127.0.0.1 --port 8000`. Local base URL: `http://127.0.0.1:8000`; health endpoint: `/health`.

Set `PRISM_FACTCHECK_API_KEY` in the server environment for live online checks. Without it, or on provider timeout/error, online lookup returns `unavailable`; offline mode returns `not_checked_offline`. No published result returns `no_match`, with an explicit statement that this does not prove the claim true. Invalid requests return HTTP 422 and oversized text returns HTTP 413; successful responses always preserve the client-provided risk result.

The implementation uses the playbook's version 1.0 request/response fields because no frozen shared contract or OpenAPI artifact has been supplied in the repository. Per the playbook, Krishna drafts `contracts/analysis-response.schema.json` and the example response, and both owners must freeze it together before Android integration; Parth must not change field names unilaterally. No pre-cached fixture is currently returned as live data.

Evaluation instructions and currently not-measured status are in `reports/performance/README.md` and `reports/fairness/README.md`. The 24-case synthetic holdout must remain blind; provide one frozen prediction per case after model freeze. For paired v1/v2 evaluation on the same holdout, run `python tests/parth/evaluate_model.py --baseline v1_predictions.csv --mitigated v2_predictions.csv`; deltas are `mitigated - baseline`, small synthetic language slices are exploratory (not a fairness pass), and all metrics remain not measured until real frozen predictions are supplied.
