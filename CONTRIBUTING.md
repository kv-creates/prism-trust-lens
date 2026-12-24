# Contributing to PRISM QuickLens

Thank you for helping improve PRISM. The active deliverable is an Android proof of concept for user-initiated, on-device media screening. Changes must preserve scope clarity, privacy safeguards, and honest uncertainty.

## Before opening a pull request

1. Read the root README, [documentation index](docs/INDEX.md), Android README, active model card, privacy policy, and validation record.
2. Keep pull requests focused. Explain the user-visible effect, technical change, and checks actually run.
3. Do not include private user media, credentials, API keys, non-redistributable datasets, or generated build outputs.
4. Keep Android runtime changes separate from the retained API prototype unless the integration is deliberately designed, reviewed, tested, and documented.

## Android checks

Use JDK 17 and Android SDK 34. The checked-in Gradle scripts bootstrap Gradle 8.7 and verify its distribution checksum.

macOS/Linux:

~~~bash
cd apps/android/PRISMQuickLens
chmod +x gradlew
./gradlew clean testDebugUnitTest lintDebug assembleDebug
./gradlew connectedDebugAndroidTest
~~~

Windows:

~~~powershell
cd apps/android/PRISMQuickLens
.\gradlew.bat clean testDebugUnitTest lintDebug assembleDebug
.\gradlew.bat connectedDebugAndroidTest
~~~

The connected test requires a compatible Android emulator or physical device. Report clearly if it cannot be executed.

## API and evaluation checks

For the retained API prototype:

~~~bash
cd services/api
python -m pip install -r requirements.txt
python -m pytest -q
~~~

For the synthetic holdout evaluator tests, from the repository root:

~~~bash
python -m pip install pytest
python -m pytest -q tests/evaluation
~~~

## Model and dataset changes

A pull request that adds or changes a model must include:

- Upstream model repository and immutable revision/commit.
- Exact model file path and SHA-256 digest.
- Upstream weight-license declaration and retained notices.
- Intended task, input/output contract, preprocessing, and score semantics.
- Known limitations, with publisher-reported metrics attributed to the publisher.
- Independent PRISM evaluation results if measured, including data provenance, held-out protocol, precision, recall, F1, FPR/FNR, calibration and relevant subgroup analysis.

Do not put model scores forward as proof of authenticity. Do not add model weights or evaluation media unless redistribution rights are clear and documented.

## Privacy and security requirements

- Do not add network access to the Android media path without an explicit design review and updated privacy documentation.
- Do not upload user-selected media, OCR output, screenshots, or face crops by default.
- Preserve Android's explicit screen-capture consent.
- Do not add continuous screen recording or AccessibilityService-based content collection without a separately reviewed consent design.
- Avoid logging raw media, OCR text, personal data, or model tensors.
- Add tests for changes to permissions and data retention.

## Documentation and review

Update README and relevant model/privacy/architecture documents whenever behaviour changes. Distinguish implemented Android functionality from the separate API prototype, archived experiments, and planned work. Never describe mockups as screenshots or upstream metrics as PRISM measurements.
