# PRISM QuickLens — offline-first media trust lens

**HackNova'27 2.0 · TrustAI · Problem Statement 4.3**

PRISM QuickLens is an Android overlay and media checker for content the user explicitly selects. Its shipped Android pipeline is **on-device only**: it does not require a hosted API, cloud inference, a Gemini key, an account or a network connection to scan media.

## Android inference architecture

- **Image screening:** a bundled ResNet50 `.tflite` model executed with LiteRT 2.4.1 runs on the phone. It emits an experimental fake-like score; this score is not a calibrated probability or a forensic verdict.
- **Video screening:** PRISM samples up to six frames from the first 90 seconds and runs the image classifier on each frame. This is keyframe screening only, not a temporal video model, face-swap detector or lip-sync detector.
- **Text extraction:** bundled ML Kit OCR reads visible text from the selected image, sampled video frames or one user-approved screen capture.
- **Scam screening:** the existing bundled English text model runs on the extracted text. It reports suspicious wording patterns, not whether a claim is true.
- **Privacy:** the Android manifest has no Internet or network-state permission. The selected image/video and OCR text are not uploaded. Model weights are bundled into the APK at build time.

The app does not silently monitor the screen. Android's system screen-capture consent is required for a one-frame screen inspection, and PRISM has a separate confirmation before scanning selected media.

## Important model caveat

The image model is juandaram/deepfake-detector, distributed under MIT. Its upstream model card reports about 84% validation accuracy after five training epochs and warns that it may be biased toward flagging images as fake. PRISM has not independently reproduced those metrics. We therefore expose its output only as an experimental signal:

- A high score is a reason to verify the media independently, not proof it is fake.
- A low score is not proof that media is genuine.
- Out-of-domain, compressed, cropped, screenshotted or edited media may produce unreliable results.

See docs/MODEL_CARD_ON_DEVICE.md for the exact input/output contract and limitations.

## Build and get the APK

Open apps/android/PRISMQuickLens in Android Studio or run:

    gradle --no-daemon clean testDebugUnitTest lintDebug assembleDebug connectedDebugAndroidTest

The Gradle build downloads the pinned, MIT-licensed `.tflite` model from its immutable Hugging Face revision if the asset is not already present, validates the file header and bundles it into the APK. Android uses LiteRT 2.4.1, which supports the model's `FULLY_CONNECTED` operator version 12. A device-level emulator test creates the Interpreter and executes inference before CI uploads an APK. **This is a build-time download only.** The installed application runs inference without a network permission.

GitHub Actions runs Android unit tests, lint and APK packaging. Download the PRISM-QuickLens-debug artifact from a successful Actions run. The APK artifact is a debug build, not a Play Store release.

## Static website

The site/ directory contains only static HTML, CSS and JavaScript. The GitHub Pages workflow publishes that directory; it never hosts inference, model weights, an API or user media. Enable GitHub Pages with **Build and deployment → GitHub Actions** in repository settings.

The source repository is public. GitHub Pages serves only the static files under `site/`; it does not host model inference or receive media.

## What is not included in offline mode

- Public news search and published fact-check database lookups.
- Provenance or known-copy lookups.
- A validated temporal video detector, face-swap/lip-sync model or voice-clone detector.
- Fully validated Hindi/Marathi OCR and scam-language classification.

These capabilities are reported as not checked rather than silently replaced with fabricated evidence. The old FastAPI model server remains in services/api/ as a separate research prototype only; it is not packaged, called or required by the Android app.

## Privacy and data policy

See docs/DATA_POLICY_AND_PRIVACY.md, the Android client guide in apps/android/PRISMQuickLens/README.md and docs/architecture/system-overview.md.
