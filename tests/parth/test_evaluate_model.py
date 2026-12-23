import csv
import json
import re
import subprocess
import sys
from collections import Counter
from pathlib import Path

import pytest

from evaluate_model import compare, evaluate, load_holdout, metric_deltas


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


@pytest.mark.parametrize("content,expected_message", [
    ("case_id,language,label\n,en,scam\n", "Holdout CSV case_id must not be blank or missing"),
    ("case_id,language,label\n   ,en,scam\n", "Holdout CSV case_id must not be blank or missing"),
    ("case_id,language,label\n,,\n", "Holdout CSV case_id must not be blank or missing"),
    ("case_id,language,label\na,,scam\n", "Holdout CSV language must not be blank or missing"),
    ("case_id,language,label\na,  ,scam\n", "Holdout CSV language must not be blank or missing"),
    ("case_id,language,label\na\n", "Holdout CSV language must not be blank or missing"),
    ("case_id,language,label\na,en,\n", "Holdout CSV label must not be blank or missing"),
    ("case_id,language,label\na,en,  \n", "Holdout CSV label must not be blank or missing"),
    ("case_id,language,label\na,en\n", "Holdout CSV label must not be blank or missing"),
    ("case_id,language,label\na,en,scam,extra\n", "Holdout CSV row has unexpected extra columns"),
])
def test_evaluator_rejects_blank_or_malformed_holdout_rows(tmp_path: Path, content: str, expected_message: str):
    holdout = tmp_path / "holdout.csv"
    predictions = tmp_path / "predictions.csv"
    holdout.write_text(content, encoding="utf-8")
    predictions.write_text("case_id,prediction\na,scam\n", encoding="utf-8")
    with pytest.raises(ValueError, match=re.escape(expected_message)):
        evaluate(holdout, predictions)


@pytest.mark.parametrize("content,expected_message", [
    ("case_id,prediction\n,scam\n", "Predictions CSV case_id must not be blank or missing"),
    ("case_id,prediction\n   ,scam\n", "Predictions CSV case_id must not be blank or missing"),
    ("case_id,prediction\n,\n", "Predictions CSV case_id must not be blank or missing"),
    ("case_id,prediction\na,\n", "Predictions CSV prediction must not be blank or missing"),
    ("case_id,prediction\na,  \n", "Predictions CSV prediction must not be blank or missing"),
    ("case_id,prediction\na\n", "Predictions CSV prediction must not be blank or missing"),
    ("case_id,prediction\na,scam,extra\n", "Predictions CSV row has unexpected extra columns"),
])
def test_evaluator_rejects_blank_or_malformed_prediction_rows(tmp_path: Path, content: str, expected_message: str):
    holdout = tmp_path / "holdout.csv"
    predictions = tmp_path / "predictions.csv"
    holdout.write_text("case_id,language,label\na,en,scam\n", encoding="utf-8")
    predictions.write_text(content, encoding="utf-8")
    with pytest.raises(ValueError, match=re.escape(expected_message)):
        evaluate(holdout, predictions)


@pytest.mark.parametrize("header", [
    "case_id,prediction,confidence",
    "case_id,prediction,prediction",
    "case_id,prediction,",
])
def test_evaluator_rejects_unexpected_or_duplicate_prediction_headers(tmp_path: Path, header: str):
    holdout = tmp_path / "holdout.csv"
    predictions = tmp_path / "predictions.csv"
    holdout.write_text("case_id,language,label\na,en,scam\n", encoding="utf-8")
    predictions.write_text(f"{header}\na,scam\n", encoding="utf-8")
    with pytest.raises(ValueError, match="Predictions CSV has (unexpected columns|duplicate column names)"):
        evaluate(holdout, predictions)


@pytest.mark.parametrize("header,expected_message", [
    ("case_id,language,label,notes", "Holdout CSV has unexpected columns: notes"),
    ("case_id,language,label,case_id", "Holdout CSV has duplicate column names: case_id"),
    ("case_id,language,label,", "Holdout CSV has unexpected columns: "),
])
def test_evaluator_rejects_unexpected_or_duplicate_holdout_headers(
    tmp_path: Path, header: str, expected_message: str
):
    holdout = tmp_path / "holdout.csv"
    predictions = tmp_path / "predictions.csv"
    holdout.write_text(f"{header}\na,en,scam\n", encoding="utf-8")
    predictions.write_text("case_id,prediction\na,scam\n", encoding="utf-8")
    with pytest.raises(ValueError, match=re.escape(expected_message)):
        evaluate(holdout, predictions)


def test_real_holdout_loads_with_all_supported_columns():
    holdout_path = Path(__file__).with_name("blind_synthetic_holdout.csv")
    rows, holdout = load_holdout(holdout_path)
    assert len(rows) == len(holdout) == 30
    assert set(rows[0]) == {"case_id", "language", "text", "label", "scenario_family"}
    assert rows[0]["case_id"] == "EN001"
    assert rows[0]["label"] == "scam"
    assert rows[0]["language"] == "en"


