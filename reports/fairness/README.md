# Fairness and red-team evaluation protocol

## Current status

**No fairness result is claimed.** The current Android classifier is English-only
and its available test split is synthetic. Hindi and Marathi are not supported
by measured model performance. Do not fill this report with estimated numbers.

## Evaluation slices

When suitable consented or openly licensed data is available, evaluate separately:

- English, Hindi (Devanagari), Marathi (Devanagari).
- Code-switched and transliterated messages.
- SMS-like short messages, long forwarded messages, screenshots after OCR.
- Benign urgent messages (false-positive stress set).
- Scam families: impersonation, OTP theft, KYC/account suspension, payment
  pressure, prize/lottery, remote-access requests and malicious links.

## Metrics

Report per slice: sample count, precision, recall, F1, false-positive rate,
false-negative rate, confusion matrix, confidence intervals and calibration.
Do not compare slices with materially different label definitions or sample
composition without explaining the limitation.

## Red-team cases

1. Benign messages containing words such as urgent, verify or account.
2. Scams with no common keywords, misspellings or obfuscated URLs.
3. Hindi/Marathi transliteration and mixed-language messages.
4. Legitimate government/financial notices impersonated by lookalike domains.
5. Prompt-injection text embedded in content being analysed.
6. Claims with outdated or conflicting sources.
7. Screenshot OCR corruption and missing context.
8. Adversarial examples designed to trigger a false safe result.

## Acceptance criteria before claiming fairness

- Publish dataset source, license, collection and annotation procedure.
- Freeze test data before model tuning.
- Set minimum sample thresholds for each language slice.
- Report all slices, including poor-performing ones.
- Conduct human review of high-impact false positives and false negatives.
- Document mitigation and re-test after every model change.

## Results table (intentionally blank)

| Slice | N | Precision | Recall | F1 | FPR | Notes |
|---|---:|---:|---:|---:|---:|---|
| English | — | — | — | — | — | Synthetic-only baseline; not a fairness result |
| Hindi | — | — | — | — | — | Not evaluated |
| Marathi | — | — | — | — | — | Not evaluated |
| Code-switched | — | — | — | — | — | Not evaluated |
