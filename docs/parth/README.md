# Paarth / Parth workstream — backend and responsible-AI evaluation

This folder records the backend workstream and its current status for
HackNova'27 TrustAI PS 4.3.

## Ownership

- FastAPI service and API integration.
- Trusted-source evidence-provider design and claim retrieval.
- Claim verification: supported, contradicted, misleading or unverifiable.
- Fairness evaluation across language slices once valid datasets exist.
- Red-team cases for scams, prompt injection, source spoofing and ambiguous claims.
- Model card, system card and evidence provenance documentation.

## Current repository status

The FastAPI service in services/api is a working API scaffold with health and
verification routes plus tests. It intentionally returns UNVERIFIED because
no trusted-source provider has been connected. There is no evidence retrieval,
claim verdict, multilingual backend model or fairness result to claim yet.

## Integration sequence

1. Preserve the shared schema in docs/API_CONTRACT.md.
2. Add a trusted-source provider behind an interface; do not scrape arbitrary
   URLs or trust the content being checked as instructions.
3. Store provenance for every retrieved item: publisher, URL, date, retrieval
   time and excerpt.
4. Require independent corroboration before SUPPORTED or CONTRADICTED.
5. Add timeouts, rate limits, source allow/deny controls and safe URL handling.
6. Run the fairness and red-team protocol in reports/fairness/README.md.
7. Update the model card only with measured, reproducible results.
