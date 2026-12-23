# Blind evaluation status

The balanced synthetic holdout has 30 cases: 10 English, 10 Hindi (Devanagari), and 10 Hinglish. Each language slice has five scam and five benign examples (15 scam and 15 benign overall). This is a small, synthetic feasibility set, so language comparisons are exploratory and do not establish real-world performance or fairness.

No model prediction file was supplied when this report was drafted. Precision, recall, F1, confusion matrix, false-positive rate, and false-negative rate are therefore **not measured**. Run the evaluator only after Krishna supplies one frozen prediction per case (`case_id,prediction` with `scam` or `benign`). Do not tune on this holdout. Once predictions have been evaluated against it, treat the holdout as frozen.

## Single-model evaluation

```powershell
python tests/parth/evaluate_model.py predictions.csv
```

Output reports overall and per-language sample counts (`n`), confusion-matrix counts (`tp`, `fp`, `tn`, `fn`), precision, recall, F1, FPR, and FNR, plus `source_counts_by_language`. Metrics that have no positive/negative denominator are reported as `null` rather than fabricated.

## Paired baseline vs mitigated evaluation (v1 / v2)

Run both frozen prediction sets through the same untouched holdout:

```powershell
python tests/parth/evaluate_model.py --baseline v1_predictions.csv --mitigated v2_predictions.csv
```

The output contains `baseline` and `mitigated` summaries (each with overall and per-language sample counts, confusion-matrix counts, and all metrics) and `deltas_mitigated_minus_baseline` with `overall` and `by_language` entries for `precision`, `recall`, `f1`, `fpr`, and `fnr`. Positive deltas improve precision/recall/F1; negative deltas improve FPR/FNR. A delta is `null` if either underlying metric is undefined. Both files must contain the exact same unique holdout `case_id` values and only `scam`/`benign` labels; otherwise the evaluator raises an error. Prediction CSV headers must contain exactly `case_id` and `prediction`; holdout CSVs allow only `case_id`, `language`, `text`, `label`, and `scenario_family` while requiring `case_id`, `language`, and `label`. Duplicate header names, unexpected named headers, blank or missing `case_id`, `language`, `label`, or `prediction` values, duplicate IDs, and rows with extra values are rejected with explicit `ValueError` messages before any metrics are computed.

These 10-case language slices are exploratory feasibility checks, **not a fairness pass** and not evidence of real-world model quality. Record model versions and the documented mitigation applied to training data alongside any output. Unit-test CSV fixtures under `tests/parth/test_evaluate_model.py` are temporary test inputs, not model predictions or measured results.

No volunteer explanation-comprehension check has been run; explanation comprehension is **not measured** and no score is reported.
