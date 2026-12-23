# PRISM Product Requirements

**Hackathon:** HackNova'27 2.0 — TrustAI PS 4.3  
**Platform:** Android proof of concept

## Implemented requirements

| ID | Requirement | Current status |
|---|---|---|
| FR-01 | User-enabled draggable floating lens with contextual panel | Implemented |
| FR-02 | Onboarding and permission explanation | Implemented |
| FR-03 | User-selected text, Share, image/screenshot picker and camera photo | Implemented |
| FR-04 | On-device Latin OCR for selected images | Implemented |
| FR-05 | English text scam/manipulation signal assessment | Implemented |
| FR-06 | Trust Card with assessed and unassessed dimensions kept separate | Implemented |
| FR-07 | Local scan history and clear/delete controls | Implemented |
| FR-08 | Offline-first scanning without content upload in the current flow | Implemented |
| FR-09 | No single combined fake/real score | Implemented |

## Not implemented in this build

- Live screen capture / MediaProjection.
- AccessibilityService or background screen reading (intentionally excluded).
- Image/video/audio deepfake detection.
- Voice cloning or audio forensics.
- Fact verification against trusted sources.
- Provenance/content-credentials validation.
- Hindi or Marathi model/OCR performance.
- Connected online verification in the Android UI.

These remain roadmap items, not demo claims.

## Responsible output requirements

1. Scam/manipulation risk must not be conflated with factual claim credibility.
2. LOW_RISK must not be displayed as verified safe.
3. MEDIUM_RISK must not be displayed as a contradicted claim.
4. Media authenticity, claim credibility and provenance must show NOT_ASSESSED / NOT_CHECKED until a real subsystem returns evidence.
5. Do not display an uncalibrated probability as a truth score.
6. Always offer independently verifiable next steps; never ask the user to transfer money based on model output.
7. Avoid labeling a person or sender as a criminal.

## Non-functional requirements

- Offline path should work without a network connection.
- No silent reading or automatic upload.
- History and settings remain local.
- User-visible uncertainty and model limitations.
- English-only current model scope must be explicit.
