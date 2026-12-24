# PRISM QuickLens — Android client

Package: `com.prism.quicklens`  
Hackathon: HackNova'27 2.0 — TrustAI PS 4.3

## Media scan flow

1. Choose/share an image or video, or approve one screen capture.
2. PRISM extracts readable text locally with ML Kit OCR.
3. Approve the one-time scan and run the automatic analysis. No question or prompt is required.
4. When a local PRISM server is configured, the app sends the selected media and OCR context to `POST /v1/scan/{image|video}`.
5. The report keeps model scores, provenance, public evidence and limitations separate.

## Connect the free local server

1. Start the API on your computer using `deploy/local/start-prism.ps1` (Windows) or `deploy/local/start-prism.sh` (macOS/Linux).
2. Keep the phone and computer on the same trusted Wi-Fi.
3. Open **Privacy & settings → Your local AI server**.
4. Enter the LAN address printed by the startup script, e.g. `http://192.168.1.5:8000`.
5. Tap **Test connection**, then **Save server**.

The saved address can be changed in the app; rebuilding the APK is not required. No cloud account or model-provider API key is required. The computer must remain on while scanning. See [the local server guide](../../deploy/local/README.md).

## Implemented client features

- Draggable floating lens and contextual action panel.
- Android PROCESS_TEXT and ACTION_SEND entry points.
- System image/video picker and one-frame MediaProjection capture after Android consent.
- On-device ML Kit OCR; no cloud OCR dependency.
- Automatic OCR context extraction and no typed prompt in the media lab.
- One-time consent gate before online media upload.
- Local offline English text scam-signal screening.
- No AccessibilityService or hidden continuous screen reading.

## Important limits

- Screen inspection captures one visible frame, not an entire scrollable page or continuous history.
- Imager-1-Pro screens AI-generated images; its upstream metrics are not independent PRISM results.
- GPTTrace v8 screens fully AI-generated videos, not classic face swaps, voice cloning or lip-sync. CPU inference is slow.
- Audio/voice-clone analysis is not enabled.
- isGenAI and GDELT provide clues, not proof; GDELT does not index the entire internet.
- Hindi/Marathi OCR and scam-language detection are not fully validated.
- A missing match or low detector score does not prove truth or authenticity.

## Build locally

```powershell
.\gradlew.bat clean testDebugUnitTest lintDebug assembleDebug
```

or

```bash
./gradlew clean testDebugUnitTest lintDebug assembleDebug
```
