# PRISM QuickLens — Android proof of concept

Package: com.prism.quicklens  
Hackathon: HackNova'27 2.0 — TrustAI PS 4.3

## Current user flow

1. Open PRISM and enable the floating lens.
2. Grant Android's Display over other apps permission.
3. Tap the floating PRISM bubble to open the contextual action panel.
4. Choose a route: selected text, image/screenshot picker, or full app.
5. For selected text in another app, select text and choose PRISM from Android's text-selection actions. The source app must support PROCESS_TEXT.
6. Review OCR text from an image and run the offline English scam-risk model.
7. Read the Trust Card, including dimensions that are not assessed.

## Implemented

- Draggable floating lens with contextual action panel.
- Android PROCESS_TEXT selected-text entry point.
- ACTION_SEND text and image share entry points.
- System image picker for images and screenshots.
- Bundled on-device ML Kit Latin OCR.
- Offline TF-IDF + Logistic Regression text scam-risk signal.
- Room scan history and DataStore settings.
- Privacy-first explicit selection; no AccessibilityService or background screen reading.

## Not implemented (do not claim)

- Automatic access to other apps' screen or clipboard.
- MediaProjection live screen capture.
- Deepfake, voice-clone or video forensics.
- Offline factual claim verification or provenance validation.
- Hindi/Marathi model or OCR evaluation.
- Live online evidence provider.

## Build

From this directory, run:

    ./gradlew testDebugUnitTest lintDebug assembleDebug

Windows:

    gradlew.bat testDebugUnitTest lintDebug assembleDebug

APK:

    app/build/outputs/apk/debug/app-debug.apk

## UI notes

The floating overlay is designed as a compact, dark contextual panel with clear
user-triggered actions. It is inspired by the interaction pattern of modern
assistants, not a reproduction of Gemini or Siri branding/assets.
