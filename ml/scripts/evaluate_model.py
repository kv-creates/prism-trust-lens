"""
evaluate_model.py
=================
Evaluates the exported TF-IDF + Logistic Regression model on the test set.
Prints precision, recall, F1, confusion matrix, and false-positive rate.

No metrics are invented — all are computed from the genuinely held-out test
split using the exported model JSON (same format the Android app loads at runtime).
"""

import json
import os
import sys

import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics import (
    precision_score,
    recall_score,
    f1_score,
    confusion_matrix,
)

SCRIPT_DIR = os.path.dirname(__file__)
ML_DIR = os.path.join(SCRIPT_DIR, "..")
DATA_DIR = os.path.join(ML_DIR, "data")
MODEL_DIR = os.path.join(ML_DIR, "models")


def load_jsonl(path):
    rows = []
    with open(path, "r", encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if line:
                rows.append(json.loads(line))
    return rows


def main():
    model_path = os.path.join(MODEL_DIR, "scam_model.json")
    test_path = os.path.join(DATA_DIR, "test.jsonl")

    if not os.path.exists(model_path):
        print(f"Model not found at {model_path}. Run train_model.py first.", file=sys.stderr)
        sys.exit(1)
    if not os.path.exists(test_path):
        print(f"Test data not found at {test_path}. Run prepare_data.py first.", file=sys.stderr)
        sys.exit(1)

    with open(model_path, "r", encoding="utf-8") as f:
        model_data = json.load(f)

    test_rows = load_jsonl(test_path)
    X_test = [r["text"] for r in test_rows]
    y_test = [r["label"] for r in test_rows]

    vocabulary = model_data["vocabulary"]
    idf = model_data["idf"]
    coefficients = model_data["coefficients"]
    intercept = model_data["intercept"]

    # Build feature array in vocabulary order
    feature_names = sorted(vocabulary, key=lambda t: vocabulary[t])
    n_features = len(feature_names)

    idf_array = np.array([idf.get(term, 1.0) for term in feature_names], dtype=float)
    coef_array = np.array([coefficients.get(term, 0.0) for term in feature_names], dtype=float)

    # Vectorize test texts using the same vocabulary + idf
    vectorizer = TfidfVectorizer(
        vocabulary=vocabulary,
        lowercase=True,
        sublinear_tf=True,
        use_idf=False,  # we apply idf manually below
    )
    X_test_raw = vectorizer.fit_transform(X_test)  # term frequency only

    # Apply sublinear TF + IDF manually to match training pipeline
    # sublinear_tf: tf = 1 + log(tf)
    X_test_data = X_test_raw.toarray()
    # Only compute log for positive values to avoid divide-by-zero warning
    X_test_data = np.where(
        X_test_data > 0,
        1.0 + np.log(np.maximum(X_test_data, 1.0)),
        0.0,
    )
    X_test_vec = X_test_data * idf_array  # apply IDF
    # L2 normalize each row
    norms = np.linalg.norm(X_test_vec, axis=1, keepdims=True)
    norms = np.where(norms == 0, 1.0, norms)
    X_test_vec = X_test_vec / norms

    # Linear classification
    scores = X_test_vec.dot(coef_array) + intercept
    probabilities = 1.0 / (1.0 + np.exp(-scores))
    y_pred = (probabilities >= 0.5).astype(int)

    precision = precision_score(y_test, y_pred, zero_division=0)
    recall = recall_score(y_test, y_pred, zero_division=0)
    f1 = f1_score(y_test, y_pred, zero_division=0)
    cm = confusion_matrix(y_test, y_pred)
    tn, fp, fn, tp = cm.ravel()
    fpr = fp / (fp + tn) if (fp + tn) > 0 else 0.0

    print(f"Test samples: {len(y_test)}")
    print(f"Precision: {precision:.4f}")
    print(f"Recall:    {recall:.4f}")
    print(f"F1:        {f1:.4f}")
    print(f"Confusion matrix: TN={tn} FP={fp} FN={fn} TP={tp}")
    print(f"False positive rate: {fpr:.4f}")
    print()
    print("Limitations:")
    print("  - Metrics computed on synthetic data only")
    print("  - English-only tokenisation (Hindi/Marathi not tested)")
    print("  - Real-world performance may differ significantly")
