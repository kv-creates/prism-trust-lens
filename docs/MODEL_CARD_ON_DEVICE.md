# PRISM on-device model card

## Scope

This card describes the experimental image classifier bundled in PRISM QuickLens Android. It is a screening component, not a general-purpose authenticity verifier.

## Upstream model

- Repository: juandaram/deepfake-detector on Hugging Face
- Pinned source revision: bd7fe53
- Reported architecture: ResNet50, TensorFlow Lite model format (`.tflite`)
- Reported input: RGB 128×128 image
- Reported preprocessing: convert RGB, resize 128×128, divide pixel values by 255
- Reported output: a scalar sigmoid score interpreted by the model card as the REAL-class score
- License: MIT, as stated by the upstream model card

PRISM executes the `.tflite` file with the standalone LiteRT 2.4.1 Android runtime using its CPU `Interpreter` API and converts the real-class output to an experimental fake-like signal using 1 - realScore.

## Android runtime compatibility

The shipped APK uses `com.google.ai.edge.litert:litert:2.4.1`. The previous TensorFlow Lite 2.16.1 runtime did not support the model's `FULLY_CONNECTED` built-in operator version 12, which prevented Interpreter creation. LiteRT is the maintained successor to TensorFlow Lite and keeps the CPU Interpreter API source-compatible. The Android CI emulator test loads this exact asset and executes inference.

## Upstream-reported evaluation

The upstream model card reports approximately 84% validation accuracy and five training epochs. It explicitly warns that the model may be biased toward the FAKE class and works best with images similar to its training dataset.

These are upstream-reported metrics, not PRISM benchmark results. PRISM has not independently reproduced them, calibrated the score, measured subgroup performance or evaluated robustness against current generators, social-media recompression, screenshots, crops, filters or adversarial edits.

## PRISM interpretation

The app surfaces the numeric output as a fake-like model score, not confidence and not a calibrated probability.

- Scores at or above 65% are described as an elevated experimental signal.
- Scores between 35% and 65% are described as mixed.
- Scores below 35% are described as no elevated signal from this model.

Those display bands are conservative UI heuristics, not thresholds validated by the upstream authors or PRISM research.

A lower score does not establish that an image is authentic. A higher score does not establish that it is generated or manipulated. Results should be checked against a trusted original source and independent evidence.

## Video use

PRISM applies the image classifier to up to six sampled frames from the first 90 seconds of a video. The classifier was not designed or evaluated as a temporal video model. Its mean frame score is not a video authenticity probability. No face-swap, lip-sync, audio or voice-clone detector is included.

## Privacy and licensing

The model is bundled in the APK after a build-time download from the pinned upstream revision. Inference is performed on-device. The app's manifest does not request Internet access, and selected media is not uploaded by the shipped Android app.
