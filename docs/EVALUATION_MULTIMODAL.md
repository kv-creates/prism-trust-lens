# Archived evaluation: synthetic-only prototype baseline

<badge>Legacy baseline — not the active production detector</badge>

This file documents the previous procedural image/video/audio feature model used before PRISM switched to pretrained open-weight image and temporal video models. These metrics are retained for traceability only. They do not describe Imager-1-Pro, GPTTrace v8, Sightengine, or the current API scan path.

**Benchmark:** `prism-synthetic-forensics-v1.1` · **Seed:** `20261224`  
**Training:** 300 per class per modality · **Held-out:** 150 controls + 150 processed samples per modality.

These results are strictly from procedurally generated data. They are not estimates of real-world deepfake-detection quality.

| Legacy modality | Accuracy | Precision | Recall | F1 | FPR | ROC AUC |
|---|---:|---:|---:|---:|---:|---:|
| Image | 66.67% | 90.32% | 37.33% | 52.83% | 4.00% | 0.7571 |
| Video | 99.00% | 98.04% | 100.00% | 99.01% | 2.00% | 1.0000 |
| Audio | 98.00% | 97.37% | 98.67% | 98.01% | 2.67% | 0.9978 |

The image recall is weak. The high video/audio metrics represent only a narrow synthetic generator/transform benchmark and do not generalize to real human recordings. The old synthetic classifier and training assets were removed from the active API.

See `docs/MODEL_CARD_MULTIMODAL.md` for the current active model scope, upstream benchmarks, data provenance and known limitations.