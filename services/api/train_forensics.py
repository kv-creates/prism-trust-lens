"""Reproducible synthetic-only multimodal training and fairness evaluation.

Example: python train_forensics.py --train-per-class 400 --test-per-class 200 --seed 20261224
All train/test samples are independently generated from disjoint RNG seeds.
"""
from __future__ import annotations

import argparse
import json
import sys
from datetime import datetime, timezone
from pathlib import Path

import numpy as np
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import accuracy_score, confusion_matrix, f1_score, precision_score, recall_score, roc_auc_score
from sklearn.preprocessing import StandardScaler

ROOT = Path(__file__).resolve().parent
sys.path.insert(0, str(ROOT))
from app.forensics.features import (  # noqa: E402
    AUDIO_FEATURES, IMAGE_FEATURES, VIDEO_FEATURES,
    audio_features_from_samples, image_features_from_rgb, video_features_from_frames,
)
from training.synthetic_data import (  # noqa: E402
    make_avatar, make_speech_like_audio, make_video_frames, manipulate_avatar, postprocess_avatar,
)


def build_dataset(modality: str, count_per_class: int, seed: int):
    rng = np.random.default_rng(seed)
    xs, ys, groups = [], [], []
    for label in (0, 1):
        for _ in range(count_per_class):
            if modality == "image":
                group = int(rng.integers(0, 4))
                image = make_avatar(rng, group)
                if label:
                    image = manipulate_avatar(image, rng)
                image = postprocess_avatar(image, rng)
                features = image_features_from_rgb(np.asarray(image))
                group_name = f"render_palette_{group + 1}"
            elif modality == "video":
                group = int(rng.integers(0, 4))
                frames = make_video_frames(rng, bool(label), group)
                features = video_features_from_frames(frames)
                group_name = f"animation_style_{group + 1}"
            elif modality == "audio":
                signal, sample_rate, language_group = make_speech_like_audio(rng, manipulated=bool(label))
                features = audio_features_from_samples(signal, sample_rate)
                group_name = f"synthetic_tts_language_{language_group}"
            else:
                raise ValueError(f"Unknown modality: {modality}")
            xs.append(features)
            ys.append(label)
            groups.append(group_name)
    return np.asarray(xs, dtype=np.float64), np.asarray(ys, dtype=np.int64), np.asarray(groups)


def metrics(y_true, y_prob, threshold=0.5):
    y_pred = (y_prob >= threshold).astype(int)
    tn, fp, fn, tp = confusion_matrix(y_true, y_pred, labels=[0, 1]).ravel()
    return {
        "n": int(len(y_true)),
        "accuracy": round(float(accuracy_score(y_true, y_pred)), 4),
        "precision": round(float(precision_score(y_true, y_pred, zero_division=0)), 4),
        "recall": round(float(recall_score(y_true, y_pred, zero_division=0)), 4),
        "f1": round(float(f1_score(y_true, y_pred, zero_division=0)), 4),
        "false_positive_rate": round(float(fp / max(1, fp + tn)), 4),
        "true_negative": int(tn), "false_positive": int(fp),
        "false_negative": int(fn), "true_positive": int(tp),
        "roc_auc": round(float(roc_auc_score(y_true, y_prob)), 4) if len(np.unique(y_true)) == 2 else None,
    }


def select_threshold_for_fpr(y_true, probabilities, target_fpr=0.05):
    """Choose the highest-recall threshold meeting an inner-validation FPR target."""
    negatives = probabilities[np.asarray(y_true) == 0]
    if len(negatives) == 0:
        return 0.5
    candidates = np.unique(np.concatenate(([0.0, 1.0], probabilities)))
    best_threshold = 1.0
    best_recall = -1.0
    for threshold in candidates:
        predicted = probabilities >= threshold
        fpr = float(np.mean(predicted[np.asarray(y_true) == 0]))
        recall = float(np.mean(predicted[np.asarray(y_true) == 1])) if np.any(np.asarray(y_true) == 1) else 0.0
        if fpr <= target_fpr + 1e-12 and recall >= best_recall:
            best_threshold = float(threshold)
            best_recall = recall
    return best_threshold


def group_metrics(y_true, y_prob, groups, threshold=0.5):
    out = {}
    for group in sorted(set(groups.tolist())):
        mask = groups == group
        if int(mask.sum()) < 10:
            continue
        out[group] = metrics(y_true[mask], y_prob[mask], threshold)
    recalls = [v["recall"] for v in out.values()]
    fprs = [v["false_positive_rate"] for v in out.values()]
    precisions = [v["precision"] for v in out.values()]
    return {
        "groups": out,
        "recall_gap": round(max(recalls) - min(recalls), 4) if recalls else None,
        "false_positive_rate_gap": round(max(fprs) - min(fprs), 4) if fprs else None,
        "precision_gap": round(max(precisions) - min(precisions), 4) if precisions else None,
    }


