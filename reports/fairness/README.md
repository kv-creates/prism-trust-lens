# Language-slice robustness notes

The exploratory synthetic holdout has 10 examples per language slice (English, Hindi, and Hinglish), with five scam and five benign examples in each slice. It is a small balanced feasibility fixture, not a representative population sample.

These slices do not establish fairness, demographic parity, language safety, or real-world robustness. Do not infer demographic attributes from text.

If frozen model predictions become available, evaluate the baseline and mitigated versions on the same unchanged holdout:

~~~bash
python tests/evaluation/evaluate_model.py --baseline v1_predictions.csv --mitigated v2_predictions.csv
~~~

Record the model versions, mitigation, sample counts, confusion-matrix counts, FPR and FNR before and after the change. Do not tune thresholds against this holdout. With only 10 synthetic cases per language, individual errors materially change the rates.

Metrics remain not measured until frozen predictions are provided and evaluated. See [the evaluation protocol](../performance/README.md).
