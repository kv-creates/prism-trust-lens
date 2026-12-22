import csv
from pathlib import Path

import pytest

from evaluate_model import evaluate


def test_evaluator_reports_language_counts_and_metrics(tmp_path: Path):
    holdout = tmp_path / "holdout.csv"
    predictions = tmp_path / "predictions.csv"
    with holdout.open("w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=["case_id", "language", "label"])
        writer.writeheader()
        writer.writerows([
            {"case_id": "a", "language": "en", "label": "scam"},
            {"case_id": "b", "language": "en", "label": "benign"},
        ])
    with predictions.open("w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=["case_id", "prediction"])
        writer.writeheader()
        writer.writerows([{"case_id": "a", "prediction": "scam"}, {"case_id": "b", "prediction": "scam"}])
    result = evaluate(holdout, predictions)
    assert result["overall"] == {"n": 2, "tp": 1, "fp": 1, "tn": 0, "fn": 0,
                                 "precision": 0.5, "recall": 1.0, "f1": 2 / 3, "fpr": 1.0, "fnr": 0.0}
    assert result["source_counts_by_language"] == {"en": 2}


def test_evaluator_rejects_incomplete_predictions(tmp_path: Path):
    holdout = tmp_path / "holdout.csv"
    predictions = tmp_path / "predictions.csv"
    holdout.write_text("case_id,language,label\na,en,scam\n", encoding="utf-8")
    predictions.write_text("case_id,prediction\n", encoding="utf-8")
    with pytest.raises(ValueError, match="exactly one row"):
        evaluate(holdout, predictions)


def test_evaluator_rejects_duplicate_predictions(tmp_path: Path):
    holdout = tmp_path / "holdout.csv"
    predictions = tmp_path / "predictions.csv"
    holdout.write_text("case_id,language,label\na,en,scam\n", encoding="utf-8")
    predictions.write_text("case_id,prediction\na,scam\na,benign\n", encoding="utf-8")
    with pytest.raises(ValueError, match="unique"):
        evaluate(holdout, predictions)
