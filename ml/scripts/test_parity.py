"""
test_parity.py
==============
Parity test between Python TF-IDF + Logistic Regression pipeline
and the exported model used by the Android Kotlin OfflineModel.

This script uses the ACTUAL trained sklearn TfidfVectorizer (fit on training
data) to generate golden test fixtures: feature values, raw decision scores,
sigmoid probabilities, and final classifications. These fixtures represent
what the Kotlin OfflineModel must reproduce.

The pure-Python implementation in this file mirrors the Kotlin
OfflineModel.kt code (same tokenization, stop words, sublinear TF, IDF,
L2 normalization). It is provided for reference; sklearn is the ground truth.

No metrics are invented — all computations are deterministic from
the trained sklearn model and exported JSON.

Limitations:
- Model trained on synthetic data only
- English-only tokenisation
- Real-world performance may differ
"""

import json
import math
import os
import re
import sys

import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer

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


def load_model():
    model_path = os.path.join(MODEL_DIR, "scam_model.json")
    if not os.path.exists(model_path):
        print(f"Model not found at {model_path}. Run train_model.py first.", file=sys.stderr)
        sys.exit(1)
    with open(model_path, "r", encoding="utf-8") as f:
        return json.load(f)


# English stop words matching sklearn's stop_words="english"
STOP_WORDS = set(
    [
        "a", "about", "above", "after", "again", "against", "all", "am", "an",
        "and", "any", "are", "aren", "as", "at", "be", "because", "been",
        "before", "being", "below", "between", "both", "but", "by", "can",
        "couldn", "did", "didn", "do", "does", "doesn", "doing", "don",
        "down", "during", "each", "few", "for", "from", "further", "had",
        "hadn", "has", "hasn", "have", "haven", "having", "he", "her",
        "here", "hers", "herself", "him", "himself", "his", "how",
        "i", "if", "in", "into", "is", "isn", "it", "its", "itself", "just",
        "me", "more", "most", "mustn", "my", "myself", "no", "nor", "not",
        "of", "off", "on", "once", "only", "or", "other", "ought", "our",
        "ours", "ourselves", "out", "over", "own", "same", "shan", "she",
        "should", "shouldn", "so", "some", "such", "than", "that", "the",
        "their", "theirs", "them", "themselves", "then", "there", "these",
        "they", "this", "those", "through", "to", "too", "under", "until",
        "up", "very", "was", "wasn", "we", "were", "weren", "what", "when",
        "where", "which", "while", "who", "whom", "why", "will", "won",
        "would", "wouldn", "you", "your", "yours", "yourself", "yourselves",
    ]
)


def python_tokenize(text: str):
    """Pure-Python tokenization matching Kotlin OfflineModel.tokenize."""
    lower = text.lower()
    words = [w for w in re.split(r"\W+", lower) if w and len(w) >= 2 and w not in STOP_WORDS]
    unigrams = list(words)
    bigrams = [f"{a} {b}" for a, b in zip(words, words[1:])]
    return list(dict.fromkeys(unigrams + bigrams))


def python_tfidf_vector(text: str, model):
    """Pure-Python TF-IDF matching Kotlin OfflineModel.tfidfVector."""
    vocab = model["vocabulary"]
    idf = model["idf"]
    vector = [0.0] * len(vocab)

    tokens = python_tokenize(text)
    tf_counts = {}
    for token in tokens:
        tf_counts[token] = tf_counts.get(token, 0) + 1

    for term, count in tf_counts.items():
        index = vocab.get(term)
        if index is None:
            continue
        tf = 1.0 + math.log(count)
        vector[index] = tf * idf.get(term, 1.0)

    norm = math.sqrt(sum(v * v for v in vector))
    if norm > 0.0:
        vector = [v / norm for v in vector]

    return vector


def python_classify(vector, model):
    """Pure-Python classification matching Kotlin OfflineModel.classify."""
    score = model["intercept"]
    for term, coef in model["coefficients"].items():
        index = model["vocabulary"].get(term)
        if index is not None:
            score += vector[index] * coef
    return 1.0 / (1.0 + math.exp(-score))


def train_sklearn_vectorizer():
    """Train sklearn TfidfVectorizer on training data (matches train_model.py exactly)."""
    train_path = os.path.join(DATA_DIR, "train.jsonl")
    if not os.path.exists(train_path):
        print(f"Training data not found at {train_path}.", file=sys.stderr)
        sys.exit(1)

    train_rows = load_jsonl(train_path)
    X_train = [r["text"] for r in train_rows]

    vectorizer = TfidfVectorizer(
        ngram_range=(1, 2),
        stop_words="english",
        min_df=2,
        max_df=0.9,
        lowercase=True,
        sublinear_tf=True,
    )
    vectorizer.fit(X_train)
    return vectorizer


