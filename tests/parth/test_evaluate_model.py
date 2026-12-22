import csv
from collections import Counter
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


def test_evaluator_rejects_invalid_prediction_label(tmp_path: Path):
    holdout = tmp_path / "holdout.csv"
    predictions = tmp_path / "predictions.csv"
    holdout.write_text("case_id,language,label\na,en,scam\n", encoding="utf-8")
    predictions.write_text("case_id,prediction\na,uncertain\n", encoding="utf-8")
    with pytest.raises(ValueError, match="scam or benign"):
        evaluate(holdout, predictions)


def test_evaluator_rejects_invalid_holdout_label(tmp_path: Path):
    holdout = tmp_path / "holdout.csv"
    predictions = tmp_path / "predictions.csv"
    holdout.write_text("case_id,language,label\na,en,unknown\n", encoding="utf-8")
    predictions.write_text("case_id,prediction\na,scam\n", encoding="utf-8")
    with pytest.raises(ValueError, match="Holdout label"):
        evaluate(holdout, predictions)


def test_evaluator_rejects_duplicate_holdout_cases(tmp_path: Path):
    holdout = tmp_path / "holdout.csv"
    predictions = tmp_path / "predictions.csv"
    holdout.write_text("case_id,language,label\na,en,scam\na,en,benign\n", encoding="utf-8")
    predictions.write_text("case_id,prediction\na,scam\n", encoding="utf-8")
    with pytest.raises(ValueError, match="Holdout case_id"):
        evaluate(holdout, predictions)


def test_evaluator_reports_per_language_counts_and_metrics(tmp_path: Path):
    holdout = tmp_path / "holdout.csv"
    predictions = tmp_path / "predictions.csv"
    with holdout.open("w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=["case_id", "language", "label"])
        writer.writeheader()
        writer.writerows([
            {"case_id": "e1", "language": "en", "label": "scam"},
            {"case_id": "h1", "language": "hi", "label": "benign"},
            {"case_id": "x1", "language": "hinglish", "label": "benign"},
            {"case_id": "x2", "language": "hinglish", "label": "scam"},
        ])
    predictions.write_text("case_id,prediction\ne1,scam\nh1,benign\nx1,scam\nx2,benign\n", encoding="utf-8")
    result = evaluate(holdout, predictions)
    assert result["source_counts_by_language"] == {"en": 1, "hi": 1, "hinglish": 2}
    assert result["overall"]["n"] == 4
    assert result["by_language"]["en"]["recall"] == 1.0
    assert result["by_language"]["hi"] == {"n": 1, "tp": 0, "fp": 0, "tn": 1, "fn": 0,
                                           "precision": None, "recall": None, "f1": None,
                                           "fpr": 0.0, "fnr": None}
    assert result["by_language"]["hinglish"]["tp"] == 0
    assert result["by_language"]["hinglish"]["fp"] == 1
    assert result["by_language"]["hinglish"]["fn"] == 1


def test_frozen_holdout_matches_documented_counts():
    holdout_path = Path(__file__).with_name("blind_synthetic_holdout.csv")
    with holdout_path.open(encoding="utf-8", newline="") as f:
        rows = list(csv.DictReader(f))
    assert len(rows) == 24
    assert len({row["case_id"] for row in rows}) == 24
    counts = Counter((row["language"], row["label"]) for row in rows)
    # Frozen synthetic holdout: 8 per language, 3 scam and 5 benign per slice (9 scam, 15 benign total).
    assert counts == {("en", "scam"): 3, ("en", "benign"): 5,
                      ("hi", "scam"): 3, ("hi", "benign"): 5,
                      ("hinglish", "scam"): 3, ("hinglish", "benign"): 5}
