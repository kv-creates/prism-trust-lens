# PRISM QuickLens — Android client

Package: `com.prism.quicklens`  
Hackathon: HackNova'27 2.0 — TrustAI PS 4.3

## Media scan flow

1. Choose/share an image or video, or open the media lab from one explicitly approved screenshot.
2. PRISM extracts visible text locally using ML Kit OCR.
3. Approve the one-time online scan and tap **Analyze media**. No question/prompt is required.
4. The app calls `POST /v1/scan/{image|video}` when `PRISM_API_BASE_URL` is configured. The server runs local open-weight models and enabled public evidence adapters.
5. The report keeps AI-image, AI-video, face-deepfake, provenance, news and fact-check signals separate. Missing model results are inconclusive.

## Implemented client features

- Draggable floating lens and contextual action panel.
- Android PROCESS_TEXT selected-text entry point and ACTION_SEND text/image/video entry points.
- System image/video picker and one-frame MediaProjection capture after Android consent.
- On-device ML Kit OCR for selected images and captured screen frames; no cloud OCR dependency.
- Automatic OCR context extraction for media scans; no typed prompt field in the media lab.
- One consent gate for each online media scan; the Android client does not silently upload.
- One-tap automatic media report with model scores/logits, provenance clues, public evidence links and limits.
- No AccessibilityService or hidden continuous screen reading.

## Important limits

- Screen inspection captures one visible frame, not an entire scrollable page or continuous screen history.
- Imager-1-Pro screens AI-generated images; its upstream card reports validation numbers for a base model. PRISM has not independently validated these numbers on social-media screenshots.
- GPTTrace v8 screens fully AI-generated videos, not classic face swaps. It processes 16 frames and is CPU-heavy.
- Sightengine face-swap and AI-video specialist models are optional and need server-side provider credentials.
- Audio/voice-clone analysis is not enabled in the current media flow.
- isGenAI checks provenance/known copies, not deepfakes. GDELT searches monitored public news, not the entire internet.
- Hindi/Marathi OCR and scam-language detection have not been fully validated.
- A missing match or low detector score does not prove truth or authenticity.

## Build locally

From this directory:
```powershell
.\gradlew.bat clean testDebugUnitTest lintDebug assembleDebug
```
or
```bash
./gradlew clean testDebugUnitTest lintDebug assembleDebug
```

Build with a local API:
```bash
./gradlew -PPRISM_API_BASE_URL=http://10.0.2.2:8000 assembleDebug
```
For a physical Android device, use a reachable LAN address during development. Remote endpoints must use HTTPS.

## Hosted deployment

See `../../docs/CLOUD_DEPLOYMENT.md`. The deployment workflow builds a configured APK after Cloud Run reports a healthy endpoint. This GitHub repository is the source and build system; it is not the persistent model server.