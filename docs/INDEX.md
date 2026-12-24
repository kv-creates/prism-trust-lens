# Documentation index

Use this page to distinguish the active Android implementation from archived and separate research material.

## Current Android implementation

| Document | Purpose |
|---|---|
| [System overview](architecture/system-overview.md) | Runtime components, data flow, video sampling, and privacy boundary |
| [On-device model card](MODEL_CARD_ON_DEVICE.md) | Detectra v3 and Deep-Fake Detector v2 model provenance and limitations |
| [Data policy and privacy](DATA_POLICY_AND_PRIVACY.md) | Android media handling, local storage, permissions, and build-time model retrieval |
| [Third-party notices](THIRD_PARTY_NOTICES.md) | Upstream model declarations and principal Android dependencies |
| [Validation record](VALIDATION.md) | Dated CI evidence, incomplete checks, and release checklist |
| [Screenshot capture guide](SCREENSHOT_CAPTURE.md) | Procedure for genuine runtime screenshots |

## Submission and research context

- [Round 1 technical brief](ROUND1_SUBMISSION.md) — problem framing, implemented scope, USP, and demo outline.
- [Research references](REFERENCES.md) — papers, standards and official implementation references.
- [Archived multimodal evaluation](EVALUATION_MULTIMODAL.md) — historical synthetic-prototype measurements, not measurements for the current Android detectors.

## Separate API research prototype

- [API research status](api/README.md)
- [API model cards](MODEL_CARD_MULTIMODAL.md)
- [Retained API contract notes](API_CONTRACT.md)
- [Third-party notices](THIRD_PARTY_NOTICES.md)

The API prototype is not integrated into the current Android scan path and is not a production deployment.

## Evaluation and implementation support

- [Text-model performance protocol](../reports/performance/README.md)
- [Language-slice evaluation notes](../reports/fairness/README.md)
- [Local English model card](../reports/model-card.md)
- [ML training/export pipeline](../ml/README.md)
- [Synthetic holdout evaluator](../tests/evaluation/README.md)

Older personal planning files and early concept mockups are not maintained as implementation documentation. Use the root README and the current architecture/model/privacy documents as the source of truth.
