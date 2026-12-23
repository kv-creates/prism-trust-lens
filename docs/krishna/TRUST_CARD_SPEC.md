# Trust Card Specification

## Purpose

The Trust Card should explain what PRISM actually assessed, what it did not assess, why the output was produced and what the user can safely do next.

## Current proof-of-concept semantics

### Scam / manipulation risk

The offline English TF-IDF + Logistic Regression model returns:
- HIGH_RISK
- MEDIUM_RISK
- LOW_RISK
- UNVERIFIED

These are scam-signal categories, not factual truth labels. LOW_RISK does not mean safe or verified. MEDIUM_RISK does not mean a claim is contradicted.

### Other dimensions

Until their respective engines are integrated, the card must show:
- Media authenticity: NOT_ASSESSED.
- Claim credibility: NOT_CHECKED.
- Media provenance: NOT_CHECKED.

OCR of an image extracts text; it does not authenticate the image.

## Required result content

1. Overall state.
2. Scam-risk level and explainable model indicators.
3. Media authenticity status and explanation.
4. Claim credibility status and explanation.
5. Provenance status and explanation, including “missing credentials do not prove fakery.”
6. Plain-language evidence summary.
7. Recommended next steps.
8. Clear limitations and uncertainty.

## Visual rules

- Dark navy/graphite surface and cyan accent.
- Clear hierarchy, generous spacing and rounded evidence panels.
- Use colour alongside text labels, never as the only indicator.
- No fake/real percentage or uncalibrated probability.
- No unsupported accuracy badge.
- Recommended actions are guidance, not evidence.

## Future extension

When a trusted-source or media-forensics engine is added, display its result only when supporting evidence and evaluation exist. Keep evidence publisher, URL, date, retrieval timestamp and excerpt inspectable.
