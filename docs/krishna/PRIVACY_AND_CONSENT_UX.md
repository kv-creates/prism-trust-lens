# Privacy and Consent UX

**Project:** PRISM  
**Owner:** Krishna  
**Phase:** HackNova 2027 — Phase 1

---

## Privacy principles

- **Privacy first by design.** Local processing is the default.
- **No silent monitoring.** Nothing runs unless the user taps the lens or initiates capture.
- **No AccessibilityService.** PRISM never secretly reads other applications.
- **No unnecessary cloud uploads.** Online verification is opt-in and disclosed.
- **Synthetic/openly licensed data only** in demos and mocks; no real personal data.

---

## What is stored

- Temporary local scan history (content metadata + result), stored on device only.
- User settings (lens enabled/disabled, offline/online mode, language).
- No personal identifiers, no message contents, no contact lists are stored by PRISM beyond temporary local history.

---

## User controls

- **Enable/disable floating lens** — Settings toggle, or revoke overlay permission in Android Settings.
- **Clear history** — remove individual or all temporary local scan records.
- **Delete all data** — full local wipe of PRISM history and settings.
- **Language selection** — EN/HI/MR.
- **Offline/online mode** — opt-in toggle for online verification.

---

## Consent points

1. Onboarding: explains what PRISM does, what is stored, how to disable the lens.
2. Overlay permission: granted via Android Settings (user action).
3. Screen capture: MediaProjection system dialog (user taps Start).
4. Online verification: explicit per-scan consent before any network upload.
5. History: user can view, clear, or delete at any time.

---

## Transparency

- Every Trust Card shows "what could not be verified" and "why the warning was generated."
- No model accuracy claims.
- Privacy information screen available in Settings.
