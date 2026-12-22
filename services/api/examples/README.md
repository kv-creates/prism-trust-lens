# Illustrative `POST /v1/analyze` examples

These JSON files are **illustrative synthetic fixtures for integration/mocking only**. They are not live Google Fact Check Tools results, not verified claims, and not a jointly frozen API contract. Krishna owns drafting `contracts/analysis-response.schema.json`; both owners must confirm the shared contract before Android integration.

Each file pairs an `AnalyzeRequest`-shaped `request` with an `AnalyzeResponse`-shaped `response`:

- `matched.json` — published review references found; the publisher rating text is shown verbatim, not mapped to a PRISM truth label.
- `no_match.json` — no matching published fact-check found; explicitly not a truth verdict.
- `unavailable.json` — provider/configuration failure; local client risk result and signals are preserved.

All message text, publishers, ratings, and scan IDs are invented. Source links use the reserved `example.org` domain (RFC 2606) and are not fetchable fact-check articles. No real personal data or credentials appear in these fixtures. `services/api/tests/test_examples.py` parses and validates every request and response against the current Pydantic models and checks equivalence with `POST /v1/analyze` using an in-memory provider mock (no live network calls).
