# PRISM — Phase 1 Presentation Deck Content

**Project:** PRISM — Privacy-first Reality Intelligence & Safety Monitor  
**Event:** HackNova 2027 — Phase 1  
**Owner:** Krishna  
**Format:** 10–12 slides (outline only — no paragraphs on slides)

---

## Slide 1 — Project identity & one-line proposition

**Title:** PRISM — Privacy-first Reality Intelligence & Safety Monitor

**One-line proposition:**
"An Android floating lens that lets any citizen instantly check suspicious messages, images, videos, voice notes, URLs, and QR codes for AI fraud and misinformation — offline by default, no chatbot to open."

**Visual:** PRISM logo + floating lens bubble mockup.

**Tagline:** Verify before you trust.

---

## Slide 2 — Real-world problem & Indian context

**The problem:**
- AI-generated fraud and misinformation spread through WhatsApp messages, screenshots, voice notes, images, videos, URLs, QR codes.
- Non-technical users have no quick, trustworthy way to check content.

**Indian context:**
- Vernacular-language messaging (Hindi, Marathi) carries scams using urgency, impersonation, financial pressure.
- Constrained networks — cloud-only tools fail.
- Low technical literacy — opaque scores are not actionable.

**Visual:** Map of India + sample suspicious content thumbnails (message, voice note, QR).

**Source note:** Observed problem pattern — proposed hypothesis, not a sourced statistic.

---

## Slide 3 — Existing solution limitations & the gap

**Limitations of current tools:**
- Single-modality detectors (image OR video OR audio).
- One opaque "real/fake" score — no explanation.
- Rarely support Indian languages.
- Require cloud uploads — privacy concern for personal messages.
- No lightweight in-context Android lens.

**The gap PRISM fills:**
- Contextual trust engine — four separate dimensions, never one score.
- Multilingual roadmap: English, Hindi, Marathi; the current model is English-only and Hindi/Marathi performance is not validated.
- Offline by default; online deep verification opt-in.
- Floating lens for in-context checking.

**Differentiation:** Proposed — not yet validated against specific competitors.

---

## Slide 4 — Refined PS 4.3 problem statement

> Citizens need a privacy-first, offline-capable, multilingual tool to assess suspicious digital content — messages, images, screenshots, videos, voice notes, URLs, and QR codes — for AI-enabled fraud and misinformation, without opening a chatbot, without manual uploads, and without being misled by a single fake/real score.

**PS 4.3 alignment:** Deepfakes, voice cloning, synthetic scams, misleading information, citizen awareness, multilingual verification.

---

## Slide 5 — PRISM proposed solution

**How it works (5 steps):**
1. User enables the PRISM floating lens.
2. User taps it when suspicious content appears.
3. User selects what to inspect (text, image, screenshot, share, capture).
4. PRISM performs a local assessment.
5. User optionally enables online deep verification → Trust Card.

**Four dimensions assessed separately:**
- A. Media Authenticity — manipulation / synthetic indicators.
- B. Claim Credibility — supported / contradicted / misleading / unverifiable.
- C. Scam / Manipulation Risk — urgency, impersonation, intimidation, financial pressure.
- D. Media Provenance — content credentials (missing ≠ fake).

**Four result states:** HIGH RISK / MISLEADING / EVIDENCE SUPPORTS / UNVERIFIED.

**Visual:** Mockup of floating lens → Trust Card.

---

## Slide 6 — Android user experience & visual storyboard

**Six screens:**
1. Onboarding (permissions, offline default, data, disable lens).
2. Floating lens (draggable, tappable, enable/disable).
3. Content selection (text, image, share, screenshot, capture).
4. Scanning experience (stages: identification, language, metadata, scam signals, forensics, online).
5. Trust Card (result state, 4 dimensions, evidence, actions).
6. Settings & privacy (offline/online preference, lens, permissions, history, delete, language roadmap).

**Visual:** 01-onboarding.svg, 02-floating-lens.svg, 03-content-selection.svg, 04-trust-card.svg, 05-privacy-settings.svg.

**Label:** All mockups are proposed UI designs, not a built product.

---

## Slide 7 — Unique innovation & competitive differentiation

