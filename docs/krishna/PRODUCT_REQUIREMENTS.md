# PRISM Product Requirements

**Hackathon:** HackNova'27 2.0 — TrustAI PS 4.3  
**Platform:** Android proof of concept

## Implemented requirements

| ID | Requirement | Current status |
|---|---|---|
| FR-01 | User-enabled draggable floating lens and contextual action panel | Implemented |
| FR-02 | Onboarding and permission explanation | Implemented |
| FR-03 | Android selected text, Share, manual text and image/screenshot picker | Implemented |
| FR-04 | Camera photo input | Implemented |
| FR-05 | Bundled on-device Latin OCR for selected images | Implemented |
| FR-06 | One-frame current-screen capture after Android MediaProjection consent | Implemented; OCR only |
| FR-07 | Offline English scam/manipulation text-signal assessment | Implemented |
| FR-08 | Optional published fact-check lookup via FastAPI POST /v1/analyze | Implemented in client; requires configured API URL and provider key |
| FR-09 | Trust Card separates scam risk, published claim checks, media authenticity and provenance | Implemented |
| FR-10 | Explicit matched / no-match / unavailable / not-checked states | Implemented |
| FR-11 | Local scan history and privacy settings | Implemented |
| FR-12 | No AccessibilityService, hidden screen scraping or continuous capture | Implemented as a design constraint |

## Not implemented — do not claim

- Whole-page or scroll-aware screen understanding.
- General visual reasoning over arbitrary screen elements.
- Pixel-level image manipulation or deepfake detection.
- Audio, voice-clone or video forensics.
- Content Credentials/C2PA or other provenance validation.
- Hindi/Marathi model and OCR performance.
- Production-hosted API or real-world fraud-prevention effectiveness.

## Responsible output requirements

1. Scam/manipulation risk must not be conflated with factual claim credibility.
2. LOW_RISK must never be displayed as verified safe.
3. MEDIUM_RISK must not be displayed as a contradicted claim.
4. A no-match result is not evidence of truth.
5. Publisher ratings must be shown as publisher statements, not mapped to universal PRISM labels.
6. Media authenticity and provenance remain NOT_ASSESSED / NOT_CHECKED until real systems return evidence.
7. Do not display an uncalibrated probability as a truth score.
8. Provide safe, independently verifiable next steps; never recommend transferring money based on model output.
9. Avoid labeling a person or sender as a criminal.

## Non-functional requirements

- Offline assessment works without network access.
- Network lookup is user opt-in and requires a configured endpoint.
- Screen capture requires Android's explicit user consent for each session.
- Captured screen bitmaps are OCR'd on-device and are not automatically uploaded.
- History and settings remain local.
- Language scope and model limitations are visible.
