# Trust Card Specification

**Project:** PRISM  
**Owner:** Krishna  
**Phase:** HackNova 2027 — Phase 1

---

## Purpose

The Trust Card is the polished result screen shown after a scan. It must be the most visually refined screen in the app and must make the assessment understandable to a non-technical citizen.

---

## Four result states (mutually exclusive, never combined into one score)

| State | Meaning | Colour |
|---|---|---|
| HIGH RISK | Strong indicators of manipulation, scam, or false claim. | Red/amber |
| MISLEADING / CONTRADICTED | Claim is contradicted or presented misleadingly. | Amber |
| EVIDENCE SUPPORTS | Claim is supported by available evidence. | Green/teal |
| UNVERIFIED | Not enough evidence to confirm or deny. | Gray |

---

## Four assessed dimensions (reported separately)

1. **Media Authenticity** — manipulation or synthetic-media indicators in image/audio/video.
2. **Claim Credibility** — factual claim supported, contradicted, misleading, or not verifiable.
3. **Scam / Manipulation Risk** — urgency, impersonation, intimidation, financial pressure.
4. **Media Provenance** — content credentials or provenance indicators present or absent (missing ≠ fake).

---

## Required content blocks

1. **Overall risk classification** — prominent state chip at top.
2. **Media authenticity signals** — what was checked and indicators found (or none).
3. **Claim-verification status** — supported / contradicted / misleading / unverified.
4. **Scam/manipulation indicators** — specific tactics detected (e.g., urgency, impersonation).
5. **Provenance status** — credentials present / absent / not applicable.
6. **Evidence explanation** — what was found, what could not be verified, why the warning was generated.
7. **Recommended actions** — 2–4 concrete next steps (e.g., "Do not send money", "Verify with official source", "Report the number", "Share with a trusted contact").
8. **Uncertainty note** — what could not be verified and why; no false certainty.
9. **"How we assessed this"** — brief plain-language method summary (not model internals).

---

## What must NOT appear

- No single "fake/real" percentage or score.
- No invented accuracy or confidence numbers.
- No labeling of any individual as a criminal.
- No advice to transfer money based on model output.
- No claim that missing provenance proves fakery.

---

## Layout (1080 x 1920 mockup, see `mockups/04-trust-card.svg`)

- Status bar and navigation bar (realistic Android).
- Top header with result chip.
- Four dimension rows with icons and short labels.
- Evidence card with "found / not found / could not verify" sub-lines.
- Recommended actions as clear buttons at bottom.
- Dark graphite/navy surface with cyan/teal accent for the primary action.