**Not a basic deepfake detector.**

| Dimension | PRISM | Typical detector |
|---|---|---|
| Output | 4 states, 4 separate dimensions | 1 fake/real score |
| Languages | EN/HI/MR | Mostly English |
| Default mode | Offline | Cloud-only |
| Access | Floating lens in any app | Open separate app |
| Explanation | Evidence + reason codes + actions | Opaque score |

**Innovation:** Contextual trust engine + in-context Android lens + privacy-first offline design.

**Status:** Proposed differentiators — to be validated in Phase 2.

---

## Slide 8 — Technical architecture & offline/online model

**Two-layer architecture:**
- Krishna (Android UI): floating lens, 6 screens, permissions, Trust Card, mock adapter.
- Parth (intelligence): scam detection, media forensics, claim verification, risk scoring, explainability, fairness.

**Boundary:** Shared `AnalysisResult` contract (Krishna defines; Parth implements).

**Offline/online:** Local processing default; online deep verification opt-in with explicit consent.

**Visual:** system-architecture.mmd + offline-online-flow.mmd.

---

## Slide 9 — Responsible AI, privacy & fairness

**Responsible AI:**
- Deepfakes, voice cloning, synthetic scams, misleading info addressed via 4 dimensions.
- Citizen awareness through plain-language Trust Cards.
- Multilingual verification (EN/HI/MR).

**Fairness:** Fairness protocol prepared; no English/Hindi/Marathi fairness result is claimed yet. Current model is English-only.

**Explainability:** Evidence-based reason codes. Does not claim SHAP explains every LLM output.

**Privacy:** Synthetic/openly licensed data only; no real personal data; no silent monitoring; no unnecessary uploads.

**AI Safety:** No labeling individuals as criminals; no certainty from weak signals; no money-transfer advice; always a verification route.

**Future research only:** Federated learning, differential privacy (not MVP).

---

## Slide 10 — Prototype roadmap & feasibility

**Phase 1 (now):** Android proof of concept, floating contextual lens, selected-text/share/image entry points, offline English text-risk model, API scaffold, architecture and evaluation protocol.

**Phase 2 (36-hour hackathon):** Validate on devices, refine Android flows, connect a reviewed evidence provider, add test coverage and measure fairness before expanding claims.

**Future:** Parth's real engines, online verification, video/voice forensics, expanded languages.

**Feasibility:** Two-person team; Krishna builds UI, Parth builds engines; mock adapter lets them work in parallel.

**Visual:** IMPLEMENTATION_ROADMAP timeline.

---

## Slide 11 — Expected impact & evaluation methodology

**Expected impact (proposed, unvalidated):**
- Citizens can verify suspicious content in seconds, in-context.
- Reduced success of urgency/impersonation scams in EN/HI/MR.
- Transparent uncertainty reduces false trust in opaque scores.

**Evaluation methodology (proposed):**
- User-comprehension testing of Trust Card (blank pending Phase 2).
- Fairness: error rates compared across EN/HI/MR (blank pending Parth).
- False-positive / false-negative rates (blank pending Parth).

**Note:** All metrics intentionally left blank — not yet measured.

---

## Slide 12 — Team roles & conclusion

**Krishna:** Product design, Android UX, mobile interaction architecture, privacy UX, system diagrams, Phase 1 presentation.

**Parth:** AI/ML, scam detection research, backend intelligence, fairness evaluation, explainability, model documentation.

**Conclusion:** PRISM is a privacy-first, offline-capable, multilingual contextual trust engine for citizens — technically defensible for Phase 1, buildable by two people in Phase 2.

**Next:** Validate the Android MVP, integrate Parth's trusted-source provider, and publish measured fairness and red-team results.

---

## Slide sourcing & hypothesis labels

- **Sourced facts:** Android `SYSTEM_ALERT_WINDOW` overlay permission; Android `MediaProjection` screen capture; HackNova Phase 1 allows documentation/mockups, working app in Phase 2.
- **Proposed features:** All PRISM functionality described here.
- **Unvalidated hypotheses:** Impact metrics, competitor capabilities, language error rates — all blank pending evaluation.
