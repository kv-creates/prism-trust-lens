# PRISM Product Brief

**Project:** PRISM — Privacy-first Reality Intelligence & Safety Monitor  
**Owner:** Krishna  
**Phase:** HackNova 2027 — Phase 1 (documentation & mockups only)  
**Platform:** Android-first  
**Status:** Proposed concept — not yet implemented

---

## One-line proposition

An Android floating lens that lets any citizen instantly check suspicious messages, images, videos, voice notes, URLs, and QR codes for AI-enabled fraud and misinformation — offline by default, with no chatbot to open and no manual upload required.

---

## What PRISM is

PRISM is a **contextual trust engine**, not a basic deepfake detector. When a user spots suspicious content, they tap the floating lens, select what to inspect, and PRISM runs a local assessment. The result is a compact **Trust Card** showing what was checked, what evidence was found, what could not be verified, why a warning was generated, and what to do next.

It answers four separate questions — never collapsed into one misleading score:

| Dimension | Question |
|---|---|
| A. Media Authenticity | Does the image/audio/video contain detectable manipulation or synthetic-media indicators? |
| B. Claim Credibility | Is the factual claim supported, contradicted, misleading, or not yet verifiable? |
| C. Scam / Manipulation Risk | Is someone using urgency, impersonation, intimidation, or financial pressure? |
| D. Media Provenance | Are verifiable content credentials or provenance indicators available? |

Result states (four, never one combined score):
- HIGH RISK
- MISLEADING / CONTRADICTED
- EVIDENCE SUPPORTS
- UNVERIFIED

---

## Core principles

- **User initiated:** the user must tap to scan; nothing runs in the background.
- **Privacy first:** local processing by default; no silent monitoring; no unnecessary cloud uploads.
- **Offline by default:** core assessment works without internet; online deep verification is opt-in.
- **Multilingual:** English, Hindi, Marathi at MVP; results tested separately per language.
- **Evidence driven:** every result shows evidence, gaps, and recommended actions.
- **Transparent about uncertainty:** no invented accuracy; weak signals never treated as certainty.
- **Easy for non-technical citizens:** plain language, minimal taps, clear actions.

---

## MVP scope (Phase 1 prototype)

**In scope (documented & mocked):**
- Floating lens UI and enable/disable controls.
- Content selection: select text, import image, share to PRISM, choose screenshot, user-initiated screen capture.
- Scanning experience with analysis stages (no invented accuracy).
- Trust Card result screen with four dimensions and four result states.
- Settings & privacy: offline/online toggle, lens enable/disable, history, clear/delete data, language selection.
- Architecture diagrams, API boundary contract, responsibility split (Krishna vs Parth).
- Mock analysis adapter so UI can be demonstrated without Parth's engine.

**Explicitly out of MVP (Phase 2 / future):**
- Real-time background monitoring of other apps.
- AccessibilityService-based reading of other apps' content.
- Full video/voice forensics at launch.
- Federated learning, differential privacy (documented as future research only).
- Measured precision/recall/fairness scores (left blank pending evaluation).

---

## Out of bounds for this package

- No Kotlin/Java application code.
- No Gradle builds, Android manifests, or APKs.
- No backend or ML model implementation.
- No claims that untested AI capabilities already work.
- No modification of Parth's work (`docs/parth/`, `ml/`, `services/`, `tests/`).

---

## Success criteria for Phase 1

- Complete product documentation and static presentation-quality mockups.
- Technically defensible Android specification realistic for a two-person team.
- All PS 4.3 responsible-AI requirements addressed explicitly.
- Interfaces defined so Parth can integrate his engines without redesign.
