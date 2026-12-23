# Android User Journey

**Project:** PRISM  
**Owner:** Krishna  
**Phase:** HackNova 2027 — Phase 1

---

## Journey overview

1. Install & open PRISM → Onboarding (Screen 1)
2. Grant overlay permission → Floating lens appears (Screen 2)
3. Suspicious content appears → user taps floating lens
4. Select content to inspect (Screen 3)
5. Scanning stages run (Screen 4)
6. Trust Card result displayed (Screen 5)
7. User takes recommended action or adjusts Settings (Screen 6)

---

## Screen 1: Onboarding

**Purpose:** Informed consent before any permission or scanning.

Content shown:
- What PRISM does (contextual trust lens for AI fraud/misinformation).
- Why permissions are requested (overlay for the floating lens; MediaProjection only when the user chooses screen capture).
- Why offline is the default (core assessment runs locally; internet only for optional deep verification).
- What information is stored (temporary local history only; user can clear/delete).
- How to disable the floating lens (toggle in Settings, or revoke overlay permission in Android Settings).

Outcome: user acknowledges and proceeds to permission grant.

---

## Screen 2: Floating Lens

**Design:** Compact, elegant, translucent floating bubble.

Characteristics:
- Draggable anywhere on screen.
- Easy to activate (single tap).
- Enable/disable control.
- Tapping opens a compact action panel.
- Positioned to avoid covering important application controls (user can drag it away).

States: idle, active/scanning, disabled.

---

## Screen 3: Content Selection

**Options presented to the user:**
- Select text (copy/paste or highlight).
- Import an image (gallery/photo picker).
- Share suspicious content to PRISM (Android share intent from any app).
- Choose a screenshot (system screenshot picker).
- Start an explicitly consented screen capture.

**Permissions explained separately:**
- Android overlay permission (`SYSTEM_ALERT_WINDOW`) — for the floating lens.
- MediaProjection — for screen capture, only when the user explicitly initiates it.

**Explicitly prohibited:**
- No AccessibilityService to secretly read other applications.
- No background screen monitoring.
- Screen capture is user-initiated with the required Android system permission and disclosure.

---

## Screen 4: Scanning Experience

**Analysis stages shown (with status indicators):**
1. Content identification — what kind of content was provided.
2. Language recognition — which language (EN/HI/MR supported).
3. Text and metadata analysis — OCR/transcript and embedded metadata.
4. Scam signal assessment — urgency, impersonation, intimidation, financial pressure.
5. Optional forensic assessment — media manipulation indicators (opt-in).
6. Optional online verification — deep check via network (opt-in, disclosed).

**What is NOT shown:** invented model accuracy, confidence percentages presented as certainty, or a single fake/real score.

---

## Screen 5: Trust Card

**Contents:**
- Overall risk classification (one of four states).
- Media authenticity signals.
- Claim-verification status.
- Scam/manipulation indicators.
- Provenance status.
- Evidence explanation (what was found, what could not be verified, why the warning).
- Recommended actions (what the user should do next).

See `TRUST_CARD_SPEC.md` for full detail.

---

## Screen 6: Settings and Privacy

**Contents:**
- Offline / online mode toggle.
- Floating lens enable/disable.
- Capture permission explanation.
- Temporary history (list of recent scans).
- Clear history.
- Data deletion (full local wipe).
- Language selection (EN/HI/MR).
- Privacy information (what is stored, what leaves the device).

---

## Accessibility & localisation notes

- TalkBack labels on every interactive element.
- Sufficient contrast on dark theme.
- All strings externalised for EN/HI/MR translation.
- See `ACCESSIBILITY_AND_LOCALISATION.md`.
