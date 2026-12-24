# Synthetic holdout evaluation tooling

This folder contains a small blind synthetic text holdout, red-team cases, an evaluator, and tests for the evaluator.

## Files

- blind_synthetic_holdout.csv — 30 balanced synthetic cases across English, Hindi and Hinglish.
- red_team_cases.csv — additional synthetic challenge cases.
- evaluate_model.py — computes overall and per-language confusion-matrix metrics from externally supplied frozen predictions.
- test_evaluate_model.py — tests validation, scoring, language grouping, and paired baseline/mitigation comparison.

## Run evaluator tests

From the repository root:

~~~bash
python -m pip install pytest
python -m pytest -q tests/evaluation
~~~

## Important interpretation

The checked-in CSV files are synthetic examples, not real user messages and not predictions produced by the current Android model. No model metrics are measured by the presence of this test set. Its small per-language slices are exploratory only, not representative population data and not a fairness evaluation.
