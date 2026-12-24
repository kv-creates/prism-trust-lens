# Local English scam-wording model

This directory contains the small text-model preparation, training, export and evaluation pipeline used to produce the local scam-wording asset consumed by the Android app.

## Contents

- data/train.jsonl and data/test.jsonl — checked-in text-model examples.
- scripts/prepare_data.py — data preparation utilities.
- scripts/train_model.py — training entry point.
- scripts/evaluate_model.py — evaluation helpers.
- scripts/export_model.py — export to the JSON representation used by the Android implementation.
- scripts/test_parity.py — parity checks for exported behaviour.
- models/scam_model.json — exported model artifact.
- test_fixtures.json — pipeline test fixture.

The Android app contains a packaged copy of the JSON model at apps/android/PRISMQuickLens/app/src/main/assets/scam_model.json. The two copies currently have identical contents. Keep them in sync when the artifact changes.

## Scope and limitations

The model is an English-oriented scam-wording signal, not a fact-checker, sender-authentication system, or proof of malicious intent. The training/evaluation material is synthetic. The detailed local text-model card is [../reports/model-card.md](../reports/model-card.md).

The small synthetic test split reports a material false-positive rate. Do not present the recorded synthetic metrics as real-world accuracy or claim validated Hindi, Marathi, or code-switched performance.

## Reproducing the pipeline

Inspect each script's command-line options before running a training or export job. Keep generated outputs out of source control unless they are intentional, reviewed release artifacts. Record dataset provenance, model version, preprocessing, thresholds, and test split whenever the model changes.
