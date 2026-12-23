# PRISM QuickLens

**Package:** `com.prism.quicklens`  
**Hackathon:** HackNova 2027 — Challenge: TrustAI - PS 4.3  
**Branch:** `feat/krishna-quicklens`

## Overview

PRISM QuickLens is an Android-first, offline-first universal trust lens for protecting citizens from AI-enabled fraud and misinformation. It is a **contextual trust engine**, not a basic deepfake detector.

The user enables a floating lens, taps it when suspicious content appears, selects what to inspect, and receives a Trust Card with evidence and recommended actions.

## Features

- **Floating Lens:** Draggable floating bubble that appears over any app. Tap to open the scan interface.
- **Content Input:** Text input/paste, image import (gallery), screenshot selection, Android Share Intent from other apps.
- **Offline ML Inference:** TF-IDF + Logistic Regression model runs entirely on the device. No internet required for core assessment.
- **Trust Card:** Four result states (HIGH RISK, MISLEADING/CONTRADICTED, EVIDENCE SUPPORTS, UNVERIFIED) with four assessed dimensions reported separately:
  - Media Authenticity
  - Claim Credibility
  - Scam/Manipulation Risk
  - Media Provenance
- **No Single Score:** Never combines dimensions into one misleading fake/real score.
- **Settings & Privacy:** Offline/online mode toggle, floating lens enable/disable, capture permission explanation, scan history, clear/delete data, language selection (EN/HI/MR), privacy information.
- **Local Storage:** Room-based scan history, DataStore settings. No raw screenshots retained unnecessarily.

## Screens

1. **Onboarding** — What PRISM does, why permissions, offline default, data stored, how to disable lens
2. **Home Dashboard** — Scan content, history, settings, floating lens toggle
3. **Floating Lens** — Draggable bubble, tap to scan, enable/disable
4. **Content Selection** — Select text, import image, share to PRISM, choose screenshot, screen capture
5. **Image Preview** — Preview and confirm before analysis
6. **OCR Preview** — Review extracted text before analysis
7. **Analysis Progress** — Stages: identification, language, metadata, scam signals, optional forensics, optional online
8. **Trust Card Results** — Risk classification, dimensions, evidence, recommended actions
9. **Scan History** — Previous scans with results
10. **Privacy Settings** — Offline/online, lens toggle, permissions, data management

## Technology Stack

- Kotlin
- Android SDK (minSdk 26, targetSdk 34)
- Jetpack AppCompat
- Room (local database for scan history)
- DataStore (settings persistence)
- Gson (JSON parsing)
- Kotlin Coroutines (async)
- OkHttp (network client for optional online verification — Parth's backend)

## ML Model

The offline scam detection model uses **TF-IDF + Logistic Regression** (genuine ML, not keyword rules).

### Training Pipeline (in `ml/scripts/`)

- `prepare_data.py` — Generates synthetic training/test dataset
- `train_model.py` — Trains TF-IDF + Logistic Regression, exports to JSON
- `evaluate_model.py` — Evaluates model on test set (precision, recall, F1, confusion matrix, FPR)
- `export_model.py` — Copies model JSON to Android assets

### Model Export

The model is exported to `scam_model.json` containing:
- Vocabulary, IDF values, coefficients, intercept
- Class labels, version, thresholds

### Running the ML Pipeline

```bash
cd ml/scripts/
python prepare_data.py
python train_model.py
python evaluate_model.py
```

The model is already copied to `app/src/main/assets/scam_model.json`.

## Offline Operation

The offline scan works with Wi-Fi and mobile data disabled. All ML inference runs on-device using the exported model in assets.

## Online Verification (Optional)

Parth is independently building a FastAPI backend at `POST /api/v1/verify`. The integration contract is defined at `docs/krishna/API_INTEGRATION_REQUIREMENTS.md`. If the backend is unavailable, the app shows a connection error and retains full offline functionality.

## Responsible AI

- **No single fake/real score** — four separate dimensions and four result states
- **No labeling individuals as criminals**
- **No certainty from weak signals** — "UNVERIFIED" is a valid result
- **No money transfer advice based on model output** — always provides verification route
- **Explainability** — feature contributions shown as reason codes
- **Fairness** — English, Hindi, Marathi results tested separately (metrics pending Parth's evaluation)
- **Privacy** — synthetic data only, no silent monitoring, no AccessibilityService, no unnecessary uploads
- **Federated learning & differential privacy** — documented as future research, not MVP

## Installation

1. Build the APK: `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`)
2. The APK is at: `apps/android/PRISMQuickLens/app/build/outputs/apk/debug/app-debug.apk`
3. Install on Android: `adb install app-debug.apk` or transfer the APK to your phone and open it
4. On first launch, grant the overlay permission when prompted (Settings → Special app access → Display over other apps)

## Testing Without Internet

1. Enable Airplane Mode or turn off Wi-Fi and mobile data
2. Open PRISM QuickLens
3. Enable the floating lens
4. Tap the floating lens and select content to scan
5. The offline ML model will analyze the text and show a Trust Card
6. All processing happens on your device — no data is sent anywhere

## APK Location

`apps/android/PRISMQuickLens/app/build/outputs/apk/debug/app-debug.apk`

## Limitations

- Floating lens requires `SYSTEM_ALERT_WINDOW` permission granted via Android Settings
- Screen capture (MediaProjection) is a stretch feature — image import and Share Intent are the primary input methods
- Online verification requires Parth's FastAPI backend (not yet available)
- Model metrics (precision, recall, FPR) are computed on synthetic data only
- Video and voice forensics not included in MVP
- Federated learning and differential privacy are future research items

## Project Structure

```
apps/android/PRISMQuickLens/
  app/src/main/
    java/com/prism/quicklens/
      database/          Room database for scan history
      ml/                Offline ML inference (TF-IDF + Logistic Regression)
      network/           API client for Parth's backend
      storage/           DataStore settings
      ui/                Activities, views, floating lens service
    res/
      layout/            Screen layouts
      values/            Colors, strings, themes, dimensions
      drawable/          Vector icons
      assets/
        scam_model.json  Exported ML model
```

## Git

Work on branch: `feat/krishna-quicklens`  
Do not push to main. Do not modify Parth's directories (`docs/parth/`, `ml/`, `services/`, `tests/` at parent level — note: `ml/` here is Krishna's ML pipeline, which is in scope).
