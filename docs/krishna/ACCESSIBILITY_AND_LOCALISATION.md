# Accessibility and Localisation

**Project:** PRISM  
**Owner:** Krishna  
**Phase:** HackNova 2027 — Phase 1

---

## Supported languages (MVP)

- English (EN)
- Hindi (HI)
- Marathi (MR)

Results and UI strings are tested separately per language (see Responsible AI — Fairness).

---

## Accessibility requirements

- **TalkBack compatibility:** every interactive element has a content description.
- **Contrast:** WCAG AA minimum on dark theme (text vs surface).
- **Scalable text:** respects system font-size settings.
- **Touch targets:** minimum 48dp tap targets.
- **Clear labels:** plain language, no jargon, especially for permissions and result states.
- **Result-state chips:** colour is never the only meaning indicator; each chip has a text label and icon.

---

## Localisation approach

- All user-facing strings externalised (strings.xml equivalent).
- Right-to-left not required for EN/HI/MR, but layout avoids hardcoded English assumptions.
- Hindi and Marathi translations reviewed for plain-language clarity.
- Numbers, dates, and currency formatted per locale.
