# Text-model evaluation status

The checked-in synthetic holdout contains 30 cases: 10 English, 10 Hindi (Devanagari), and 10 Hinglish. Each language slice has five scam and five benign examples (15 scam and 15 benign overall). This is a small synthetic feasibility set. It is not representative population data and cannot establish real-world model performance.

No frozen prediction file is included. Precision, recall, F1, confusion matrix, false-positive rate, and false-negative rate for this holdout are therefore not measured.

## Evaluate one frozen model

From the repository root, supply one prediction per holdout case:

~~~bash
python tests/evaluation/evaluate_model.py predictions.csv
~~~

The CSV must contain exactly case_id,prediction, with one unique row for every case and a prediction of scam or benign.

## Compare a baseline with a mitigation

~~~bash
python tests/evaluation/evaluate_model.py --baseline v1_predictions.csv --mitigated v2_predictions.csv
~~~

Both prediction files must cover the exact same holdout case IDs. The evaluator reports overall and per-language counts, confusion-matrix values, precision, recall, F1, FPR and FNR, plus mitigated-minus-baseline metric deltas. Undefined metrics remain null.

Do not tune thresholds or model parameters on this holdout. Once it is used for model selection, it is no longer a blind holdout.

## Interpretation

- The synthetic language slices support only exploratory checks.
- They are not a fairness certification and do not support demographic fairness claims.
- Unit-test fixtures are test inputs, not model predictions.
- No volunteer explanation-comprehension study has been run; that outcome is not measured.
