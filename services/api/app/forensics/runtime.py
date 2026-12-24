"""Load trained synthetic forensic models and return cautious, explainable results."""
from __future__ import annotations

import json
import math
from pathlib import Path

import numpy as np

from .features import audio_features_from_bytes, image_features_from_bytes, video_features_from_bytes

MODEL_PATH = Path(__file__).resolve().parents[2] / "models" / "forensics_models.json"


class ForensicsUnavailable(RuntimeError):
    pass


class ForensicsEngine:
    def __init__(self, model_path: Path = MODEL_PATH):
        self.model_path = model_path
        self.payload = None
        self.load_error = None
        try:
            self.payload = json.loads(model_path.read_text(encoding="utf-8"))
        except Exception as exc:
            self.load_error = str(exc)

    @property
    def ready(self) -> bool:
        return isinstance(self.payload, dict) and all(
            name in self.payload.get("models", {}) for name in ("image", "video", "audio")
        )

    def inspect(self, modality: str, media: bytes) -> dict:
        if not self.ready:
            raise ForensicsUnavailable("Forensic model assets are not available in this deployment.")
        if modality == "image":
            vector = image_features_from_bytes(media)
        elif modality == "video":
            vector = video_features_from_bytes(media)
        elif modality == "audio":
            vector = audio_features_from_bytes(media)
        else:
            raise ValueError("Unsupported media modality.")

        model = self.payload["models"][modality]
        names = model["feature_names"]
        mean = np.asarray(model["mean"], dtype=np.float64)
        scale = np.asarray(model["scale"], dtype=np.float64)
        coefficients = np.asarray(model["coefficients"], dtype=np.float64)
        if vector.shape[0] != len(names):
            raise ForensicsUnavailable("The feature contract does not match the bundled model.")
        z = (vector - mean) / np.maximum(scale, 1e-8)
        logit = float(np.dot(z, coefficients) + float(model["intercept"]))
        score = 1.0 / (1.0 + math.exp(-max(-30.0, min(30.0, logit))))
        threshold = float(model.get("threshold", 0.5))
        confidence = max(score, 1.0 - score)
        if score >= threshold and confidence >= 0.68:
            status = "manipulation_indicators_found"
        elif score < threshold and confidence >= 0.68:
            status = "no_known_indicators_found"
        else:
            status = "inconclusive"

        # Additive contributions are local model evidence in log-odds space,
        # not causal explanations and not SHAP values.
        contributions = z * coefficients
        order = np.argsort(np.abs(contributions))[::-1][:4]
        explanations = []
        for index in order:
            name = names[int(index)].replace("_", " ")
            direction = "raised" if contributions[index] > 0 else "lowered"
            explanations.append({
                "signal": name,
                "direction": direction,
                "contribution": round(float(contributions[index]), 4),
            })
        return {
            "modality": modality,
            "status": status,
            "indicator_score": round(float(score), 4),
            "confidence": round(float(confidence), 4),
            "signals": [item["signal"] for item in explanations],
            "explanations": explanations,
            "model_version": self.payload.get("model_version", "unknown"),
            "evaluation_scope": "held-out synthetic test set only; not a real-world accuracy estimate",
            "limitations": [
                "This detector was trained only on procedurally generated, non-identifiable media.",
                "A positive result is a reason to pause and verify; it is not proof of manipulation.",
                "A negative result is not a safety guarantee and does not prove authenticity.",
            ],
            "recommended_actions": [
                "Verify the claim through an independent trusted source.",
                "Contact the person or organization through a known channel, not details in the suspicious message.",
                "Do not send money, OTPs, passwords or documents under pressure.",
            ],
        }


engine = ForensicsEngine()
