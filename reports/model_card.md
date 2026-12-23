# PRISM QuickLens model card draft

## System

PRISM QuickLens is an Android-first proof of concept. The backend returns client-provided local risk signals and can add references to published fact-check articles. This service does not itself provide a validated scam classifier.

## Intended use

Decision support for a user reviewing selected text. It is not a fraud determination, a source of legal advice, or a general truth engine.

## Data and evaluation

The backend evaluation fixture is synthetic and contains 30 messages across English, Hindi, and Hinglish (10 per language, with 5 scam and 5 benign examples per slice). It is a small, exploratory feasibility holdout with balanced class counts, not representative population data. Model performance is not measured because frozen model predictions have not been supplied. No metrics are claimed. The evaluator supports single-model reports and paired baseline-vs-mitigated (v1/v2) comparison on this same holdout, with `mitigated - baseline` metric deltas, but running it requires real frozen prediction files.

## Limitations

Fact-check coverage is incomplete. No match means no matching published fact-check was returned, not that a claim is true. Publisher rating language is shown as supplied and is not converted to a universal label. The backend does not assess image/audio/video authenticity. PII redaction is best-effort. Language coverage and sample counts are too small for broad conclusions.

## Explanation comprehension

No volunteer explanation-comprehension check has been run. Whether testers can identify why PRISM warned and choose the safe next step is **not measured**; no score is reported and no test is implied to have taken place.

## Privacy

The service does not retain submitted text and avoids logging text or credentials. It sends a redacted query to Google Fact Check Tools when online mode is requested and a key is configured. Remote deployment requires HTTPS and operational review.

## Human action

Users should verify urgent requests using a trusted independent channel and avoid sharing credentials or paying under pressure.