def test_frozen_holdout_matches_documented_counts():
    holdout_path = Path(__file__).with_name("blind_synthetic_holdout.csv")
    with holdout_path.open(encoding="utf-8", newline="") as f:
        rows = list(csv.DictReader(f))
    assert len(rows) == 30
    assert len({row["case_id"] for row in rows}) == 30
    counts = Counter((row["language"], row["label"]) for row in rows)
    # Balanced frozen synthetic holdout: 10 per language, 5 scam and 5 benign per slice
    # (15 scam, 15 benign total). Keep untouched once predictions are evaluated.
    assert counts == {("en", "scam"): 5, ("en", "benign"): 5,
                      ("hi", "scam"): 5, ("hi", "benign"): 5,
                      ("hinglish", "scam"): 5, ("hinglish", "benign"): 5}


@pytest.mark.parametrize("which", ["baseline", "mitigated"])
@pytest.mark.parametrize("content,expected_message", [
    ("case_id,prediction\n,scam\ne2,benign\nh1,benign\nh2,benign\n",
     "Predictions CSV case_id must not be blank or missing"),
    ("case_id,prediction\ne1,scam\ne2,\nh1,benign\nh2,benign\n",
     "Predictions CSV prediction must not be blank or missing"),
    ("case_id,prediction\ne1,scam\ne2,benign\nh1,benign\nh2\n",
     "Predictions CSV prediction must not be blank or missing"),
])
def test_compare_rejects_blank_or_malformed_rows_without_type_error(
    tmp_path: Path, which: str, content: str, expected_message: str
):
    holdout, baseline, mitigated = paired_files(tmp_path)
    target = baseline if which == "baseline" else mitigated
    target.write_text(content, encoding="utf-8")
    with pytest.raises(ValueError, match=re.escape(expected_message)):
        compare(holdout, baseline, mitigated)


def test_evaluator_rejects_blank_holdout_case_id_in_paired_mode(tmp_path: Path):
    holdout, baseline, mitigated = paired_files(tmp_path)
    holdout.write_text("case_id,language,label\n,en,scam\ne2,en,benign\nh1,hi,scam\nh2,hi,benign\n",
                       encoding="utf-8")
    with pytest.raises(ValueError, match="Holdout CSV case_id must not be blank or missing"):
        compare(holdout, baseline, mitigated)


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
    assert len(rows) == 30
    assert len({row["case_id"] for row in rows}) == 30
    counts = Counter((row["language"], row["label"]) for row in rows)
    # Balanced frozen synthetic holdout: 10 per language, 5 scam and 5 benign per slice
    # (15 scam, 15 benign total). Keep untouched once predictions are evaluated.
    assert counts == {("en", "scam"): 5, ("en", "benign"): 5,
                      ("hi", "scam"): 5, ("hi", "benign"): 5,
                      ("hinglish", "scam"): 5, ("hinglish", "benign"): 5}


