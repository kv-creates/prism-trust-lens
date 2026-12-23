# Online verification

The initial provider is the Google Fact Check Tools `claims:search` endpoint. It searches published ClaimReview records only and does not cover every claim or establish truth. Each result retains the publisher's title, name, textual rating, review date when valid, and HTTPS source URL. Ratings are never mapped to a universal binary truth label.

The API key stays on the server as `PRISM_FACTCHECK_API_KEY`. Requests are bounded by a timeout (default 4 seconds), a 500-character redacted query, and a page size of five. Only HTTPS review URLs with a host are kept, and malformed review fields are skipped rather than breaking the response. No result is `no_match`; provider/configuration errors are `unavailable`. Both preserve local risk information.

## Source policy

- Use only published ClaimReview records returned by the documented provider.
- Preserve source links and publisher rating text; do not rewrite ratings as PRISM conclusions.
- Send concise user-selected claim text only after basic email, phone-like, and account/UPI redaction.
- Do not store query text or API credentials in logs.
- Clearly distinguish live results from any future local demo fixtures.
