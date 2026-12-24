# PRISM QuickLens — Android client

Package: com.prism.quicklens  
Hackathon: HackNova'27 2.0 — TrustAI PS 4.3

## Runtime flow

1. Choose or share an image/video, or approve one screen frame through Android's system capture dialog.
2. Decode the selected media locally. Videos are sampled at up to six evenly spaced keyframes within the first 90 seconds.
3. Run the bundled `.tflite` image model with the LiteRT 2.4.1 CPU Interpreter on an image or on each sampled video frame.
4. Run bundled ML Kit OCR on the same frames.
5. Run the bundled English scam-signal model against extracted text. No prompt or typed query is needed for media scanning.
6. Show the experimental media score, extracted-text risk signals and unverified items separately.

**The APK has no Internet permission.** It does not send media, screenshots or OCR text to a server. GitHub Pages is a static project site and is not involved in inference.

## Models

- prism_ai_image_detector.tflite: downloaded at Android build time from the pinned upstream revision bd7fe53, then packaged into the APK. Runtime inference is on-device.
- ML Kit bundled Latin text recognition: offline OCR.
- scam_model.json: bundled English text-signal classifier implemented in Kotlin.

The image model is experimental. The upstream model card reports about 84% validation accuracy after five training epochs and warns about fake-class bias. PRISM has not independently reproduced those metrics. Its score is a screening signal only, not an authenticity probability or proof.

Video support is keyframe screening with an image model. It is not a temporal deepfake detector; face swaps, lip-sync, voice clones and audio analysis are not covered.

## Build

From this directory:

    gradle --no-daemon clean testDebugUnitTest lintDebug assembleDebug connectedDebugAndroidTest

The Gradle preBuild task fetches the pinned `.tflite` asset only when it is missing or invalid. The model is included in the generated APK; no download occurs during scanning. CI boots an Android 14 emulator, creates the LiteRT Interpreter, and executes a model inference as a regression test for operator compatibility.

## Features

- Floating lens and one-time system-authorized screen capture.
- Android share-sheet entry points and image/video picker.
- On-device OCR and text scam-signal scoring.
- Bundled LiteRT 2.4.1 image screening and sampled video-frame screening.
- Local-only media consent and reports.
- No API endpoint, network permission, cloud provider key or remote inference dependency.

## Limitations

- Screen inspection captures one frame, not an entire scrollable page or continuous history.
- Low image-model scores do not prove authenticity; high scores do not prove manipulation.
- Video reports are frame-level only; temporal consistency is not modeled.
- Source provenance, public news and published fact-checks are not queried offline.
- The English scam-text model and Latin OCR are not validated for Hindi/Marathi.
- Audio/voice-clone analysis is not enabled.
