# PRISM API prototype — model card draft

**Scope:** separate backend research under services/api/. This document does not describe, or make capability claims about, the current Android APK.

## System

The prototype API accepts selected text and media requests. It can preserve client-provided local text-risk signals, retrieve published claim-review references, and orchestrate optional media/provenance/search adapters when the corresponding providers or model files are configured. The service is not integrated into the current Android application and is not represented as a production deployment.

## Intended use

Exploratory decision support for a person reviewing selected content. It is not a fraud determination, legal advice, a universal fact-checker, or a general truth engine. No provider result or model score should be treated as proof of authenticity or intent.

## Data and evaluation

The checked-in text evaluation fixture is synthetic and contains 30 messages across English, Hindi, and Hinglish (10 per language, with 5 scam and 5 benign examples per slice). It is a small, exploratory feasibility holdout with balanced class counts, not representative population data.

Model performance is not measured because frozen model predictions have not been supplied. No accuracy, precision, recall, F1, false-positive rate, or fairness result is claimed for this holdout. The evaluator supports single-model reports and paired baseline-vs-mitigated comparisons, but requires one frozen prediction per case.

## Limitations

- Published fact-check coverage is incomplete. No match means no matching published review was returned, not that the claim is true.
- Publisher rating language is shown as supplied and is not converted to a universal label.
- Media-forensics adapters and optional providers are documented separately in [MODEL_CARD_MULTIMODAL.md](../docs/MODEL_CARD_MULTIMODAL.md). They are not part of the Android offline runtime.
- PII redaction is best-effort and cannot guarantee removal of every identifier.
- Language coverage and sample counts are too small for broad conclusions.
- No volunteer explanation-comprehension study has been run; this outcome is not measured.

## Privacy

The API does not retain submitted text by design and avoids logging raw text or credentials. When online fact-check lookup is requested and configured, a redacted query is sent to Google Fact Check Tools. Media routes require explicit consent fields; depending on the selected route and server configuration, media may be forwarded to a configured third-party provider. Review the API route implementation, provider terms, and [privacy checklist](privacy/privacy_checklist.md) before any deployment.

## Human action

Users should verify urgent requests through a trusted independent channel and avoid sharing credentials, one-time passwords, identity documents, or money under pressure.
