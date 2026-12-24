# PRISM Implementation Roadmap

**Hackathon:** HackNova'27 2.0 — TrustAI PS 4.3  
**Team:** Krishna and Paarth

## Current baseline

The repository contains an Android proof of concept, an offline English scam/manipulation signal model, a FastAPI published fact-check lookup path, a shared API contract, automated tests and a Round 1 submission deck.

### Krishna — Android and offline ML

- Android app and visual system.
- Floating contextual lens and overlay permission flow.
- Android selected-text, Share, image-picker and camera entry points.
- One-frame user-consented MediaProjection capture and on-device OCR.
- Offline TF-IDF + Logistic Regression scam-signal model.
- Optional /v1/analyze client adapter, Trust Card, history and privacy controls.
- Mobile tests, integration and demo documentation.

### Paarth — backend and responsible-AI evaluation

- FastAPI analysis endpoint and Google Fact Check Tools provider.
- Published ClaimReview retrieval and safe no-match/unavailable states.
- Request validation, bounded queries, privacy and backend tests.
- Fairness/red-team evaluation protocol, model/system card and evaluation reports.

## Current proof-of-concept limits

- One visible screen frame only; no scroll-aware page capture or continuous monitoring.
- OCR does not authenticate image pixels.
- No audio, voice-clone or video forensics.
- No Content Credentials/C2PA provenance validation.
- English/Latin-oriented OCR and classifier; Hindi/Marathi not validated.
- Synthetic classifier data only; no production real-world performance claim.
- Online lookup requires a reachable configured API and server-side provider key.

## Next engineering priorities

1. Validate overlay, MediaProjection grant/cancel/stop and OCR on representative physical Android devices.
2. Exercise backend matched, no-match, unavailable, timeout and malformed-response states end-to-end.
3. Host the API over HTTPS with access controls, rate limits, secret management and monitoring.
4. Build representative, consented and properly licensed datasets.
5. Report precision, recall, F1, false-positive rate, calibration and subgroup results by language/content type.
6. Research image/audio/video forensics separately; integrate only after independent evaluation.
7. Explore scroll-aware screen context only with platform-compliant permissions and clear user consent.

## Release gates

- No Hindi/Marathi support claim before measured validation.
- No factual verdict without traceable evidence.
- No deepfake-detection claim before a media model is integrated and evaluated.
- No production accuracy claim based only on synthetic data.
- NO_MATCH and UNAVAILABLE remain explicit uncertainty states.
