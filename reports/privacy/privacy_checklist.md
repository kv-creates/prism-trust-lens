# Privacy and security checklist

- [x] Accept extracted text only; request schema has no screenshot or media upload field.
- [x] No server-side text retention is implemented.
- [x] Application logs include request metadata and text length only, never raw text or API key.
- [x] Fact-check credentials are read from server environment configuration.
- [x] Common email, phone-like, and account/UPI identifiers are redacted before external lookup.
- [x] Provider timeout and unavailable response preserve the local risk result.
- [ ] Configure HTTPS before any remote deployment; localhost is for local integration.
- [ ] Review additional identifier patterns and deployment access/logging settings before public use.

The redaction is best-effort and does not guarantee removal of every identifying detail. The API currently sends the selected text (up to the configured limit, default 5000 characters) as the query after this basic redaction. The client should send a concise extracted claim, not a private conversation.
