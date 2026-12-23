# Product Requirements

**Project:** PRISM  
**Owner:** Krishna  
**Phase:** HackNova 2027 — Phase 1

---

## 1. Functional requirements

| ID | Requirement | Priority |
|---|---|---|
| FR-01 | Floating lens bubble: draggable, tappable, enable/disable, does not cover key app controls. | P0 |
| FR-02 | Onboarding explaining what PRISM does, why permissions are requested, offline default, data stored, and how to disable the lens. | P0 |
| FR-03 | Content selection: select text, import image, share to PRISM, choose screenshot, user-initiated screen capture. | P0 |
| FR-04 | Scanning experience showing analysis stages: content identification, language recognition, text/metadata analysis, scam-signal assessment, optional forensic assessment, optional online verification. | P0 |
| FR-05 | Trust Card showing: overall risk classification, media authenticity signals, claim-verification status, scam indicators, provenance status, evidence explanation, recommended actions. | P0 |
| FR-06 | Settings & privacy: offline/online mode, lens enable/disable, capture permission explanation, temporary history, clear history, data deletion, language selection, privacy information. | P0 |
| FR-07 | Four result states: HIGH RISK, MISLEADING / CONTRADICTED, EVIDENCE SUPPORTS, UNVERIFIED. | P0 |
| FR-08 | Four assessed dimensions reported separately: media authenticity, claim credibility, scam/manipulation risk, media provenance. | P0 |
| FR-09 | No single combined fake/real score. | P0 |
| FR-10 | Mock analysis adapter for UI demonstration until Parth's engine is ready. | P0 |

### Non-goals for MVP (Phase 2 / future)

- Real-time background monitoring of other apps.
- AccessibilityService reading of other apps.
- Full video/voice forensics at launch.
- Federated learning / differential privacy (research only).
- Measured model metrics (precision/recall/fairness) — left blank pending evaluation.

---

## 2. Non-functional requirements

| ID | Requirement |
|---|---|
| NF-01 | Offline by default: core assessment works without internet. |
| NF-02 | Online deep verification is opt-in and explicitly disclosed. |
| NF-03 | Multilingual UI and results: English, Hindi, Marathi. |
| NF-04 | Accessibility: TalkBack compatible, sufficient contrast, scalable text. |
| NF-05 | No invented model accuracy or detection metrics shown to the user. |
| NF-06 | No labeling of individuals as criminals. |
| NF-07 | No recommendation to transfer money based on model output. |
| NF-08 | Always provide a human verification route. |
| NF-09 | Synthetic/openly licensed data only for any demos; no real personal data. |

---

## 3. Android constraints (realistic)

- Floating lens requires `SYSTEM_ALERT_WINDOW` (overlay) permission, granted via Settings.
- Screen capture requires `MediaProjection` with a user-initiated system dialog.
- Content from other apps is obtained only via explicit user share intent or user-initiated capture — never via AccessibilityService.
- Share-intent workflow: other apps share text/image to PRISM.
- Temporary history stored locally only; user can clear/delete it.
