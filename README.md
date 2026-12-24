# PRISM QuickLens — automatic media trust checker

**HackNova'27 2.0 · TrustAI · Problem Statement 4.3**

PRISM is an Android trust lens for selected content. Select/share an image or video, or approve one screen capture; PRISM extracts readable text on-device and creates an evidence report without asking the user to type a prompt.

## What is implemented

- Android floating lens, selected text, share-sheet input, image/video picker and one-frame screen capture after Android consent.
- On-device ML Kit OCR and an offline English scam-signal model.
- Local API inference with Imager-1-Pro for AI-generated images and GPTTrace v8 for fully AI-generated videos.
- Provenance and public-news evidence adapters; optional provider integrations are disabled unless their server-side credentials are configured.
- Evidence-first results: unavailable or missing signals stay inconclusive and are never labelled proof of authenticity.

## Free deployment: run the models on your own computer

**No cloud hosting account, billing account, Gemini key or paid inference API is required.**

The Android app connects over your private Wi-Fi to a PRISM API running on your own Windows/macOS/Linux computer. The models execute on that computer. Run the setup script:

- Windows: `powershell -ExecutionPolicy Bypass -File .\deploy\local\start-prism.ps1`
- macOS/Linux: `bash deploy/local/start-prism.sh`

The script installs a local Python environment, CPU PyTorch, ONNX Runtime and API dependencies, then starts the server on port 8000. On the first scan, the model weights are downloaded from their public model repositories. The Android app's **Privacy & settings → Your local AI server** section lets you enter the computer's LAN URL, test it and save it. Keep both devices on the same trusted Wi-Fi and keep the computer running.

See [the local server guide](deploy/local/README.md) for setup, hardware expectations, firewall guidance and limitations. Do not port-forward this unauthenticated demo server or expose it to public networks.

## Models and limitations

| Task | Model/service | Scope |
|---|---|---|
| AI-generated images | Imager-1-Pro, Apache-2.0 weights | Image generation screening; publisher metrics are not independent PRISM results. |
| Fully AI-generated video | GPTTrace v8, CC BY-SA 4.0 weights | Temporal video screening; not classic face swaps, lip-sync or voice cloning. CPU inference can be slow. |
| Scam/manipulation text | Bundled offline English model | Signal screening only; Hindi/Marathi validation is incomplete. |
| Public context | GDELT DOC 2.0, optional Fact Check Tools | Monitored sources, not the entire internet. |
| Provenance | isGenAI adapter | Provenance/known-copy clues, not a deepfake classifier. |

GDELT and the isGenAI adapter may make outbound public-evidence requests after a user-approved scan. These are not the local model-inference host. Their availability and rate limits are outside PRISM's control.

## Privacy

- No hidden continuous screen reading and no AccessibilityService.
- One-time Android screen-capture consent and one-time media-scan consent.
- PRISM does not store raw media uploads or use user submissions for training.
- Public evidence providers have their own processing and retention policies. Review the consent text before scanning.
- Keep the local API on a trusted private network. It is a demo service without user authentication.

## Build and test

Android (from `apps/android/PRISMQuickLens`):

```bash
gradle --no-daemon clean testDebugUnitTest lintDebug assembleDebug
```

Backend (from `services/api`):

```bash
python -m pip install -r requirements.txt
python -m pip install torch==2.6.0 torchvision==0.21.0 --index-url https://download.pytorch.org/whl/cpu
python -m pip install -r requirements-inference.txt
python -m pytest -q
```

The GitHub Actions workflow runs Android build/lint/tests and backend tests, then publishes a debug APK artifact. GitHub Actions builds the APK; it does not host the model server.

See [API documentation](services/api/README.md), [model card](docs/MODEL_CARD_MULTIMODAL.md), [privacy policy](docs/DATA_POLICY_AND_PRIVACY.md) and [local deployment guide](deploy/local/README.md).
