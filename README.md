# PRISM QuickLens

**HackNova'27 2.0 · TrustAI · Problem Statement 4.3**  
**Android proof of concept · Offline-first · User-controlled**

PRISM is a contextual trust lens for inspecting suspicious messages and screenshots. It separates scam-risk signals from published fact-check references and media-authenticity checks rather than collapsing everything into a misleading “real/fake” score.

## What works in the current Android build

- **Floating trust lens:** draggable overlay with a compact contextual action panel.
- **Content handoff:** Android selected-text (\`PROCESS_TEXT\`) and share-sheet entry points, manual text input, image/screenshot picker and camera.
- **Current-screen inspection:** Android MediaProjection after explicit user consent. It captures one visible frame, performs bundled on-device OCR, and returns extracted text for review. It does not read a whole scrollable page, run continuously, or inspect protected/secure content.
- **Offline assessment:** bundled English TF-IDF + Logistic Regression model produces scam/manipulation risk signals. The scan still works without internet.
- **Optional online evidence:** when enabled by the user and configured in the build, the app calls Paarth's FastAPI \`POST /v1/analyze\` endpoint to retrieve published fact-check references. The endpoint's publisher ratings are displayed as reported, never converted to PRISM truth labels.
- **Trust Card:** reports scam risk, claim-check lookup state, media-authenticity state and provenance state separately.
- **Local history and controls:** Room scan history and DataStore settings.

## What PRISM does not claim

- A low scam-risk score does not mean that a message is safe or factually true.
- No fact-check match does not prove a claim true.
- OCR reads visible text; it does not detect image manipulation or deepfakes.
- The current app does not perform audio/voice-clone, video or pixel-level image forensics.
- Provenance/content-credentials verification is not implemented.
- The classifier and OCR are English/Latin-oriented; Hindi and Marathi performance is not validated.
- Model metrics generated from synthetic data are not real-world accuracy claims.

## Repository map

- **Android app:** \`apps/android/PRISMQuickLens/\`
- **FastAPI backend:** \`services/api/\`
- **API contract:** \`docs/API_CONTRACT.md\`
- **Architecture and product brief:** \`docs/krishna/\`
- **Round 1 submission brief:** \`docs/ROUND1_SUBMISSION.md\`
- **Model card and evaluation:** \`reports/\`, \`ml/\`, \`tests/\`

## Build Android

From \`apps/android/PRISMQuickLens\`:

Windows:
\`\`\`powershell
.\gradlew.bat clean testDebugUnitTest lintDebug assembleDebug
\`\`\`

macOS/Linux:
\`\`\`bash
./gradlew clean testDebugUnitTest lintDebug assembleDebug
\`\`\`

The debug APK is written to \`app/build/outputs/apk/debug/app-debug.apk\`.

## Enable optional backend lookup for an Android emulator

1. Start the API from \`services/api\` with its optional Google Fact Check Tools key configured:
   \`\`\`bash
   python -m pip install -r requirements.txt
   uvicorn app.main:app --host 127.0.0.1 --port 8000
   \`\`\`
2. Build the debug app with the emulator host alias:
   \`\`\`bash
   ./gradlew -PPRISM_API_BASE_URL=http://10.0.2.2:8000 assembleDebug
   \`\`\`
   On Windows use \`gradlew.bat\` instead.
3. Enable **Optional published fact-check lookup** in PRISM Settings.

The endpoint is intentionally blank by default. Release builds disallow cleartext HTTP; configure HTTPS for any remote endpoint. A physical Android device needs a reachable development-host LAN address or a deployed HTTPS service, not the emulator-only \`10.0.2.2\` alias.

## Privacy behaviour

- Screen capture requires Android's explicit consent; PRISM does not use AccessibilityService or hidden background screen scraping.
- Captured frames are OCR'd on-device. The frame itself is not sent to the backend by this flow.
- Online fact-check lookup is off by default. When enabled and configured, reviewed text (up to 5,000 characters) is sent to the configured PRISM API. The backend performs bounded external lookup and does not log request text or provider credentials.
- Text preview/history are stored locally on the device until the user clears history.

## Validation

The GitHub Actions workflow runs Android unit tests, lint and debug APK assembly, alongside FastAPI tests. Check the [Actions page](https://github.com/kv-creates/prism-trust-lens/actions) for the current result; do not treat a source commit as a verified build until the workflow is green.

## Team ownership

- **Krishna:** Android UX/overlay, screen capture and OCR path, offline model, API client integration and demo documentation.
- **Paarth:** FastAPI, trusted-source provider integration, API safety and evaluation/fairness work.
