# Backend and ML delivery roadmap

## Scope and working assumptions

This plan is an initial engineering roadmap for PRISM, whose repository describes it as an offline-first trust lens for AI fraud and misinformation protection. The hackathon playbook was not readable from the provided local path in this environment, so the detailed feature list, judging criteria, supported input types, privacy promises, and deployment constraints still need to be checked against that document before implementation starts.

The plan assumes the product accepts user-submitted content, analyzes risk, returns an explainable assessment, and can run useful checks without network access. Treat all model output as decision support, not proof that content is true or false.

## Recommended MVP boundary

Build one end-to-end path before adding model complexity:

1. Accept text plus optional source/context metadata through a versioned API.
2. Normalize input and run deterministic, explainable checks in a trust engine.
3. Run one compact text classifier only if representative, labeled data and a measurable baseline are available.
4. Combine signals into a calibrated risk level with evidence, uncertainty, and safe next steps.
5. Persist only what the user explicitly expects; keep local/offline inference possible.
6. Return the same response shape to Android and iOS clients.

Do not train a foundation model from scratch for a hackathon. Establish a transparent baseline with rules and a small pretrained model; fine-tune only if data volume, licensing, and validation justify it.

## Phased plan

### Phase 0 — Confirm requirements and define contracts
- Extract the playbook’s target scenarios, supported modalities, demo flow, privacy requirements, and success criteria.
- Define what “fraud” and “misinformation” mean for the MVP, including label taxonomy and abstention/unknown behavior.
- Agree API request/response examples, offline behavior, latency budget, and model artifact delivery approach with the app team.
- Create a threat model: prompt injection in submitted content, malicious URLs, oversized inputs, sensitive data, and model misuse.
- Deliverables: `docs/requirements.md`, `docs/architecture/system-overview.md`, `docs/api/openapi.yaml`, and a short decision log.

### Phase 1 — Data and baseline
- Choose public/licensed datasets that match the defined task; record source, license, collection date, label meaning, and limitations.
- Keep raw data immutable and access-controlled; never commit private or restricted data. Add synthetic fixtures for tests.
- Normalize, deduplicate, inspect class balance, and split by source/time where possible to reduce leakage.
- Build a simple rule/keyword baseline and a standard ML baseline; record precision, recall, F1, PR-AUC, calibration, and subgroup results.
- Deliverables: dataset cards, reproducible preprocessing, baseline report, and documented split IDs.

### Phase 2 — Backend vertical slice
- Implement API validation, versioning, request limits, health/readiness endpoints, and structured errors.
- Implement trust-engine interfaces for deterministic rules, model inference, score calibration, and explanation assembly.
- Return per-signal findings, overall risk band, confidence/uncertainty, model/rules version, and user-facing caveats.
- Add timeouts and graceful degradation: if a model is absent or fails, return available rule results and identify unavailable checks.
- Deliverables: runnable local service, OpenAPI contract, and example requests/responses for the app team.

### Phase 3 — Train and package a task model
- Start with a pretrained compact encoder/classifier suited to the final input and language scope; keep a deterministic baseline for comparison.
- Train with fixed seeds and versioned config; save tokenizer/model metadata and dataset/split references.
- Evaluate held-out and out-of-domain cases, false-positive/false-negative costs, calibration, and subgroup performance.
- Add a threshold policy and an abstain/low-confidence state instead of forcing a verdict.
- Package an export suited to target hardware (for example ONNX or platform-native runtime) only after measuring quality and latency.
- Deliverables: versioned artifact, model card, evaluation report, and reproducible training command.

### Phase 4 — Privacy, safety, and reliability
- Minimize collected fields; define retention/deletion behavior and redact secrets/PII from logs.
- Enforce request size, content type, URL scheme/host safeguards, and safe parsing; do not fetch arbitrary URLs in the initial MVP.
- Test malformed inputs, adversarial text, prompt-injection-like content, unavailable model, and network-offline operation.
- Review subgroup errors and document known blind spots; provide neutral language and evidence links where available.
- Deliverables: privacy report, threat checklist, failure-mode notes, and release checklist.

### Phase 5 — App integration and demo hardening
- Integrate API contract into Android/iOS; verify loading, timeout, retry, offline, and partial-result states.
- Freeze the model and API versions for the demo; ensure artifacts and instructions are reproducible on the demo machine/device.
- Run the scripted demo against known positive, negative, ambiguous, and unavailable-service cases.
- Deliverables: end-to-end demo, setup guide, benchmark summary, and fallback recording/demo data if connectivity fails.

## Suggested sequencing for a short hackathon

1. Requirement and API agreement.
2. API stub + deterministic trust rules + sample response.
3. Synthetic fixtures and contract tests.
4. Data audit and baseline model only if data is suitable.
5. Connect app to API and demonstrate one complete flow.
6. Add model inference behind the same interface, evaluate, and freeze.
7. Document privacy, limitations, setup, and fallback behavior.

Protect the end-to-end demo path first; advanced training is valuable only after the input, labels, and output contract are settled.

## Initial API response shape

```json
{
  "request_id": "opaque-id",
  "status": "complete",
  "assessment": {
    "risk_level": "elevated",
    "score": 0.72,
    "confidence": "medium",
    "summary": "Several signals warrant checking this content."
  },
  "signals": [
    {"id": "claim_pattern", "result": "flagged", "reason": "...", "source": "rule-set-1"}
  ],
  "limitations": ["This is an automated assessment, not a factual verdict."],
  "versions": {"api": "v1", "model": "...", "rules": "..."}
}
```

Finalize fields with the mobile team and playbook; this is a working contract example, not a committed schema.

## Folder guide

- `services/api/src`: transport layer, validation, routes, and application wiring.
- `services/trust_engine/src`: orchestration and scoring; keep API/framework code out.
- `services/trust_engine/rules`: versioned deterministic checks and rationale.
- `ml/data`: local-only raw and processed datasets; add ignore rules before placing real data here.
- `ml/configs`: training/evaluation settings.
- `ml/src/prism_ml`: reusable data, feature, training, and evaluation code.
- `ml/models`: checked-in small metadata/config only; large model binaries belong in artifact storage or release assets.
- `ml/artifacts`: local generated outputs; do not commit by default.
- `ml/model_cards`: intended use, data, metrics, limitations, and version notes.
- `reports`: fairness, performance, and privacy evaluation outputs.
- `tests`: unit, integration, and synthetic fixture coverage.
- `deploy`: local and container deployment assets.
- `docs`: API, architecture, requirements, and operating guides.

## Exit criteria before calling the MVP ready

- Mobile client can complete one user-visible assessment using a stable API contract.
- Offline or model-unavailable behavior is explicit and useful.
- Baseline and model are compared on a held-out set with documented error rates and subgroup checks.
- Every score has understandable signal-level rationale and uncertainty handling.
- Data sources, licenses, model version, limitations, and setup steps are recorded.
- Demo path works from a clean setup using the repository instructions.
