# PRISM — Round 1 presentation outline

**Event:** HackNova'27 2.0  
**Challenge:** TrustAI — PS 4.3, protecting citizens from AI-enabled fraud and misinformation  
**Project:** PRISM QuickLens

The deck should present the current one-tap media scan and must separate implemented work from optional provider integrations.

## Suggested sequence

1. Cover — PRISM QuickLens, contextual media trust checker.
2. Problem — synthetic media, impersonation and misleading claims circulate inside trusted apps.
3. Product — choose/share media, approve one scan, receive one evidence report without typing a question.
4. UX — screenshot/media intake, OCR, one-tap analysis and structured report.
5. Architecture — Android OCR/client, local Imager-1-Pro image model, local GPTTrace v8 temporal video model, provenance/news adapters and optional Sightengine face model.
6. Image model — Imager-1-Pro and its limits as a publisher-reported base model.
7. Video model — GPTTrace v8, 16-frame temporal logit, fully generated video scope, face-swap limitation.
8. Evidence — isGenAI provenance, GDELT public-news links, optional Google Fact Check and Cloud Vision reverse matching.
9. Privacy/data — no user-media training, one-time consent, no PRISM raw-media retention, model licensing and upstream data caveats.
10. Results — clearly distinguish publisher benchmarks, PRISM tests and unmeasured real-device/user-study performance.
11. Demo/roadmap — tested flows, configured cloud endpoint, optional provider keys, audio/lip-sync next steps.

## Demo guardrails

- Demo only with media you are permitted to upload and use.
- Never call the Imager publisher's validation metrics PRISM accuracy.
- GPTTrace is not a universal face-swap detector; the publisher reports near-chance FaceForensics++ results and stock-footage false alarms.
- The public evidence APIs do not search the entire internet.
- If an external provider is not configured, show `not configured` or `inconclusive`; do not invent a result.
- Do not claim the deployment is live until the Cloud Run workflow succeeds and the health endpoint has been checked.