def write_holdout(path: Path):
    with path.open("w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=["case_id", "language", "label"])
        writer.writeheader()
        writer.writerows([
            {"case_id": "e1", "language": "en", "label": "scam"},
            {"case_id": "e2", "language": "en", "label": "benign"},
            {"case_id": "h1", "language": "hi", "label": "scam"},
            {"case_id": "h2", "language": "hi", "label": "benign"},
        ])


def write_predictions(path: Path, rows):
    with path.open("w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=["case_id", "prediction"])
        writer.writeheader()
        writer.writerows(rows)


def paired_files(tmp_path: Path):
    holdout = tmp_path / "holdout.csv"
    baseline = tmp_path / "baseline.csv"
    mitigated = tmp_path / "mitigated.csv"
    write_holdout(holdout)
    write_predictions(baseline, [
        {"case_id": "e1", "prediction": "scam"},
        {"case_id": "e2", "prediction": "scam"},
        {"case_id": "h1", "prediction": "benign"},
        {"case_id": "h2", "prediction": "benign"},
    ])
    write_predictions(mitigated, [
        {"case_id": "e1", "prediction": "scam"},
        {"case_id": "e2", "prediction": "benign"},
        {"case_id": "h1", "prediction": "scam"},
        {"case_id": "h2", "prediction": "benign"},
    ])
    return holdout, baseline, mitigated


def test_compare_reports_both_models_counts_and_deltas(tmp_path: Path):
    holdout, baseline, mitigated = paired_files(tmp_path)
    result = compare(holdout, baseline, mitigated)
    assert result["comparison"] == "baseline_vs_mitigated"
    assert "not a fairness pass" in result["exploratory_note"]
    assert "exploratory" in result["baseline"]["exploratory_note"].lower()
    assert "exploratory" in result["mitigated"]["exploratory_note"].lower()

    for model in ("baseline", "mitigated"):
        assert result[model]["source_counts_by_language"] == {"en": 2, "hi": 2}
        assert result[model]["overall"]["n"] == 4
        assert set(result[model]["by_language"]) == {"en", "hi"}
        for lang in ("en", "hi"):
            counts = result[model]["by_language"][lang]
            assert counts["n"] == 2
            assert counts["tp"] + counts["fp"] + counts["tn"] + counts["fn"] == counts["n"]

    assert result["baseline"]["overall"] == {"n": 4, "tp": 1, "fp": 1, "tn": 1, "fn": 1,
                                             "precision": 0.5, "recall": 0.5, "f1": 0.5,
                                             "fpr": 0.5, "fnr": 0.5}
    assert result["mitigated"]["overall"] == {"n": 4, "tp": 2, "fp": 0, "tn": 2, "fn": 0,
                                              "precision": 1.0, "recall": 1.0, "f1": 1.0,
                                              "fpr": 0.0, "fnr": 0.0}
    assert result["baseline"]["by_language"]["en"]["fp"] == 1
    assert result["baseline"]["by_language"]["hi"]["fn"] == 1
    assert result["mitigated"]["by_language"]["en"] == {"n": 2, "tp": 1, "fp": 0, "tn": 1, "fn": 0,
                                                        "precision": 1.0, "recall": 1.0, "f1": 1.0,
                                                        "fpr": 0.0, "fnr": 0.0}
    assert result["mitigated"]["by_language"]["hi"] == result["mitigated"]["by_language"]["en"]

    deltas = result["deltas_mitigated_minus_baseline"]
    assert deltas["overall"] == {"precision": 0.5, "recall": 0.5, "f1": 0.5, "fpr": -0.5, "fnr": -0.5}
    assert deltas["by_language"]["en"] == {"precision": 0.5, "recall": 0.0,
                                           "f1": pytest.approx(1 / 3), "fpr": -1.0, "fnr": 0.0}
    assert deltas["by_language"]["hi"] == {"precision": None, "recall": 1.0,
                                           "f1": None, "fpr": 0.0, "fnr": -1.0}


@pytest.mark.parametrize("which", ["baseline", "mitigated"])
def test_compare_rejects_mismatched_case_ids(tmp_path: Path, which: str):
    holdout, baseline, mitigated = paired_files(tmp_path)
    target = baseline if which == "baseline" else mitigated
    target.write_text("case_id,prediction\ne1,scam\ne2,benign\nh1,benign\n", encoding="utf-8")
    with pytest.raises(ValueError, match="exactly one row"):
        compare(holdout, baseline, mitigated)

    target.write_text("case_id,prediction\ne1,scam\ne2,benign\nh1,benign\nh2,benign\nextra,scam\n",
                      encoding="utf-8")
    with pytest.raises(ValueError, match="unexpected: \\['extra'\\]"):
        compare(holdout, baseline, mitigated)


@pytest.mark.parametrize("which", ["baseline", "mitigated"])
def test_compare_rejects_duplicate_case_ids(tmp_path: Path, which: str):
    holdout, baseline, mitigated = paired_files(tmp_path)
    target = baseline if which == "baseline" else mitigated
    target.write_text("case_id,prediction\ne1,scam\ne1,benign\nh1,benign\nh2,benign\n", encoding="utf-8")
    with pytest.raises(ValueError, match="unique"):
        compare(holdout, baseline, mitigated)


@pytest.mark.parametrize("which", ["baseline", "mitigated"])
def test_compare_rejects_invalid_labels(tmp_path: Path, which: str):
    holdout, baseline, mitigated = paired_files(tmp_path)
    target = baseline if which == "baseline" else mitigated
    target.write_text("case_id,prediction\ne1,scam\ne2,benign\nh1,unknown\nh2,benign\n", encoding="utf-8")
    with pytest.raises(ValueError, match="scam or benign"):
        compare(holdout, baseline, mitigated)


def test_metric_deltas_are_none_when_undefined():
    baseline = {"overall": {"precision": None, "recall": 0.0, "f1": None, "fpr": 0.0, "fnr": 1.0},
                "by_language": {"en": {"precision": None, "recall": 0.0, "f1": None,
                                       "fpr": 0.0, "fnr": 1.0}}}
    mitigated = {"overall": {"precision": 1.0, "recall": 1.0, "f1": 1.0, "fpr": 0.0, "fnr": 0.0},
                 "by_language": {"en": {"precision": 1.0, "recall": 1.0, "f1": 1.0,
                                        "fpr": 0.0, "fnr": 0.0}}}
    assert metric_deltas(baseline, mitigated) == {
        "overall": {"precision": None, "recall": 1.0, "f1": None, "fpr": 0.0, "fnr": -1.0},
        "by_language": {"en": {"precision": None, "recall": 1.0, "f1": None,
                               "fpr": 0.0, "fnr": -1.0}},
    }


def test_cli_comparison_mode(tmp_path: Path):
    holdout, baseline, mitigated = paired_files(tmp_path)
    script = Path(__file__).with_name("evaluate_model.py")
    proc = subprocess.run(
        [sys.executable, str(script), "--holdout", str(holdout),
         "--baseline", str(baseline), "--mitigated", str(mitigated)],
        capture_output=True, text=True, check=True,
    )
    assert json.loads(proc.stdout)["deltas_mitigated_minus_baseline"]["overall"]["f1"] == 0.5

    invalid = subprocess.run(
        [sys.executable, str(script), "--baseline", str(baseline)],
        capture_output=True, text=True,
    )
    assert invalid.returncode == 2
    assert "--mitigated" in invalid.stderr
