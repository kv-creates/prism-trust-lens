"""
train_model.py
================
Trains a TF-IDF + Logistic Regression scam-detection model.

Output:
  ml/models/scam_model.json   — exported model (vocabulary, IDF, coefficients,
                                intercept, class labels, version)

This is a genuine machine-learning model, not a rule-based if-statement chain.
"""

import json
import math
import os
import sys

import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import train_test_split

SCRIPT_DIR = os.path.dirname(__file__)
ML_DIR = os.path.join(SCRIPT_DIR, "..")
DATA_DIR = os.path.join(ML_DIR, "data")
MODEL_DIR = os.path.join(ML_DIR, "models")

os.makedirs(MODEL_DIR, exist_ok=True)


def load_jsonl(path):
    rows = []
    with open(path, "r", encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if line:
                rows.append(json.loads(line))
    return rows


def main():
    train_path = os.path.join(DATA_DIR, "train.jsonl")
    test_path = os.path.join(DATA_DIR, "test.jsonl")

    if not os.path.exists(train_path):
        print(f"Training data not found at {train_path}. Run prepare_data.py first.", file=sys.stderr)
        sys.exit(1)

    train_rows = load_jsonl(train_path)
    test_rows = load_jsonl(test_path) if os.path.exists(test_path) else []

    X_train = [r["text"] for r in train_rows]
    y_train = [r["label"] for r in train_rows]

    X_test = [r["text"] for r in test_rows] if test_rows else []
    y_test = [r["label"] for r in test_rows] if test_rows else []

    # TF-IDF vectorization — word unigrams + bigrams, English stop words removed
    vectorizer = TfidfVectorizer(
        ngram_range=(1, 2),
        stop_words="english",
        min_df=2,
        max_df=0.9,
        lowercase=True,
        sublinear_tf=True,
    )

    X_train_vec = vectorizer.fit_transform(X_train)

    # Logistic Regression with L2 regularization
    model = LogisticRegression(C=1.0, max_iter=1000, random_state=42, class_weight="balanced")
    model.fit(X_train_vec, y_train)

    # Evaluate on test set if available
    if X_test:
        X_test_vec = vectorizer.transform(X_test)
        y_pred = model.predict(X_test_vec)
        from sklearn.metrics import (
            precision_score,
            recall_score,
            f1_score,
            confusion_matrix,
        )

        precision = precision_score(y_test, y_pred, zero_division=0)
        recall = recall_score(y_test, y_pred, zero_division=0)
        f1 = f1_score(y_test, y_pred, zero_division=0)
        cm = confusion_matrix(y_test, y_pred)
        tn, fp, fn, tp = cm.ravel()
        fpr = fp / (fp + tn) if (fp + tn) > 0 else 0.0

        print(f"Test precision: {precision:.4f}")
        print(f"Test recall:    {recall:.4f}")
        print(f"Test F1:        {f1:.4f}")
        print(f"Confusion matrix: TN={tn} FP={fp} FN={fn} TP={tp}")
        print(f"False positive rate: {fpr:.4f}")
    else:
        precision = recall = f1 = fpr = None
        cm = None

    # Export model to JSON for Kotlin inference
    feature_names = np.array(vectorizer.get_feature_names_out())
    idf = vectorizer.idf_
    vocabulary = vectorizer.vocabulary_

    coef = model.coef_[0]
    intercept = float(model.intercept_[0])
    classes = [int(c) for c in model.classes_]

    export = {
        "version": "1.0",
        "model_type": "tfidf_logistic_regression",
        "classes": classes,
        "intercept": intercept,
        "coefficients": {feature_names[i]: float(coef[i]) for i in range(len(coef))},
        "idf": {feature_names[i]: float(idf[i]) for i in range(len(idf))},
        "vocabulary": vocabulary,
        "metrics": {
            "precision": precision,
            "recall": recall,
            "f1": f1,
            "false_positive_rate": fpr,
            "confusion_matrix": cm.tolist() if cm is not None else None,
        },
        "thresholds": {
            "high_risk": 0.70,
            "medium_risk": 0.40,
        },
    }

    model_path = os.path.join(MODEL_DIR, "scam_model.json")
    with open(model_path, "w", encoding="utf-8") as f:
        json.dump(export, f, indent=2, ensure_ascii=False)

    print(f"Model exported to {model_path}")
    print(f"Vocabulary size: {len(vocabulary)}")
    print(f"Classes: {classes}")
    print(f"Intercept: {intercept:.4f}")


if __name__ == "__main__":
    main()
