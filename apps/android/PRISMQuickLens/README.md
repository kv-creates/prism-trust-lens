# PRISM QuickLens — Android proof of concept

Package: \`com.prism.quicklens\`  
Hackathon: HackNova'27 2.0 — TrustAI PS 4.3

## Current user flow

1. Open PRISM and enable the floating lens.
2. Grant Android's Display over other apps permission.
3. Tap the floating PRISM bubble to open the contextual action panel.
4. Choose selected text, image/screenshot, manual entry, camera, or inspect current screen.
5. For current-screen inspection, approve Android's MediaProjection prompt. PRISM captures one visible frame and performs on-device OCR. It does not capture a full scrollable page or monitor continuously.
6. Review extracted text and run the offline English scam-risk model.
7. Optionally enable published fact-check lookup in Settings when this build has a configured API URL.
8. Read the Trust Card. Publisher ratings remain source references, not PRISM truth verdicts.

## Implemented

- Draggable floating lens and contextual action panel.
- Android PROCESS_TEXT selected-text entry point in supported host apps.
- ACTION_SEND text and image share entry points.
- Manual text input, system image/screenshot picker and camera.
- Bundled on-device ML Kit Latin OCR for selected images and one consented current-screen frame.
- Offline TF-IDF + Logistic Regression English scam-risk signal.
- Optional Android adapter for Paarth's FastAPI \`POST /v1/analyze\` contract.
- Trust Card with explicit matched / no-match / unavailable / not-checked states.
- Room scan history and DataStore settings.
- No AccessibilityService or hidden background screen reading.

## Explicit limitations

- Screen inspection captures one visible frame only; not a whole page, scrolling content or live continuous context.
- OCR extracts text; it does not authenticate image pixels.
- No deepfake, voice-clone, video or pixel-level image forensics.
- No provenance/content-credentials validation.
- Hindi/Marathi model and OCR performance are not validated.
- A missing fact-check match does not establish truth.
- The optional backend is not hosted by this repository. It must be configured and reachable, and its external provider key must be set, before live matches can appear.
- The synthetic English classifier is not a production fraud detector; do not claim synthetic metrics as real-world accuracy.

## Build

From this directory:

Windows:
\`\`\`powershell
.\gradlew.bat clean testDebugUnitTest lintDebug assembleDebug
\`\`\`

macOS/Linux:
\`\`\`bash
./gradlew clean testDebugUnitTest lintDebug assembleDebug
\`\`\`

APK:
\`app/build/outputs/apk/debug/app-debug.apk\`

## Optional backend integration

Start the API from the repository root:

\`\`\`bash
cd services/api
python -m pip install -r requirements.txt
uvicorn app.main:app --host 127.0.0.1 --port 8000
\`\`\`

In a second terminal, build the Android app for the emulator:

\`\`\`bash
cd apps/android/PRISMQuickLens
./gradlew -PPRISM_API_BASE_URL=http://10.0.2.2:8000 assembleDebug
\`\`\`

On Windows use \`gradlew.bat\`. For a physical device, use a reachable host LAN address during development. Remote/release endpoints must use HTTPS. The API URL is empty by default; without it the app stays offline-first and the optional setting is disabled.

## UI notes

The floating overlay is a compact contextual action panel. It uses PRISM's own visual system and does not reproduce Gemini or Siri branding/assets.
