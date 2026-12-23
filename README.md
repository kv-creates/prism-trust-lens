# PRISM — Privacy-first Reality Intelligence & Safety Monitor

**Hackathon:** HackNova'27 2.0 · TrustAI · Problem Statement 4.3  
**Product:** PRISM QuickLens (Android proof of concept)  
**Core promise:** Verify before you trust — without silently reading your screen.

PRISM is an offline-first, user-controlled trust lens for suspicious digital content. It is designed for messages, selected text, screenshots and images commonly shared through messaging and social apps. Instead of presenting one opaque “real/fake” score, PRISM separates scam-risk signals from claim verification, media authenticity and provenance — and says **UNVERIFIED** when evidence is insufficient.

> **Current build honesty:** The Android app is a working proof of concept. Its local model currently assesses English text for scam/manipulation signals. Image input uses on-device OCR to extract text for that assessment. It does not yet perform deepfake detection, voice/video forensics, or live fact-checking. Hindi and Marathi model performance has not been validated. The online API included here is a transparent scaffold and does not claim to verify facts until a trusted evidence provider is connected.

## What is implemented

- **Contextual floating lens:** user-enabled, draggable PRISM bubble with an action panel.
- **Selected text:** PRISM is registered as an Android text-processing action. In supported apps, select text, open the text-selection toolbar's overflow, and choose PRISM.
- **Explicit content selection:** paste/type text, choose an image or screenshot, or share content to PRISM from another app.
- **On-device OCR:** bundled ML Kit Latin OCR extracts visible text from selected images without uploading the image.
- **Offline scam-risk inference:** TF-IDF + Logistic Regression model loaded from app assets.
- **Trust Card:** explains the current scam-risk result and explicitly labels other dimensions as not assessed/not checked.
- **Local history and privacy settings:** Room and DataStore.
- **Backend contract:** FastAPI health and verification endpoints return a transparent UNVERIFIED response until an evidence provider is configured.

## Contextual lens interaction, with privacy boundaries

1. Enable the floating lens from PRISM Home and grant Android's “Display over other apps” permission.
2. Tap the floating PRISM mark. A compact action panel appears above the current app.
3. Choose **Paste or type text**, **Choose image or screenshot**, or **Open PRISM**.
4. For selected text in another app, long-press and select the text, then choose **PRISM QuickLens** from Android's text-selection actions. This launches PRISM with the selected text on supported apps. If the host app does not expose PROCESS_TEXT, use its Share action or paste the text into PRISM.
5. For screenshots, use the system picker and select the screenshot yourself.
6. PRISM runs the available local assessment and shows what it could and could not assess.

Android does not allow an ordinary app to inspect another app's selected text or screen contents silently. PRISM deliberately does not use an AccessibilityService or hidden screen scraping. The system text-processing and share actions are the supported, consent-based route. A live screen-capture flow would require a separate MediaProjection consent session and is not represented as implemented.

## Architecture

    Android UI / Floating Lens
            |
            +-- Explicit text selection / Share / Photo Picker
            |
            +-- On-device OCR (ML Kit)
            |
            +-- Offline scam-risk model (TF-IDF + Logistic Regression)
            |
            +-- Trust Card + local history
            |
            +-- Optional API boundary (FastAPI)
                      |
                      +-- Trusted evidence provider (not yet connected)

### Team workstreams

| Owner | Scope |
|---|---|
| **Krishna** | Android app, floating lens, selection/share UX, offline model pipeline, privacy UX, integration and product docs |
| **Paarth (Parth)** | FastAPI verification service, evidence-provider integration, claim verification, fairness evaluation, red-team tests and model card |

The shared request/response contract is in docs/API_CONTRACT.md. The backend currently returns UNVERIFIED rather than inventing evidence.

## Repository layout

- apps/android/PRISMQuickLens/ — Android app and build.
- ml/ — synthetic-data training/export/evaluation pipeline for the English scam-risk model.
- services/api/ — FastAPI service scaffold and API tests.
- docs/krishna/ — Android/product architecture and Phase 1 presentation content.
- docs/parth/ — backend/evidence verification workstream notes.
- reports/ — model card and fairness evaluation protocol.

