# PRISM multimodal evaluation snapshot

**Benchmark:** `prism-synthetic-forensics-v1.1` · **Seed:** `20261224`  
**Training:** 300 per class per modality · **Held-out:** 150 controls + 150 processed samples per modality. Train and test corpora are independently generated from disjoint RNG seeds. Operating thresholds are selected on a training-only validation slice targeting 5% synthetic validation FPR.

These results are strictly from procedurally generated data; they are not estimates of real-world deepfake-detection quality.

## Held-out synthetic metrics

| Modality | Accuracy | Precision | Recall | F1 | FPR | ROC AUC |
|---|---:|---:|---:|---:|---:|---:|
| Image | 66.67% | 90.32% | 37.33% | 52.83% | 4.00% | 0.7571 |
| Video | 99.00% | 98.04% | 100.00% | 99.01% | 2.00% | 1.0000 |
| Audio | 98.00% | 97.37% | 98.67% | 98.01% | 2.67% | 0.9978 |

The image recall is weak and the interface must avoid an authoritative label. The high synthetic video/audio scores describe a narrow generator/transform benchmark only; they do not establish generalization to natural human recordings.

## Group-balance mitigation: before and after

| Modality | Recall gap | FPR gap | Precision gap |
|---|---:|---:|---:|
| Image | 10.12 → 16.37 pp | 7.50 → 7.50 pp | 16.67 → 18.75 pp |
| Video | 0.00 → 0.00 pp | 6.52 → 6.52 pp | 7.32 → 7.32 pp |
| Audio | 15.79 → 2.56 pp | 4.76 → 4.76 pp | 2.86 → 5.00 pp |

This is **not a fairness pass**. Groups are synthetic render palettes, animation styles and generated-TTS-language labels, not human demographic groups. Weighting improved audio recall disparity, worsened the image recall and precision gaps, and did not change video gaps.

## Problem-statement indicators

| Indicator | Status |
|---|---|
| Precision/recall | Measured on held-out synthetic tests; not real-world estimates |
| Bias metrics before/after | Reported by synthetic stress groups; no demographic fairness claim |
| Privacy safeguards | Consent gates, 25 MiB cap, no media-content logs or raw-media retention |
| Explanation | Linear per-feature log-odds contribution; not SHAP/LIME or causal |
| Citizen comprehension score | **Not measured**; protocol is in `services/api/evaluation/COMPREHENSION_STUDY.md` |
| External red-team results | **Not measured**; plan is in `services/api/evaluation/RED_TEAM_PLAN.md` |

Both image classes receive the same benign compression/resizing path to avoid a simple JPEG-label shortcut. Image performance remains low despite that control. Public-web matches are independent leads, not evidence of authenticity or original publication date.
