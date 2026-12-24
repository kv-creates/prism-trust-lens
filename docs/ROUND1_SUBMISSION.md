# HackNova'27 — PRISM Round 1 technical brief

## Problem statement

Citizens encounter AI-enabled scams and misinformation in messages, social feeds, screenshots and shared media. Existing checks are fragmented: a person must leave the app, copy content into another tool and interpret an opaque real/fake score. PRISM proposes an in-context, consent-based trust lens that makes the checks it can perform visible and keeps uncertainty explicit.

## Proposed solution

**PRISM — Privacy-first Reality Intelligence & Safety Monitor** is an Android contextual overlay. A user invokes it when they encounter suspicious content, selects/shares text or media, or approves a one-frame screen capture. PRISM extracts text locally, runs an offline scam/manipulation signal model, and can optionally retrieve published fact-check references through a separate backend.

It is not presented as a general-purpose screen-reading AI assistant or a universal deepfake detector.

## PS 4.3 alignment

- **AI-enabled fraud:** local English text classifier highlights scam/manipulation cues such as urgency, impersonation and payment pressure.
- **Misinformation:** optional published fact-check references add evidence context; no result is not treated as proof of truth.
- **Citizen protection:** Trust Card explains the signals and shows actionable precautions such as independently verifying urgent payment requests.
- **Privacy:** offline-first inference, user-initiated inputs, one-shot MediaProjection consent and optional network lookup.
- **Responsible AI:** scam risk, claim references, media authenticity and provenance remain separate dimensions; unassessed states are explicit.

## Distinctive USP

**A contextual trust lens with evidence separation and user-controlled inspection.**

Rather than another chat interface that asks users to paste content, PRISM offers a quick entry point where content appears. Its key product distinction is not a single score: it distinguishes local scam risk from published fact-check references and from media-authenticity/provenance checks that are not yet available.

## What is implemented in the Android proof of concept

- Draggable floating lens with a contextual action panel.
- Android selected-text handoff for compatible apps.
- Text/image share-sheet routes, manual text entry, image/screenshot picker and camera.
- User-approved Android MediaProjection capture of one currently visible frame.
- Bundled on-device Latin OCR for images and captured frame; extracted text is reviewed before analysis.
- Offline English TF-IDF + Logistic Regression scam/manipulation signal model.
- Trust Card with distinct risk, claim-check, media-authenticity and provenance states.
- Local scan history and privacy controls.
- Optional Android client for Paarth's \`POST /v1/analyze\` API. It is off by default and requires a configured base URL and Fact Check Tools provider key.

## What is not implemented

- Whole-page or scroll-aware visual reasoning; screen inspection reads one visible frame only.
- Pixel-level image/deepfake, audio/voice-clone or video forensics.
- Media provenance/content-credentials verification.
- Hindi/Marathi model and OCR validation.
- A hosted production backend.
- Real-world classifier accuracy or guarantees against fraud.

These are presented as future work, not as completed features.

## Demo storyboard (90–120 seconds)

1. Open the floating PRISM lens and show the contextual action panel.
2. Use Android's selected-text or share action on a synthetic suspicious message.
3. Show the text review step and run the offline model.
4. Show the Trust Card, explaining that scam-risk score is not factual truth.
5. Use the Inspect Current Screen action, approve Android's capture prompt, and show on-device OCR of the visible frame.
6. When a backend is configured, enable online lookup and show a published fact-check reference, a no-match result or an unavailable state.
7. Emphasize that media authenticity and provenance are not assessed in this build.

## Evaluation plan

- **Android:** automated tests/lint/build, install/open checks on physical devices, overlay permission, MediaProjection grant/cancel/stop, share/picker flows, OCR and background/rotation behaviour.
- **ML:** evaluate on independent, representative and consented data; report precision, recall, F1, false-positive rate, calibration and subgroup results. Existing synthetic metrics are not real-world accuracy.
- **Backend:** validate schema, provider timeouts, missing-key/unavailable states, no-match semantics, bounded query handling and preservation of local risk.
- **Responsible AI:** test prompt-injection-like content, impersonation variants, multilingual coverage, accessibility and false-positive harms.

## Two-person execution

- **Krishna:** Android UX/overlay, current-screen capture/OCR, offline model, API client, integration and demo.
- **Paarth:** FastAPI, trusted-source retrieval, API safety, backend tests and fairness/red-team evaluation.

## Submission statement

PRISM is an offline-first Android proof of concept for user-controlled contextual scam triage, with an optional backend path for published fact-check references. Its core contribution is the contextual entry point and the separation of risk signals from evidence and unassessed media dimensions. The demo will distinguish working features from future modules and will not claim that OCR or a synthetic text classifier can detect deepfakes or verify facts.
