# Language robustness notes

The current blind set contains 10 synthetic examples per language (English, Hindi, Hinglish), with five scam and five benign examples per slice. This supports only exploratory language/script robustness checks. Do not call this a fairness pass or infer demographic attributes from text.

Baseline and mitigated model versions must be evaluated on this same untouched holdout. Record model versions, the mitigation applied to training data, and both metric outputs. Never alter per-language thresholds using holdout outcomes. Metrics remain **not measured** until frozen predictions from the model are provided.

Once both prediction sets are available, use the paired comparison mode (see `../performance/README.md`):

```powershell
python tests/parth/evaluate_model.py --baseline v1_predictions.csv --mitigated v2_predictions.csv
```

Review per-language sample counts, confusion-matrix counts (`tp`, `fp`, `tn`, `fn`), FPR, and FNR before and after the documented mitigation, along with `deltas_mitigated_minus_baseline`. With only 10 synthetic cases per language, small count changes can swing rates substantially; treat these slices as exploratory signal, not a fairness certification or demographic fairness claim.
