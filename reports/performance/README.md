# Blind evaluation status

The synthetic holdout has 24 cases: 8 English, 8 Hindi (Devanagari), and 8 Hinglish. Each language slice has three scam and five benign examples (9 scam and 15 benign overall), so class balance is uneven. This is a small, synthetic feasibility set, so language comparisons are exploratory and do not establish real-world performance or fairness.

No model prediction file was supplied when this report was drafted. Precision, recall, F1, confusion matrix, false-positive rate, and false-negative rate are therefore **not measured**. Run `python tests/parth/evaluate_model.py predictions.csv` after Krishna supplies one frozen prediction per case. Do not tune on this holdout. The resulting output reports all requested metrics overall and by language with sample counts.
