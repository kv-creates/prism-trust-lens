"""
export_model.py
================
Placeholder: train_model.py already exports scam_model.json.
This script re-exports or validates the model JSON for use by Android assets.
"""

import json
import os
import sys

SCRIPT_DIR = os.path.dirname(__file__)
ML_DIR = os.path.join(SCRIPT_DIR, "..")
MODEL_DIR = os.path.join(ML_DIR, "models")
ASSET_DEST = os.path.join(ML_DIR, "..", "apps", "android", "PRISMQuickLens", "app", "src", "main", "assets", "scam_model.json")


def main():
    model_path = os.path.join(MODEL_DIR, "scam_model.json")
    if not os.path.exists(model_path):
        print(f"Model not found at {model_path}. Run train_model.py first.", file=sys.stderr)
        sys.exit(1)

    with open(model_path, "r", encoding="utf-8") as f:
        model_data = json.load(f)

    # Validate required keys
    required = ["version", "model_type", "classes", "intercept", "coefficients", "idf", "vocabulary", "thresholds"]
    missing = [k for k in required if k not in model_data]
    if missing:
        print(f"Model missing keys: {missing}", file=sys.stderr)
        sys.exit(1)

    # Copy to Android assets if directory exists
    if os.path.exists(os.path.dirname(ASSET_DEST)):
        os.makedirs(os.path.dirname(ASSET_DEST), exist_ok=True)
        with open(ASSET_DEST, "w", encoding="utf-8") as f:
            json.dump(model_data, f, indent=2, ensure_ascii=False)
        print(f"Model copied to Android assets: {ASSET_DEST}")
    else:
        print(f"Android assets directory not found at {os.path.dirname(ASSET_DEST)}")
        print(f"Model is at: {model_path}")

    print(f"Model version: {model_data['version']}")
    print(f"Vocabulary size: {len(model_data['vocabulary'])}")
    print(f"Classes: {model_data['classes']}")
    print(f"Thresholds: {model_data['thresholds']}")


if __name__ == "__main__":
    main()