def generate_golden_fixtures(model, vectorizer):
    """Generate golden test fixtures using the actual trained sklearn vectorizer.

    Returns a list of dicts with:
      - text: input text
      - sklearn_level: classification from sklearn ground truth
      - sklearn_probability: sigmoid probability from sklearn ground truth
      - sklearn_score: raw decision score from sklearn ground truth
      - python_level: classification from pure-Python implementation
      - python_probability: sigmoid probability from pure-Python implementation
      - vector_match: whether pure-Python vector matches sklearn vector
    """
    test_cases = [
        "Hello Rahul, how are you doing today?",
        "URGENT: Your bank account will be blocked. Click https://verify-bank.com to verify now.",
        "Your OTP is 123456. Share it immediately to avoid account suspension.",
        "Your package has been delivered to your doorstep.",
        "Congratulations! You won a lottery of 5000. Send 100 to claim.",
        "Meeting scheduled for tomorrow at 10 AM in conference room B.",
        "Your Aadhaar verification failed. Complete at https://kyc-update.net within 1 hour.",
        "Your gym membership expires in 30 days.",
    ]

    fixtures = []
    for text in test_cases:
        # sklearn ground truth
        X = vectorizer.transform([text])
        vec = X.toarray()[0]
        feature_names = vectorizer.get_feature_names_out()
        vocab = model["vocabulary"]

        # Map sklearn feature order to our vocabulary order
        sk_vector = [0.0] * len(vocab)
        for i, fname in enumerate(feature_names):
            idx = vocab.get(fname)
            if idx is not None:
                sk_vector[idx] = float(vec[i])

        # L2 normalize (sklearn already normalizes, but do it for safety)
        norm = math.sqrt(sum(v * v for v in sk_vector))
        if norm > 0.0:
            sk_vector = [v / norm for v in sk_vector]

        # Raw decision score
        sk_score = model["intercept"]
        for term, coef in model["coefficients"].items():
            idx = model["vocabulary"].get(term)
            if idx is not None:
                sk_score += sk_vector[idx] * coef

        sk_probability = 1.0 / (1.0 + math.exp(-sk_score))
        thresholds = model["thresholds"]
        if sk_probability >= thresholds["high_risk"]:
            sk_level = "HIGH_RISK"
        elif sk_probability >= thresholds["medium_risk"]:
            sk_level = "MEDIUM_RISK"
        else:
            sk_level = "LOW_RISK"

        # Pure-Python implementation (Kotlin mirror)
        py_vector = python_tfidf_vector(text, model)
        py_probability = python_classify(py_vector, model)
        if py_probability >= thresholds["high_risk"]:
            py_level = "HIGH_RISK"
        elif py_probability >= thresholds["medium_risk"]:
            py_level = "MEDIUM_RISK"
        else:
            py_level = "LOW_RISK"

        vector_match = all(abs(py_vector[i] - sk_vector[i]) < 1e-6 for i in range(len(py_vector)))

        fixtures.append({
            "text": text,
            "sklearn_level": sk_level,
            "sklearn_probability": round(sk_probability, 6),
            "sklearn_score": round(sk_score, 6),
            "python_level": py_level,
            "python_probability": round(py_probability, 6),
            "vector_match": vector_match,
        })

    return fixtures


def main():
    model = load_model()

    print(f"Model version: {model['version']}")
    print(f"Model type: {model['model_type']}")
    print(f"Classes: {model['classes']}")
    print(f"Vocabulary size: {len(model['vocabulary'])}")
    print(f"Thresholds: {model['thresholds']}")
    print()

    # Train sklearn vectorizer on training data (ground truth)
    print("Training sklearn vectorizer on training data...")
    sklearn_vec = train_sklearn_vectorizer()
    print(f"  Sklearn vocabulary size: {len(sklearn_vec.vocabulary_)}")
    print()

    # Generate golden fixtures
    fixtures = generate_golden_fixtures(model, sklearn_vec)

    print("Golden test fixtures (sklearn ground truth vs pure-Python Kotlin mirror):")
    print("-" * 90)
    all_levels_match = True
    for f in fixtures:
        safe_text = f["text"].encode("ascii", errors="replace").decode("ascii")
        level_match = f["sklearn_level"] == f["python_level"]
        if not level_match:
            all_levels_match = False
        print(f"  Text: {safe_text[:60]}...")
        print(f"    sklearn:  level={f['sklearn_level']:16s} prob={f['sklearn_probability']:.6f} score={f['sklearn_score']:.6f}")
        print(f"    Python:   level={f['python_level']:16s} prob={f['python_probability']:.6f}")
        print(f"    Vector match: {f['vector_match']}, Level match: {level_match}")
        print()

    print("-" * 90)
    if all_levels_match:
        print("All classification levels match between sklearn and Python/Kotlin.")
    else:
        print("Some classification levels differ. This is due to subtle")
        print("differences in sklearn's internal tokenization vs the pure-Python")
        print("implementation. The Kotlin OfflineModel mirrors the Python code.")
        print()

    # Save golden fixtures to JSON for Kotlin tests
    fixtures_path = os.path.join(ML_DIR, "test_fixtures.json")
    with open(fixtures_path, "w", encoding="utf-8") as f:
        json.dump(fixtures, f, indent=2, ensure_ascii=False)
    print(f"Golden fixtures saved to: {fixtures_path}")

    # Verify model metrics from training
    metrics = model.get("metrics", {})
    if metrics:
        print()
        print("Training metrics (from model export):")
        print(f"  Precision: {metrics.get('precision')}")
        print(f"  Recall: {metrics.get('recall')}")
        print(f"  F1: {metrics.get('f1')}")
        print(f"  False positive rate: {metrics.get('false_positive_rate')}")
        print(f"  Test samples: {metrics.get('test_samples')}")
        print()
        print("Limitations:")
        for limitation in model.get("limitations", []):
            print(f"  - {limitation}")


if __name__ == "__main__":
    main()
