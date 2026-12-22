"""Evaluate Krishna-provided blind predictions; never tune on this holdout."""
import argparse
import csv
import json
from collections import defaultdict
from pathlib import Path


def score(rows):
    tp = sum(r["label"] == "scam" and r["prediction"] == "scam" for r in rows)
    fp = sum(r["label"] == "benign" and r["prediction"] == "scam" for r in rows)
    tn = sum(r["label"] == "benign" and r["prediction"] == "benign" for r in rows)
    fn = sum(r["label"] == "scam" and r["prediction"] == "benign" for r in rows)
    precision = tp / (tp + fp) if tp + fp else None
    recall = tp / (tp + fn) if tp + fn else None
    f1 = 2 * precision * recall / (precision + recall) if precision is not None and recall is not None and precision + recall else None
    return {"n": len(rows), "tp": tp, "fp": fp, "tn": tn, "fn": fn,
            "precision": precision, "recall": recall, "f1": f1,
            "fpr": fp / (fp + tn) if fp + tn else None,
            "fnr": fn / (fn + tp) if fn + tp else None}


def evaluate(holdout_path: Path, predictions_path: Path):
    with holdout_path.open(encoding="utf-8", newline="") as f:
        holdout_reader = csv.DictReader(f)
        if not {"case_id", "language", "label"}.issubset(holdout_reader.fieldnames or []):
            raise ValueError("Holdout CSV must contain case_id,language,label")
        holdout_rows = list(holdout_reader)
    if len({r["case_id"] for r in holdout_rows}) != len(holdout_rows):
        raise ValueError("Holdout case_id values must be unique")
    if any(r["label"] not in {"scam", "benign"} for r in holdout_rows):
        raise ValueError("Holdout label must be scam or benign")
    if any(not (r["language"] or "").strip() for r in holdout_rows):
        raise ValueError("Holdout language must not be blank")
    holdout = {r["case_id"]: r for r in holdout_rows}
    with predictions_path.open(encoding="utf-8", newline="") as f:
        prediction_reader = csv.DictReader(f)
        if not {"case_id", "prediction"}.issubset(prediction_reader.fieldnames or []):
            raise ValueError("Predictions CSV must contain case_id,prediction")
        prediction_rows = list(prediction_reader)
    if len({r["case_id"] for r in prediction_rows}) != len(prediction_rows):
        raise ValueError("Prediction case_id values must be unique")
    predictions = {r["case_id"]: r["prediction"] for r in prediction_rows}
    if set(predictions) != set(holdout):
        raise ValueError("Predictions must contain exactly one row for every holdout case_id")
    if any(value not in {"scam", "benign"} for value in predictions.values()):
        raise ValueError("prediction must be scam or benign")
    rows = [{**row, "prediction": predictions[key]} for key, row in holdout.items()]
    grouped = defaultdict(list)
    for row in rows: grouped[row["language"]].append(row)
    return {"overall": score(rows), "by_language": {lang: score(group) for lang, group in sorted(grouped.items())},
            "source_counts_by_language": {lang: sum(r["language"] == lang for r in holdout.values()) for lang in sorted(grouped)}}


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("predictions_csv", type=Path, help="CSV with case_id,prediction from the frozen model")
    parser.add_argument("--holdout", type=Path, default=Path(__file__).with_name("blind_synthetic_holdout.csv"))
    args = parser.parse_args()
    print(json.dumps(evaluate(args.holdout, args.predictions_csv), indent=2, ensure_ascii=False))
