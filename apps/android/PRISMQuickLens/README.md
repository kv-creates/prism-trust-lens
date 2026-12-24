# PRISM QuickLens — Android client

Package: `com.prism.quicklens`  
Hackathon: HackNova'27 2.0 — TrustAI PS 4.3

## Media scan flow

1. The user selects or shares an image/video, or approves one Android screen frame.
2. PRISM opens the selected media locally. A video is sampled at six evenly spaced moments.
3. The full image/frame is checked by the AI-generated image model.
4. ML Kit finds visible faces locally. Up to two face crops per frame are checked by the face-manipulation model.
5. ML Kit OCR reads visible text, then the bundled English scam-signal model checks the wording.
6. PRISM shows a short, human-readable result instead of a technical model report.

No user prompt or manual text entry is required for photo/video scans.

## Offline models

| Component | Task | Runtime |
|---|---|---|
| Detectra v3 | AI-generated image screening | ONNX Runtime Android |
| Deep-Fake Detector v2 | Face manipulation screening on detected face crops | ONNX Runtime Android |
| ML Kit face detection | Find face regions for the face model | Bundled on-device ML Kit |
| ML Kit text recognition | Read text in images/video frames | Bundled on-device ML Kit |
| `scam_model.json` | English scam-wording signals | Kotlin implementation |

Both vision weights are downloaded at build time from pinned Hugging Face revisions, verified against their SHA-256 digests, and bundled into the APK. The app does not download models or connect to a server while scanning.

The Android manifest removes Internet and network-state permissions. The scan runs on CPU through ONNX Runtime; there is no cloud inference key or server dependency.

## Build

```bash
gradle --no-daemon clean testDebugUnitTest lintDebug assembleDebug connectedDebugAndroidTest
```

The Android instrumentation test loads both bundled vision models and executes inference on an Android emulator. GitHub Actions uploads the debug APK after successful build/test/lint steps and runs the emulator regression test as an additional gate.

## Product behaviour

- Floating lens and one-time Android-authorized screen capture.
- Photo/video picker and Android share-sheet entry points.
- AI-image and face-manipulation screening.
- Multi-frame video inspection.
- Offline OCR and text scam-signal checks.
- Plain-language findings with practical next steps.
- Local-only media handling; no automatic upload.

See [docs/MODEL_CARD_ON_DEVICE.md](../../../docs/MODEL_CARD_ON_DEVICE.md) for model sources, licenses and the inference contract.
