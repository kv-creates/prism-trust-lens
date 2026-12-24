# PRISM — Round 1 Presentation Outline

**Event:** HackNova'27 2.0  
**Challenge:** TrustAI — PS 4.3, protecting citizens from AI-enabled fraud and misinformation  
**Project:** PRISM QuickLens

The editable Round 1 deck is the submission-ready narrative. This outline records the intended sequence and keeps the deck aligned with the current prototype.

## Deck sequence

1. **Cover:** PRISM QuickLens — a contextual trust lens for suspicious content.
2. **Problem:** scam and misinformation content appears in the context people already trust; users face context switching, false certainty and privacy trade-offs.
3. **Product thesis:** in-context inspection, offline-first triage, evidence separation and explicit uncertainty.
4. **User flow:** open content, approve one-frame capture if needed, OCR locally, review text, run assessment and inspect the Trust Card.
5. **Product visualisation:** editable vector previews of the home screen, contextual lens panel and Trust Card. These are design previews, not device screenshots.
6. **Architecture:** Android input layer, on-device OCR/model, optional FastAPI evidence lane and result presentation.
7. **Model evaluation:** synthetic holdout metrics, with sample size and false-positive rate disclosed; not real-world performance.
8. **Privacy and responsible AI:** consent, local processing, opt-in reviewed-text lookup and uncertainty boundaries.
9. **Implemented versus roadmap:** current frame-only OCR, English model and no media forensics/provenance.
10. **Demo and team:** 90–120 second walkthrough and Krishna/Paarth ownership split.
11. **Close:** trust should not require leaving the moment; the product says what it can assess and what it cannot.

## Demo and evaluation guardrails

- Use only synthetic demo messages and screenshots.
- Show Android MediaProjection consent and explain one-frame capture.
- Do not claim whole-page/scroll-aware Gemini-style reasoning.
- Do not claim pixel-level image, audio, voice-clone or video forensics.
- Do not claim provenance/C2PA validation.
- Do not imply that a no-match result proves a claim true.
- Disclose that the offline English classifier uses synthetic data and is not real-world validated.
- Show online lookup only when a reachable API and provider key are configured.
