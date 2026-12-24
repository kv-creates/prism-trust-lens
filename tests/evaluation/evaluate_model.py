"""Evaluate Krishna-provided blind predictions; never tune on this holdout.

Single-model mode:
    python tests/evaluation/evaluate_model.py predictions.csv

Paired baseline vs mitigated comparison (same frozen holdout):
    python tests/evaluation/evaluate_model.py --baseline v1_predictions.csv --mitigated v2_predictions.csv
"""
import argparse
import csv
import json
from collections import Counter, defaultdict
from pathlib import Path

VALID_LABELS = {"scam", "benign"}
METRIC_KEYS = ("precision", "recall", "f1", "fpr", "fnr")
PREDICTION_COLUMNS = ("case_id", "prediction")
HOLDOUT_REQUIRED_COLUMNS = ("case_id", "language", "label")
HOLDOUT_ALLOWED_COLUMNS = frozenset({"case_id", "language", "text", "label", "scenario_family"})
EXPLORATORY_NOTE = (
    "Small synthetic holdout only. Per-language slices are exploratory, are not a fairness pass, "
    "and do not establish real-world performance."
)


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


def _read_rows(path: Path, required_columns: tuple[str, ...], allowed_columns: frozenset[str],
               label: str) -> list[dict]:
    with path.open(encoding="utf-8", newline="") as f:
        reader = csv.DictReader(f)
        fieldnames = reader.fieldnames or []
        duplicates = sorted(name for name, count in Counter(fieldnames).items() if count > 1)
        if duplicates:
            raise ValueError(f"{label} CSV has duplicate column names: {', '.join(duplicates)}")
        missing = [name for name in required_columns if name not in fieldnames]
        if missing:
            raise ValueError(f"{label} CSV must contain {','.join(sorted(required_columns))}")
        unexpected = sorted(set(fieldnames) - allowed_columns)
        if unexpected:
            raise ValueError(f"{label} CSV has unexpected columns: {', '.join(unexpected)}")
        rows = list(reader)
    for row in rows:
        if None in row:
            raise ValueError(f"{label} CSV row has unexpected extra columns")
    return rows


def _required_text(row: dict, key: str, label: str, field: str) -> str:
    value = row.get(key)
    if not isinstance(value, str) or not value.strip():
        raise ValueError(f"{label} {field} must not be blank or missing")
    return value.strip()


def load_holdout(holdout_path: Path):
    rows = _read_rows(holdout_path, HOLDOUT_REQUIRED_COLUMNS, HOLDOUT_ALLOWED_COLUMNS, "Holdout")
    holdout = {}
    for row in rows:
        case_id = _required_text(row, "case_id", "Holdout CSV", "case_id")
        if case_id in holdout:
            raise ValueError("Holdout case_id values must be unique")
        language = _required_text(row, "language", "Holdout CSV", "language")
        label = _required_text(row, "label", "Holdout CSV", "label")
        if label not in VALID_LABELS:
            raise ValueError("Holdout label must be scam or benign")
        holdout[case_id] = {**row, "case_id": case_id, "language": language, "label": label}
    return list(holdout.values()), holdout


def load_predictions(predictions_path: Path, expected_ids: set[str]) -> dict[str, str]:
    rows = _read_rows(predictions_path, PREDICTION_COLUMNS, frozenset(PREDICTION_COLUMNS), "Predictions")
    predictions = {}
    for row in rows:
        case_id = _required_text(row, "case_id", "Predictions CSV", "case_id")
        if case_id in predictions:
            raise ValueError("Prediction case_id values must be unique")
        predictions[case_id] = _required_text(row, "prediction", "Predictions CSV", "prediction")
    missing = sorted(expected_ids - set(predictions), key=str)
    extra = sorted(set(predictions) - expected_ids, key=str)
    if missing or extra:
        raise ValueError(
            "Predictions must contain exactly one row for every holdout case_id "
            f"(missing: {missing}, unexpected: {extra})"
        )
    if any(value not in VALID_LABELS for value in predictions.values()):
        raise ValueError("prediction must be scam or benign")
    return predictions


def summarize(holdout_rows: list[dict], predictions: dict[str, str]) -> dict:
    rows = [{**row, "prediction": predictions[row["case_id"]]} for row in holdout_rows]
    grouped = defaultdict(list)
    for row in rows:
        grouped[row["language"]].append(row)
    languages = sorted(grouped)
    return {
        "exploratory_note": EXPLORATORY_NOTE,
        "overall": score(rows),
        "by_language": {lang: score(grouped[lang]) for lang in languages},
        "source_counts_by_language": {lang: len(grouped[lang]) for lang in languages},
    }


def evaluate(holdout_path: Path, predictions_path: Path) -> dict:
    holdout_rows, holdout = load_holdout(holdout_path)
    predictions = load_predictions(predictions_path, set(holdout))
    return summarize(holdout_rows, predictions)


def metric_deltas(baseline: dict, mitigated: dict) -> dict:
    """Positive values improve precision/recall/F1; negative values improve FPR/FNR."""
    def diff(before: dict, after: dict) -> dict[str, float | None]:
        return {key: (after[key] - before[key]
                      if before[key] is not None and after[key] is not None else None)
                for key in METRIC_KEYS}

    return {
        "overall": diff(baseline["overall"], mitigated["overall"]),
        "by_language": {
            lang: diff(baseline["by_language"][lang], mitigated["by_language"][lang])
            for lang in sorted(baseline["by_language"])
        },
    }


def compare(holdout_path: Path, baseline_path: Path, mitigated_path: Path) -> dict:
    holdout_rows, holdout = load_holdout(holdout_path)
    expected_ids = set(holdout)
    baseline_predictions = load_predictions(baseline_path, expected_ids)
    mitigated_predictions = load_predictions(mitigated_path, expected_ids)
    baseline = summarize(holdout_rows, baseline_predictions)
    mitigated = summarize(holdout_rows, mitigated_predictions)
    return {
        "comparison": "baseline_vs_mitigated",
        "exploratory_note": EXPLORATORY_NOTE,
        "baseline": baseline,
        "mitigated": mitigated,
        "deltas_mitigated_minus_baseline": metric_deltas(baseline, mitigated),
    }


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("predictions_csv", nargs="?", type=Path,
                        help="Single-model CSV with case_id,prediction from the frozen model")
    parser.add_argument("--baseline", type=Path, help="Baseline (v1) predictions CSV")
    parser.add_argument("--mitigated", type=Path, help="Mitigated (v2) predictions CSV")
    parser.add_argument("--holdout", type=Path, default=Path(__file__).with_name("blind_synthetic_holdout.csv"))
    args = parser.parse_args()

    paired = args.baseline is not None or args.mitigated is not None
    if paired:
        if args.predictions_csv is not None or args.baseline is None or args.mitigated is None:
            parser.error("comparison mode requires --baseline and --mitigated without a positional predictions file")
        result = compare(args.holdout, args.baseline, args.mitigated)
    else:
        if args.predictions_csv is None:
            parser.error("provide a predictions CSV or both --baseline and --mitigated")
        result = evaluate(args.holdout, args.predictions_csv)
    print(json.dumps(result, indent=2, ensure_ascii=False))
