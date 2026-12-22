# Language robustness notes

The current blind set contains 8 synthetic examples per language (English, Hindi, Hinglish), with four examples from each class per slice. This supports only exploratory language/script robustness checks. Do not call this a fairness pass or infer demographic attributes from text.

Baseline and mitigated model versions must be evaluated on this same untouched holdout. Record model versions, the mitigation applied to training data, and both metric outputs. Never alter per-language thresholds using holdout outcomes. Metrics remain not measured until predictions from the frozen model are provided.
