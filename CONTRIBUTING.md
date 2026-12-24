# Contributing to PRISM QuickLens

Thank you for helping improve PRISM. The project is an Android proof of concept for privacy-preserving, on-device media screening. Changes should preserve that scope and communicate uncertainty accurately.

## Before opening a pull request

1. Read the root README, current Android module README, model card, privacy policy, and validation record.
2. Open an issue or discussion for substantial changes to the scan pipeline, permissions, model weights, or data policy.
3. Keep pull requests focused and explain the user-visible effect, implementation details, and verification performed.
4. Do not include private user media, credentials, API keys, or non-redistributable datasets.

## Local checks

Use JDK 17, Android SDK 34, and Gradle 8.7.

~~~bash
cd apps/android/PRISMQuickLens
gradle --no-daemon clean testDebugUnitTest lintDebug assembleDebug
~~~

For changes to model loading or preprocessing, also run the connected instrumentation test on a compatible Android emulator or physical device:

~~~bash
gradle --no-daemon connectedDebugAndroidTest
~~~

For changes under services/api/, install its requirements and run the backend tests from that module.

## Model and dataset changes

A pull request that adds or changes a model must include:

- Upstream model repository and immutable revision/commit.
- The exact model file path and SHA-256 digest.
- Upstream weight-license declaration and retained notices.
- Intended task, input/output contract, preprocessing, and score semantics.
- Known limitations and upstream metrics clearly attributed to the publisher.
- Independent PRISM evaluation results, if any, including dataset provenance, split methodology, precision, recall, F1, false-positive rate, false-negative rate, and subgroup analysis.
- Confirmation that no model score is presented as proof of authenticity.

Do not add model weights or evaluation media to the repository unless their redistribution rights are clear and documented. Prefer build-time retrieval from pinned immutable revisions with integrity verification.

## Privacy and security requirements

- Do not add network access to the Android media path without an explicit design review and updated privacy documentation.
- Do not upload user-selected media, OCR output, screenshots, or face crops by default.
- Preserve Android's explicit screen-capture consent.
- Do not add continuous screen recording or AccessibilityService-based content collection without a separately reviewed user-consent design.
- Avoid logging raw media, OCR text, personal data, or model input tensors.
- Add tests for permission and data-retention changes.

## Documentation and review

Update the README and the appropriate model/privacy/architecture documents whenever behavior changes. Clearly distinguish implemented functionality from planned functionality and research prototypes. Never describe mockups as screenshots or upstream metrics as PRISM measurements.

Pull requests should include a concise test summary and disclose any test that could not be run.
