# PRISM Technical Architecture

**Hackathon:** HackNova'27 2.0 — TrustAI PS 4.3

## Architecture overview

PRISM is an Android-first contextual trust lens. It uses user-initiated capture and handoff, local-first text analysis, and a separate optional evidence lookup path.

1. **Entry layer:** floating lens; Android PROCESS_TEXT; text/image share sheet; manual text; image/screenshot picker; camera.
2. **Screen context layer:** user-approved Android MediaProjection captures one currently visible frame. The frame is OCR'd on-device and discarded after extraction. The current implementation does not scroll or continuously monitor the source app.
3. **OCR layer:** bundled ML Kit Latin recognizer for image/screenshot and current-screen text extraction.
4. **Offline model:** exported TF-IDF + Logistic Regression English scam/manipulation signal classifier. It always runs locally.
5. **Optional evidence layer:** if the user enables lookup and the build has a configured API URL, Android sends up to 5,000 characters of reviewed text to Paarth's FastAPI \`POST /v1/analyze\` endpoint.
6. **Backend evidence provider:** FastAPI optionally queries Google Fact Check Tools and returns published review references, publisher ratings, and explicit no-match/unavailable states. It does not independently classify truth or media authenticity.
7. **Result layer:** Trust Card preserves independent scam-risk, claim-check, media-authenticity and provenance dimensions.
8. **Local data:** Room scan history and Jetpack Preferences DataStore settings.

## Responsibility split

### Krishna — Android and offline ML

- Android UI, floating overlay and lifecycle.
- User-controlled content entry and screen-capture permission flow.
- On-device OCR and offline scam-signal classifier.
- Android backend adapter and trust-card mapping.
- Mobile unit tests, build and integration.
- Product, demo and technical documentation.

### Paarth — backend and responsible-AI evaluation

- FastAPI analysis endpoint.
- Trusted-source Fact Check Tools integration.
- Request validation, bounded external queries and safe failure states.
- Backend security, timeouts and API tests.
- Fairness/red-team evaluation and system/model card.

## Offline model

- Model type: TF-IDF + Logistic Regression.
- Features: English unigrams and bigrams, sublinear term frequency, IDF weighting and L2 normalization.
- Input: user-selected text or text extracted from an image/screen frame.
- Output: LOW_RISK / MEDIUM_RISK / HIGH_RISK scam-signal assessment.
- Dataset: synthetic examples only.
- Available held-out test set and reported metrics are documented in the model card.
- These metrics are not estimates of real-world performance and must not be described as a deployed fraud-detection accuracy.

## Result semantics

The current offline model assesses only English text scam/manipulation cues. It does not determine factual truth or media authenticity.

| Dimension | Current source | Meaning |
|---|---|---|
| Scam risk | On-device model | Risk signals, not a safety verdict |
| Claim check | Optional published fact-check lookup | References/ratings as published; no result is not proof |
| Media authenticity | Not assessed | OCR is not pixel/audio/video forensics |
| Provenance | Not checked | Missing credentials do not prove fakery |

A LOW_RISK output does not imply safety. A MEDIUM_RISK output does not imply the claim is false. A publisher's rating is never silently converted into a PRISM true/false label.

## API contract

The shared contract is documented in \`docs/API_CONTRACT.md\`.

- \`GET /health\`: confirms API process availability.
- \`POST /v1/analyze\`: accepts selected text, language, mode, scan ID and local model risk.
- Android's API URL is blank by default. It is compiled using Gradle property \`PRISM_API_BASE_URL\`.
- Online lookup is user opt-in and does not run when the build has no configured endpoint.
- The backend preserves client risk and adds published fact-check matches or explicit no-match/unavailable states.
- No-match, provider-unavailable and network-error states never become a truth verdict.
- The endpoint receives reviewed text; the captured screen bitmap is not uploaded.

## Privacy and platform boundaries

- No AccessibilityService.
- No background screen/clipboard reading.
- Floating overlay requires Android's user-granted SYSTEM_ALERT_WINDOW permission.
- Screen inspection requires Android's MediaProjection consent and captures one visible frame per user action.
- OCR and offline model inference occur on-device.
- Text is sent to the optional API only after the user enables the setting and the build contains a configured endpoint.
- Debug builds may use local HTTP for emulator development. Release builds disallow cleartext traffic.

## Remaining work before production claims

- Physical-device validation across supported Android versions and OEMs.
- End-to-end tests for API match/no-match/unavailable/timeout scenarios.
- A hosted HTTPS backend with proper secrets, access controls, quotas and monitoring.
- Independent, representative, multilingual evaluation.
- Separate image/audio/video forensics and provenance modules.
