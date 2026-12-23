# PRISM — Phase 1 Presentation Deck Content

**Event:** HackNova'27 2.0  
**Challenge:** TrustAI — PS 4.3, protecting citizens from AI-enabled fraud and misinformation  
**Project:** PRISM — Privacy-first Reality Intelligence & Safety Monitor

## Slide 1 — Proposition

**PRISM: Verify before you trust.**

A user-controlled Android trust lens that lets people inspect selected text and screenshots through an offline English scam-signal model, without silently reading other apps or uploading content.

**Visual:** PRISM floating lens and contextual action panel.

## Slide 2 — The problem

- Suspicious messages, screenshots and impersonation attempts arrive through everyday apps.
- Users often have to leave the app, copy content into a separate tool or guess whether a message is safe.
- A single real/fake label can hide uncertainty and confuse scam risk with factual truth.
- Privacy matters: personal conversations should not be uploaded by default.

**Context:** India has multilingual and mixed-language communication needs. The current PRISM model is English-only; broader language support is a validation target, not a current claim.

## Slide 3 — Gap and product thesis

PRISM proposes a contextual trust interface with four independent dimensions:
- Scam/manipulation risk.
- Claim credibility.
- Media authenticity.
- Media provenance.

The current Android proof of concept implements the user-controlled entry flow and English text scam-signal assessment. The other dimensions are explicitly shown as NOT_CHECKED / NOT_ASSESSED until real engines exist.

**Differentiation hypothesis:** In-context entry, offline-first assessment and explicit uncertainty. Validate competitor comparisons before making superiority claims.

## Slide 4 — Refined PS 4.3 statement

Citizens need a privacy-respecting way to inspect suspicious digital content and understand what available evidence can and cannot establish, especially when AI-enabled impersonation and misinformation exploit urgency and low trust.

## Slide 5 — How PRISM works today

1. User enables the PRISM floating lens.
2. User taps it to open an animated contextual action panel.
3. User supplies content via Android text selection, Share, paste/type or image picker.
4. On images, on-device Latin OCR extracts readable text.
5. The English offline model assesses scam/manipulation signals.
6. The Trust Card reports the result and keeps unassessed dimensions visible.

**Visual:** Floating lens → content selection → OCR/text review → Trust Card.

## Slide 6 — Product experience

- Onboarding explains the actual scope and permissions.
- Floating bubble and contextual action panel.
- Text selection / Share / image picker.
- Editable OCR/text preview.
- Local assessment screen.
- Trust Card, local history and privacy settings.

**Note:** Live screen capture is not implemented.

## Slide 7 — Technical USP

- Contextual overlay instead of a separate chatbot workflow.
- Explicit user selection; no AccessibilityService or background scraping.
- Offline English scam-signal inference.
- No single fake/real score.
- Honest NOT_CHECKED / NOT_ASSESSED states.

**Status:** The Android entry flow and local text-risk model are implemented. Broader multi-modal checks remain proposed.

## Slide 8 — Architecture and team

**Krishna**
- Android application, overlay, input routes and privacy UX.
- Offline English model, training/export pipeline and model parity tests.
- Trust Card and mobile integration.

**Paarth**
- FastAPI verification backend.
- Trusted-source retrieval and claim verification.
- Evidence provenance, corroboration, backend tests, red-team and fairness evaluation.

**Current backend state:** API scaffold returns UNVERIFIED until a trusted evidence provider is integrated.

## Slide 9 — Responsible AI

- Scam signals are not proof of fraud or intent.
- LOW_RISK is not verified safe.
- Claim credibility is not inferred from scam-risk score.
- Missing provenance does not prove fakery.
- Current model is English-only and trained/tested on synthetic data.
- Current held-out synthetic set: 68 examples; precision 0.86, recall 0.8958, F1 0.8776, FPR 0.35. These are not real-world accuracy estimates.
- No Hindi/Marathi fairness result is claimed.
- No raw content upload in the current Android scan flow.

## Slide 10 — Feasibility and next engineering gates

**Existing proof of concept:** Android app, contextual lens, user-selected content routes, bundled Latin OCR, English local model, Trust Card, local history, API scaffold and tests.

**Next:** device validation, evidence provider, API integration with explicit consent, expanded evaluation data, language-sliced fairness and media forensics only after appropriate validation.

## Slide 11 — Evaluation plan

- Install/open and permission lifecycle testing on representative devices.
- Selected-text integration across supported host apps.
- Share and picker URI handling.
- OCR tests with readable and unreadable screenshots.
- Offline model precision/recall/F1/FPR and false-positive review.
- API empty-evidence, timeout and provider-failure tests.
- Fairness slices only when appropriate language datasets exist.

## Slide 12 — Close

**PRISM is not another unverified “fake detector.”** It is a privacy-first contextual workflow that tells users which signal was assessed, what remains unknown and what safe next step they can take.

**Team:** Krishna — Android + offline ML. Paarth — backend + evidence verification + fairness.
