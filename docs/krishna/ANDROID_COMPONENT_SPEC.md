# Android Component Specification

**Project:** PRISM  
**Owner:** Krishna  
**Phase:** HackNova 2027 — Phase 1

---

## Design system

- **Theme:** Dark graphite/navy (`#0B1220` surface, `#111827` elevated).
- **Accent:** Controlled cyan/teal (`#06B6D4` primary, `#22D3EE` hover/active).
- **Typography:** Clean sans-serif, clear hierarchy (headings, body, captions).
- **Bars:** Realistic Android status bar (top) and navigation bar (bottom) included in mockups.
- **Density:** Mockups at 1080 x 1920 px.

---

## Screen 1 — Onboarding

Components:
- Header: PRISM logo + "Welcome to PRISM".
- 5 illustrated cards: what PRISM does / why permissions / offline default / data stored / how to disable lens.
- Primary button: "Get started".
- Secondary link: "Skip & review permissions later".
- Status bar + navigation bar.

---

## Screen 2 — Floating Lens

Components:
- Translucent circular bubble (~64dp) with PRISM mark.
- Subtle glow in active state; dimmed in disabled state.
- Drag handle / free drag across screen.
- Tap → opens compact action panel anchored near bubble.
- Action panel buttons: "Scan content", "Settings", "Disable lens".
- Edge-aware placement guidance (suggested zones that avoid app controls).

---

## Screen 3 — Content Selection

Components:
- Sheet or full-screen selector with six options:
  1. Select text
  2. Import image
  3. Share to PRISM
  4. Choose screenshot
  5. Start screen capture
- Permission chips explaining overlay and MediaProjection separately.
- Disclaimer: "Screen capture is user-initiated. PRISM never reads other apps in the background."

---

## Screen 4 — Scanning Experience

Components:
- Horizontal/vertical stage list with status dots:
  1. Content identification
  2. Language recognition
  3. Text & metadata analysis
  4. Scam signal assessment
  5. Optional forensic assessment
  6. Optional online verification
- Active stage highlighted with cyan accent.
- Cancel button.
- "No accuracy claims" note: stages reflect process, not model confidence.

---

## Screen 5 — Trust Card

Components (see `TRUST_CARD_SPEC.md`):
- Header: result state chip (HIGH RISK / MISLEADING / EVIDENCE SUPPORTS / UNVERIFIED).
- Four dimension rows (media authenticity, claim credibility, scam risk, provenance).
- Evidence summary card.
- Recommended actions (2–4 buttons).
- "Why this warning" expander.
- Status bar + navigation bar.

---

## Screen 6 — Settings & Privacy

Components:
- List sections: Mode (offline/online), Lens (enable/disable), Capture (permission explanation), History (temporary history, clear, delete), Language (EN/HI/MR), Privacy info.
- Toggles with clear labels.
- Destructive actions (clear/delete) require confirmation dialog.

---

## Shared components

- Primary/secondary buttons.
- Result-state chip (cyan/amber/red/gray per state).
- Stage status dot.
- Permission explanation chip.
- Translucent overlay scrim for modals/sheets.
- Empty states and error states.

---

## Mock analysis adapter

Until Parth's engine is ready, the UI is driven by a mock adapter that returns deterministic result fixtures. No detection logic is implemented here; the adapter demonstrates layout, states, and transitions only.
