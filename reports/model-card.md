# PRISM model card — Offline scam/manipulation signal model

**Model:** TF-IDF + Logistic Regression  
**Version:** 1.0  
**Input:** English text  
**Output:** scam/manipulation risk signal, not a factual truth verdict.

## Intended use

A preliminary on-device warning signal for user-selected English text that may
contain urgency, impersonation, credential theft or payment-pressure patterns.
The result is an assistive cue, not a determination that a sender is malicious.

## Not intended for

- Proving that a message, image, video or audio recording is true or false.
- Detecting deepfakes or media manipulation.
- Verifying factual claims or official announcements.
- Making financial, legal or emergency decisions.
- Making decisions about people, accounts or organisations.

## Training and evaluation data

The checked-in pipeline uses synthetic examples. The exported model metadata
reports a held-out test set of 68 synthetic samples.

| Metric | Reported synthetic test result |
|---|---:|
| Precision | 0.8600 |
| Recall | 0.8958 |
| F1 | 0.8776 |
| False-positive rate | 0.3500 |
| Test samples | 68 |

These figures are not real-world performance estimates. The false-positive rate
is material and reinforces the need for a cautious UNVERIFIED state and human
verification. No Hindi or Marathi performance has been measured.

## Known limitations

- English-only tokenisation and stop-word handling.
- Small synthetic dataset; limited coverage of real-world scam variation.
- Potential domain, spelling, transliteration and code-switching failures.
- A model score is not calibrated evidence of intent or truth.
- Image OCR extracts text only; OCR does not authenticate the image.
- No media-forensics, provenance or claim-verification model is connected.

## Ethical considerations and mitigations

- Show the assessed dimension separately from unassessed dimensions.
- Do not label a person as a criminal or assert intent.
- Explain risk indicators in plain language.
- Keep offline inference on-device.
- Do not auto-upload raw content.
- Make uncertainty and model limitations visible.

## Release gates

Before production use: collect appropriately licensed and consented datasets;
create independent train/validation/test splits; evaluate precision, recall,
FPR and calibration by language and content source; run red-team testing; audit
false positives; publish dataset documentation and model version hashes.
