# Blind evaluation status

The synthetic holdout has 24 cases: 8 English, 8 Hindi (Devanagari), and 8 Hinglish; each language has four scam and four benign examples. This is a small feasibility set, so language comparisons are exploratory and do not establish real-world performance or fairness.

No model prediction file was supplied when this report was drafted. Precision, recall, F1, confusion matrix, false-positive rate, and false-negative rate are therefore **not measured**. Run `python tests/parth/evaluate_model.py predictions.csv` after Krishna supplies one frozen prediction per case. Do not tune on this holdout. The resulting output reports all requested metrics overall and by language with sample counts.