def fit_one(modality: str, features: list[str], train_per_class: int, test_per_class: int, seed: int):
    # A distinct seed generates the test corpus: no near-duplicate train/test samples.
    x_train, y_train, g_train = build_dataset(modality, train_per_class, seed)
    x_test, y_test, g_test = build_dataset(modality, test_per_class, seed + 1_000_003)

    # Reserve an inner validation slice solely for operating-threshold selection.
    # The final held-out corpus remains untouched until the last evaluation.
    from sklearn.model_selection import train_test_split
    all_train_indices = np.arange(len(y_train))
    fit_idx, val_idx = train_test_split(
        all_train_indices, test_size=0.2, random_state=seed, stratify=y_train
    )
    inner_scaler = StandardScaler().fit(x_train[fit_idx])
    z_fit = inner_scaler.transform(x_train[fit_idx])
    z_val = inner_scaler.transform(x_train[val_idx])
    inner_baseline = LogisticRegression(max_iter=2000, class_weight="balanced", C=0.8, random_state=seed)
    inner_baseline.fit(z_fit, y_train[fit_idx])
    base_val_prob = inner_baseline.predict_proba(z_val)[:, 1]

    inner_groups = g_train[fit_idx]
    inner_weights = np.ones(len(fit_idx), dtype=np.float64)
    unique_groups = sorted(set(inner_groups.tolist()))
    for label in (0, 1):
        label_mask = y_train[fit_idx] == label
        label_total = int(label_mask.sum())
        for group in unique_groups:
            group_mask = label_mask & (inner_groups == group)
            count = int(group_mask.sum())
            if count:
                inner_weights[group_mask] = label_total / (len(unique_groups) * count)
    inner_mitigated = LogisticRegression(max_iter=2000, C=0.8, random_state=seed)
    inner_mitigated.fit(z_fit, y_train[fit_idx], sample_weight=inner_weights)
    mitigated_val_prob = inner_mitigated.predict_proba(z_val)[:, 1]

    baseline_threshold = select_threshold_for_fpr(y_train[val_idx], base_val_prob, target_fpr=0.05)
    mitigated_threshold = select_threshold_for_fpr(y_train[val_idx], mitigated_val_prob, target_fpr=0.05)

    scaler = StandardScaler().fit(x_train)
    z_train = scaler.transform(x_train)
    z_test = scaler.transform(x_test)
    baseline = LogisticRegression(max_iter=2000, class_weight="balanced", C=0.8, random_state=seed)
    baseline.fit(z_train, y_train)
    base_prob = baseline.predict_proba(z_test)[:, 1]

    sample_weights = np.ones(len(y_train), dtype=np.float64)
    unique_groups = sorted(set(g_train.tolist()))
    for label in (0, 1):
        label_mask = y_train == label
        label_total = int(label_mask.sum())
        for group in unique_groups:
            group_mask = label_mask & (g_train == group)
            count = int(group_mask.sum())
            if count:
                sample_weights[group_mask] = label_total / (len(unique_groups) * count)
    mitigated = LogisticRegression(max_iter=2000, C=0.8, random_state=seed)
    mitigated.fit(z_train, y_train, sample_weight=sample_weights)
    probabilities = mitigated.predict_proba(z_test)[:, 1]

    base_report = metrics(y_test, base_prob, baseline_threshold)
    final_report = metrics(y_test, probabilities, mitigated_threshold)
    fairness_before = group_metrics(y_test, base_prob, g_test, baseline_threshold)
    fairness_after = group_metrics(y_test, probabilities, g_test, mitigated_threshold)

    model = {
        "feature_names": features,
        "mean": scaler.mean_.tolist(),
        "scale": scaler.scale_.tolist(),
        "coefficients": mitigated.coef_[0].tolist(),
        "intercept": float(mitigated.intercept_[0]),
        "threshold": mitigated_threshold,
        "positive_label": "synthetic_manipulation_indicators",
        "negative_label": "synthetic_unmodified_control",
    }
    report = {
        "train_samples": int(len(y_train)),
        "test_samples": int(len(y_test)),
        "threshold_selection": {
            "validation_false_positive_target": 0.05,
            "baseline_threshold": round(float(baseline_threshold), 6),
            "mitigated_threshold": round(float(mitigated_threshold), 6),
            "note": "Thresholds selected on a training-only validation slice; held-out test set was not used for tuning.",
        },
        "test_metrics_before_mitigation": base_report,
        "test_metrics_after_mitigation": final_report,
        "fairness_before_mitigation": fairness_before,
        "fairness_after_mitigation": fairness_after,
        "group_attribute": "synthetic rendering palette, animation style or generated TTS language label; not a human demographic label",
    }
    return model, report


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--train-per-class", type=int, default=400)
    parser.add_argument("--test-per-class", type=int, default=200)
    parser.add_argument("--seed", type=int, default=20261224)
    args = parser.parse_args()
    if args.train_per_class < 100 or args.test_per_class < 50:
        raise SystemExit("Use at least 100 train and 50 held-out samples per class.")

    models, report = {}, {}
    definitions = {"image": IMAGE_FEATURES, "video": VIDEO_FEATURES, "audio": AUDIO_FEATURES}
    for offset, (modality, feature_names) in enumerate(definitions.items()):
        model, metrics_report = fit_one(
            modality, feature_names, args.train_per_class, args.test_per_class, args.seed + offset
        )
        models[modality] = model
        report[modality] = metrics_report
        print(f"{modality}: {metrics_report['test_metrics_after_mitigation']}", flush=True)

    output_dir = ROOT / "models"
    output_dir.mkdir(parents=True, exist_ok=True)
    model_payload = {
        "model_version": "prism-synthetic-forensics-v1.1",
        "trained_at_utc": datetime.now(timezone.utc).isoformat(),
        "seed": args.seed,
        "train_samples_per_class_per_modality": args.train_per_class,
        "held_out_samples_per_class_per_modality": args.test_per_class,
        "split_method": "independently generated train and held-out corpora using disjoint random seeds",
        "data_policy": "synthetic-only; no real persons, faces, voices, recordings, identities or user uploads",
        "models": models,
        "evaluation": report,
    }
    (output_dir / "forensics_models.json").write_text(json.dumps(model_payload, indent=2), encoding="utf-8")

    card = {
        "model_name": "PRISM synthetic-media forensic signal screen",
        "version": "1.1.0",
        "intended_use": "Educational prototype screening for manipulation-like artifacts in user-selected images, short videos and generated speech audio.",
        "not_intended_use": [
            "identity recognition or voice identification", "proof that media is real or fake",
            "law-enforcement, employment, credit, healthcare or other consequential decisions",
            "continuous surveillance or analysis of non-consensual recordings",
        ],
        "training_data": {
            "source": "procedural synthetic generator committed in training/synthetic_data.py",
            "image_data": "non-identifiable illustrated avatars with local synthetic compositing and warp edits; both classes share the same compression/resizing pipeline",
            "video_data": "generated animated avatar sequences with local temporal inconsistencies; both classes share the same benign delivery pipeline",
            "audio_data": "machine-generated eSpeak/eSpeak NG TTS utterances where available, otherwise procedural speech-like waveforms; manipulated class uses synthetic-to-synthetic pitch, spectral, splice and codec-like transforms",
            "real_personal_data": False,
            "open_dataset_ingestion": False,
            "split": "disjoint training and held-out corpora generated independently from different random seeds; threshold is selected on a training-only validation slice",
            "provenance": "generator and seeds are committed; no source recordings, user uploads, faces or voice identities are used",
        },
        "labels": {
            "0": "synthetic unmodified control sample after benign delivery transforms",
            "1": "synthetic sample with simulated manipulation/processing artifacts",
            "warning": "These labels do not represent genuine human media versus real-world deepfakes or voice clones.",
        },
        "evaluation": report,
        "explainability": "Per-feature additive log-odds contributions from the standardized linear model; this is a transparent model decomposition, not SHAP/LIME and not a causal explanation.",
        "fairness": "Reports recall, precision and false-positive-rate gaps by synthetic rendering, animation and generated TTS-language groups before and after group-balanced sample weighting. These are engineering stress groups, not protected demographic groups. Mitigation is not presumed to improve every metric. Threshold is chosen on a training-only validation slice to target 5% synthetic validation FPR.",
        "privacy": "The API processes only user-selected media after explicit consent, caps uploads, does not retain uploads or log content, and deletes temporary video files after inspection. Optional visual web matching forwards media to the configured Google Cloud Vision provider only after separate user consent.",
        "known_limits": [
            "Not trained on natural human recordings or real people's likenesses by design.",
            "Does not identify a speaker or establish whether a voice is cloned; it screens for artifacts from transformations applied to generated speech.",
            "Does not establish media source, consent, provenance, intent or factual accuracy.",
            "May fail on unseen generators, editing tools, codecs, languages, screen recordings, compression and benign post-processing.",
            "Synthetic validation precision/recall is not a real-world performance estimate.",
            "Image model is tested on illustrated avatars and is not validated on natural photographs.",
            "Video model samples eight frames from at most the first 30 seconds and does not test audio-video lip synchronization.",
            "Audio model is tested on generated speech only; music, background noise, short clips and unfamiliar codecs are out of scope.",
            "External visual matches are candidates for human review, not proof that two items share a source or that either is authentic.",
        ],
        "release_gate": "Do not describe this model as a production deepfake detector until it is independently evaluated on a legally licensed, consented, representative benchmark and user-comprehension testing is completed.",
    }
    (output_dir / "forensics_model_card.json").write_text(json.dumps(card, indent=2), encoding="utf-8")
    print(f"Wrote {output_dir / 'forensics_models.json'}", flush=True)


if __name__ == "__main__":
    main()
