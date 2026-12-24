# PRISM QuickLens — TrustAI citizen media-checking assistant

**HackNova'27 2.0 · TrustAI · Problem Statement 4.3**

PRISM helps citizens pause and inspect suspicious messages and media before acting. It combines an offline-first Android trust lens, on-device Gemini Nano visual Q&A (where supported), a synthetic-only image/video/audio artifact screen, published fact-check references and opt-in public-web visual matching.

## What the prototype implements

- **Text scams:** on-device English scam/manipulation signal assessment, with optional published claim-check references through the configured FastAPI service.
- **Screen and image understanding:** one-frame Android MediaProjection capture after explicit consent; OCR text is returned for local text assessment and the captured image is passed to the media lab for visual reasoning.
- **Gemini-style visual Q&A:** the Android ML Kit Prompt API sends selected images or up to eight sampled video frames to Gemini Nano on-device. If the device does not support it or AICore is unavailable, PRISM says so; it does not silently upload the media.
- **Image, video and audio screens:** server-side forensic feature models trained only on procedurally generated illustrations, animation and generated TTS. These identify manipulation-like artifacts only within a narrow synthetic domain; they are not reliable general-purpose deepfake detectors.
- **Reverse visual matching:** optional Google Cloud Vision Web Detection for matching pages, images and visually similar references; video search samples four keyframes from the first 30 seconds. Separate consent is required because selected media is sent to an external provider.
- **Responsible output:** outputs are signals and uncertainty, not definitive “real/fake” claims. Feature contributions, held-out metrics, before/after subgroup gaps, data policy, privacy controls, model card and red-team plan are published.

## Training-data policy

The problem statement prohibits real personal data. Training therefore uses only generated non-identifiable illustrated avatars, generated animated clips and eSpeak/eSpeak NG text-to-speech audio (or procedural speech-like fallback signals). No real faces, voice recordings, identities, user uploads or scraped social-media clips are used for training. Real-world references enter only through opt-in published fact-check or visual-web search, not model training.

## Repository map

- Android: `apps/android/PRISMQuickLens/`
- API and media pipeline: `services/api/`
- Trained model assets and JSON model card: `services/api/models/`
- Reproducible generator/training: `services/api/training/` and `services/api/train_forensics.py`
- Metrics: `docs/EVALUATION_MULTIMODAL.md`
- Data and privacy: `docs/DATA_POLICY_AND_PRIVACY.md`
- Citizen comprehension protocol: `services/api/evaluation/COMPREHENSION_STUDY.md`
- Red-team test plan: `services/api/evaluation/RED_TEAM_PLAN.md`

## Build and test

Android (from `apps/android/PRISMQuickLens`):

```bash
gradle --no-daemon clean testDebugUnitTest lintDebug assembleDebug
```

Backend (from `services/api`):

```bash
python -m pip install -r requirements.txt
python train_forensics.py --train-per-class 300 --test-per-class 150 --seed 20261224
python -m pytest -q
```

The CI workflow installs eSpeak, retrains the synthetic models from the committed generator and runs all backend tests before packaging the Android debug APK.

## Provider configuration

- `PRISM_API_BASE_URL` is an Android Gradle property; it is blank by default. For the Android emulator, use `http://10.0.2.2:8000`.
- `PRISM_FACTCHECK_API_KEY` and `PRISM_VISION_API_KEY` are server-only secrets. Never place them in the APK or commit them.
- Set an HTTPS endpoint for a remotely reachable production build. Visual web search requires a configured Cloud Vision project/key and may incur provider quotas/charges.

## Important limitations

The image model's held-out synthetic accuracy is approximately 67% and recall is low at the chosen low-FPR threshold. Video/audio scores are high on a narrow synthetic benchmark but do not establish real-world generalization. Gemini Nano availability depends on supported Android hardware/software. Video reasoning samples frames, not every frame or audio. Public-web visual matches do not prove authenticity or origin. The citizen comprehension score and independent external red-team results are **not measured** yet; protocols are committed instead of fabricated results.