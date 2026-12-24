# Archived synthetic evaluation — previous prototype

**Status:** historical record only. This does not describe the current Android ONNX models or their performance.

This file records the procedural synthetic image/video/audio baseline from an earlier prototype. Those models and data paths are not part of the current Android app. The values below were produced on a narrow synthetic benchmark and must not be interpreted as real-world performance.

**Benchmark:** prism-synthetic-forensics-v1.1 · **Seed:** 20261224  
**Training:** 300 per class per modality · **Held-out:** 150 controls + 150 processed samples per modality.

| Legacy modality | Accuracy | Precision | Recall | F1 | FPR | ROC AUC |
|---|---:|---:|---:|---:|---:|---:|
| Image | 66.67% | 90.32% | 37.33% | 52.83% | 4.00% | 0.7571 |
| Video | 99.00% | 98.04% | 100.00% | 99.01% | 2.00% | 1.0000 |
| Audio | 98.00% | 97.37% | 98.67% | 98.01% | 2.67% | 0.9978 |

The image recall was weak. The high video/audio metrics apply only to the narrow synthetic generator/transform benchmark and do not generalise to real human recordings. These results are not measurements for Detectra v3, Deep-Fake Detector v2, or the current Android scan.

For the current Android models, read [MODEL_CARD_ON_DEVICE.md](MODEL_CARD_ON_DEVICE.md). For the separate retained API research prototype, read [MODEL_CARD_MULTIMODAL.md](MODEL_CARD_MULTIMODAL.md). Neither document should be read as independent PRISM benchmark evidence.
