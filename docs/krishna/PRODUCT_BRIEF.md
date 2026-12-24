# PRISM Product Brief

**Project:** PRISM — Privacy-first Reality Intelligence & Safety Monitor  
**Hackathon:** HackNova'27 2.0 — TrustAI PS 4.3  
**Platform:** Android proof of concept  
**Positioning:** Contextual trust lens, offline-first and user-controlled

## One-line proposition

A consent-based Android trust lens that lets people inspect selected messages and screenshots in context, flags scam/manipulation cues locally, and can add published fact-check references when the user explicitly enables online lookup.

## Why this is different

PRISM is not another chatbot and does not produce a single opaque “real/fake” score. Its distinctive product decisions are:

- **Contextual entry:** inspect selected text, shared content, images or one user-approved current-screen frame without forcing users to switch into a separate fact-checking workflow.
- **Local-first triage:** an English scam/manipulation model runs on-device before any optional network lookup.
- **Evidence separation:** scam-risk signals, published claim reviews, media authenticity and provenance are reported as different dimensions.
- **Explicit uncertainty:** no match, provider unavailable, not checked and not assessed are first-class states.
- **Consent over surveillance:** no AccessibilityService, hidden screen scraping or continuous screen monitoring.

## What exists in the current app

| Capability | Current status |
|---|---|
| Floating contextual lens | Implemented |
| Android selected-text and share-sheet entry points | Implemented for supported host apps |
| Manual text and image/screenshot picker | Implemented |
| Camera photo input | Implemented |
| One-frame current-screen capture with Android consent | Implemented; OCR only, not full-page scrolling or continuous monitoring |
| On-device ML Kit Latin OCR | Implemented |
| English offline TF-IDF + Logistic Regression scam-signal model | Implemented; synthetic-data model, not real-world validated |
| Optional online published fact-check lookup | Android adapter wired to \`/v1/analyze\`; requires configured API URL and provider key |
| Trust Card with separate result dimensions | Implemented |
| Local history and privacy settings | Implemented |

## Trust Card semantics

| Dimension | What PRISM can currently say |
|---|---|
| Scam / manipulation risk | The on-device model found low, medium or high English text indicators. This is not a verdict or safety guarantee. |
| Claim credibility | If online lookup is enabled, PRISM shows published fact-check references and their publisher ratings. A missing match is not evidence of truth. |
| Media authenticity | Not assessed. OCR cannot authenticate image/audio/video pixels or voices. |
| Media provenance | Not checked. Missing credentials do not establish that media is fake. |

## Not implemented — do not claim in the demo

- Pixel-level image manipulation or deepfake detection.
- Audio, voice-clone or video forensics.
- Content Credentials/C2PA or other provenance validation.
- Hindi/Marathi model and OCR evaluation.
- Continuous or scroll-aware screen understanding.
- General visual reasoning over arbitrary screen elements.
- A hosted production API; the optional backend URL must be configured.
- Production-grade real-world classifier accuracy or false-positive guarantees.

## Privacy and network behaviour

- Screen inspection is a single user-initiated MediaProjection session with Android consent.
- The captured frame is OCR'd on-device; the frame itself is not uploaded.
- Offline model inference works without a network.
- Online fact-check lookup is off by default. When enabled in a build with a configured API, up to 5,000 characters of reviewed text are sent to the PRISM API.
- The backend uses bounded, redacted external queries and does not log submitted text or provider credentials.
- Text previews and scan history remain on-device until cleared.

## Demo story

1. Enable the floating lens and demonstrate the contextual action surface.
2. Inspect a synthetic scam message through selected text or the share sheet.
3. Inspect a visible screen using Android's explicit one-shot capture consent, then review extracted OCR text.
4. Run the local assessment and explain why the risk signal is separate from factual truth.
5. When a backend is configured, turn on online lookup and show publisher references or a no-match/unavailable state.
6. Open the Trust Card and explicitly point out that image authenticity and provenance are not assessed.

## Evaluation priorities

- Mobile reliability: permissions, overlay lifecycle, screen-capture cancellation, OCR quality, rotation, backgrounding and Android-version behaviour.
- Model quality: independent representative data; precision, recall, F1, false-positive rate, calibration and subgroup analysis.
- Evidence quality: publisher/date/source presentation, bounded query privacy, failure behaviour and no false certainty.
- Responsible AI: language coverage, accessibility, red-team robustness and transparent limitations.
