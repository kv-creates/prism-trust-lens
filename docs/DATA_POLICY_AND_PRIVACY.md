# PRISM data policy and privacy safeguards

## Android runtime data flow

The shipped Android client is offline-only:

- No Internet or network-state permission is declared in the Android manifest.
- Selected images, videos, screenshots and extracted OCR text stay on the device.
- The TFLite image classifier, ML Kit OCR and English scam-signal model run locally.
- The app does not upload media, contact a model provider, run remote inference or require an API key.
- Android system consent is required before one-frame screen capture. A separate PRISM confirmation starts a selected-media scan.
- Raw media is not added to scan history. Text previews and risk summaries may be stored locally by the app's history feature.

The user can delete local scan history in Privacy & Settings. The floating lens is opt-in and does not use an AccessibilityService or continuous screen recording.

## Bundled models and training data

### Experimental image classifier

- Upstream: juandaram/deepfake-detector on Hugging Face
- Pinned source revision: bd7fe53
- Model format: TensorFlow Lite, ResNet50, RGB input 128×128, float32, normalized to [0, 1].
- Output: scalar real-class score; PRISM reports 1 minus that value as an experimental fake-like score.
- License: MIT (per upstream model card).
- Upstream model-card metrics: approximately 84% validation accuracy after five training epochs. The same card warns the model may be biased toward the FAKE class and works best on images similar to its training dataset.
- PRISM has not independently reproduced the results, audited the upstream dataset, calibrated the score or validated it across current image generators and image transformations.

The score is not a calibrated probability. It must not be presented as proof of authenticity or manipulation, and a low score must never be turned into a "real" verdict.

### Video

The image classifier is applied to up to six sampled keyframes from the first 90 seconds of a selected video. The model was not documented as a temporal video detector and PRISM does not claim it detects face swaps, lip-sync, audio manipulation or synthetic video sequences. Frame averages are experimental screening summaries only.

### OCR and scam text

- ML Kit's bundled Latin OCR runs locally.
- The existing scam_model.json model runs locally in Kotlin and screens English wording patterns.
- Text-risk output is not fact verification. Non-English performance is not validated.

## Build-time model download

The Android Gradle build downloads the pinned model asset from the upstream Hugging Face repository revision bd7fe53 when the asset is not already present. This is a build-time dependency only; the downloaded file is bundled into the APK. The installed app does not fetch model weights or call network services at runtime.

## Static website

GitHub Pages serves static site files only. It has no inference endpoint, does not receive user media and does not host PRISM model execution.