## Build the Android app

Requirements: Android Studio or JDK 17, Android SDK 34, and internet access for the first Gradle/dependency download.

**Windows**

    cd apps/android/PRISMQuickLens
    .\gradlew.bat testDebugUnitTest lintDebug assembleDebug

**macOS / Linux**

    cd apps/android/PRISMQuickLens
    ./gradlew testDebugUnitTest lintDebug assembleDebug

APK output:

    apps/android/PRISMQuickLens/app/build/outputs/apk/debug/app-debug.apk

Install using Android Studio or:

    adb install -r app/build/outputs/apk/debug/app-debug.apk

## Run the backend scaffold

    cd services/api
    python -m venv .venv
    pip install -r requirements.txt
    uvicorn app.main:app --reload --host 0.0.0.0 --port 8000

- Health: http://127.0.0.1:8000/health
- Verification contract: http://127.0.0.1:8000/api/v1/verify
- API docs: http://127.0.0.1:8000/docs

The current backend deliberately returns overall_status=UNVERIFIED and empty evidence. A trusted-source provider must be implemented, evaluated and documented before the endpoint can make factual support/contradiction claims.

## ML model and evaluation

The current model is English-only TF-IDF + Logistic Regression, trained on synthetic examples. The checked-in model metadata reports 68 held-out synthetic test samples: precision 0.86, recall 0.8958, F1 0.8776 and false-positive rate 0.35. These are **synthetic-set results only**, not real-world accuracy, not evidence of Hindi/Marathi performance, and not a claim that PRISM can detect deepfakes.

Run the pipeline:

    cd ml/scripts
    python prepare_data.py
    python train_model.py
    python evaluate_model.py
    python test_parity.py

See reports/model-card.md for intended use, known limitations and evaluation context.

## Round 1 submission package

The concise technical brief is in [docs/ROUND1_SUBMISSION.md](docs/ROUND1_SUBMISSION.md). The 12-slide presentation should be submitted alongside the repository; it is provided separately as an editable PowerPoint file.

## Round 1 demo flow

1. Show a sample synthetic scam message and explain the user-selected input.
2. Enable the PRISM floating lens.
3. Tap the bubble to show the contextual action panel.
4. Demonstrate selected text through Android's text-selection action, or select a screenshot from the picker.
5. Show OCR extraction and local scam-risk analysis.
6. Show the Trust Card's separate assessed and not-checked dimensions.
7. Explain the optional online verification boundary and why the current response is UNVERIFIED.

Do not present mockups, proposed forensics, multilingual support or future provider integration as completed capabilities.

## Responsible AI and privacy

- The user explicitly chooses each item; no background screen reading.
- No AccessibilityService, no silent clipboard polling and no automatic uploads.
- Offline assessment is the default.
- No single “fake/real” score.
- UNVERIFIED is a valid outcome.
- The model does not label a person as a criminal.
- The current model's synthetic test metrics are disclosed with their limitations.
- No voice/video/deepfake forensic claim until a tested model is integrated.

## CI

GitHub Actions runs Android unit tests, lint and debug APK assembly on pushes to feat/krishna-quicklens and pull requests to main.

[View Android CI](https://github.com/kv-creates/prism-trust-lens/actions)

## Current limitations / next engineering gates

- Text selection is available through Android's PROCESS_TEXT action only in apps that expose it; share/paste are fallbacks.
- Image OCR currently uses the bundled Latin recognizer; it is not Hindi/Marathi OCR.
- Scam classifier is English-only and trained on synthetic data; it needs larger, independently sourced and consented evaluation sets.
- Media authenticity, claim verification and provenance are not assessed offline in this build.
- Online verification has no trusted-source provider connected yet.
- Screen capture via MediaProjection is not implemented; screenshots are selected from the system picker.
- The floating overlay requires the user to grant overlay permission and keep the foreground service active.

## License and data

No license or third-party dataset license is asserted by this README. Review source/model/data licensing before public release. The training/test samples in this repository are synthetic.
