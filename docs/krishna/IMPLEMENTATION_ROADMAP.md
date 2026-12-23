# Implementation Roadmap

**Project:** PRISM  
**Owner:** Krishna (Android/UI) & Parth (AI/ML)  
**Phase:** HackNova 2027  
**Team:** Two people

---

## Phase 1 — Now (documentation & mockups)

**Krishna:**
- Product brief, problem definition, requirements.
- Android UX spec, component spec, Trust Card spec.
- Permission flow, offline/online UX, privacy & consent UX.
- Accessibility & localisation (EN/HI/MR).
- Technical architecture, API integration requirements.
- Presentation deck content, demo storyboard.
- 5 Mermaid diagrams, 5 SVG mockups.
- Mock analysis adapter specification (contract only).

**Parth:** (documented only — not Krishna's work)
- Scam detection, media forensics, claim verification designs.
- Fairness evaluation plan, explainability design, model card outline.

**Deliverable:** This Phase 1 submission package.

---

## Phase 2 — 36-hour hackathon (build the Android app)

**Krishna:**
- Android app project (Kotlin, Gradle, manifest).
- Floating lens with `SYSTEM_ALERT_WINDOW` permission.
- All 6 screens (onboarding, lens, content selection, scanning, Trust Card, settings).
- Share-intent receiver, MediaProjection capture, photo picker.
- Settings & local privacy controls (history, clear, delete, language).
- Integrate mock adapter to drive UI.

**Parth:**
- Implement scam detection, media forensics, claim verification engines.
- Implement `TrustEngine` API per contract.
- Fairness evaluation setup, explainability reason codes, model card.

**Integration:**
- Replace mock adapter with Parth's real engine via the shared `AnalysisResult` contract.
- Demo a working offline-first scan → Trust Card.

---

## Post-hackathon (future)

- Online deep verification service.
- Video/voice forensics.
- Expanded languages.
- Federated learning research (not MVP).
- Differential privacy research (not MVP).
- Measured precision/recall/fairness/user-comprehension metrics.

---

## Feasibility notes

- Two-person split is clean: Krishna owns UI + integration contract; Parth owns engines.
- Mock adapter lets Krishna complete the UI without waiting for Parth.
- No backend required for MVP (offline by default).
- Scope limited to MVP content categories to keep Phase 2 achievable in 36 hours.
