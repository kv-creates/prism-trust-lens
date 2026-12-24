# Model card — PRISM synthetic-media forensic screen

**Version:** 1.1.0 · **Model:** standardized logistic regression over handcrafted feature vectors.

## Intended use
Educational prototype screening for manipulation-like artifacts in user-selected images, short videos and generated speech audio. Results are warning signals, not authenticity verdicts.

## Excluded uses
Identity or speaker recognition; definitive real/fake decisions; law enforcement or other high-impact decisions; continuous surveillance; non-consensual media analysis.

## Training data
Procedurally generated illustrated avatars, generated animation, eSpeak/eSpeak NG TTS speech or procedural signals, and synthetic local edits/transforms only. No real personal data or external real-media datasets are used. Train/test corpora are independent and use disjoint seeds.

## Test performance
See `EVALUATION_MULTIMODAL.md` for precision, recall, FPR, AUC and subgroup gaps. Image recall is only 37.33% on the held-out synthetic set. Video/audio results are extremely high on narrow synthetic tasks but do not generalize automatically to natural recordings.

## Explainability
Per-feature standardized log-odds contributions from the linear model. This is neither SHAP nor LIME and is not causal.

## Known failure cases
Natural photos, unknown generators, unseen codecs, heavy compression, benign editing, audio noise/music, languages/voices outside the synthetic TTS set, lip-sync mismatch, and content whose provenance or factual claims are false even without media manipulation. Video samples sparse keyframes only. Audio screening cannot prove voice cloning.

## Governance
No demographic fairness claim. Synthetic subgroup gaps before/after weighting are published; several gaps worsened. Citizen comprehension and external red-team results have not been measured.
