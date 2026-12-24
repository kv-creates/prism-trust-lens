# PRISM QuickLens — validation and evidence log

This page separates build evidence from runtime claims. A successful APK build does not prove that every device, file type, manipulation, or model prediction is correct.

## Recorded CI evidence

**Baseline revision:** merge commit d159e43df69583f67bfe5fd8dca761ab9794e3ac  
**Recorded:** 24 December 2026  
**Workflow run:** [PRISM QuickLens CI #51637154780](https://github.com/kv-creates/prism-trust-lens/actions/runs/51637154780)

| Check | Recorded result | Evidence |
|---|---|---|
| Android unit tests | Passed | testDebugUnitTest completed successfully |
| Android lint | Passed | lintDebug completed successfully |
| Android debug APK | Built | assembleDebug completed successfully |
| APK artifact upload | Passed | PRISM-QuickLens-debug artifact uploaded |
| Retained API prototype tests | Passed | Python pytest job completed successfully |
| Android emulator instrumentation | **Not completed** | Emulator test-APK installation failed before tests executed; zero instrumentation tests ran |

The failed emulator step is an infrastructure/test-install failure in the recorded hosted run. It must not be represented as a passing on-emulator inference test. The instrumentation source test remains in:

apps/android/PRISMQuickLens/app/src/androidTest/kotlin/com/prism/quicklens/ml/OfflineMediaDetectorInstrumentedTest.kt

## What the automated build proves

The recorded CI run demonstrates that, at the baseline revision:

- Gradle resolved the Android project and pinned model assets.
- The Kotlin unit-test task completed.
- Android lint completed.
- A debug APK was assembled.
- The resulting debug APK was uploaded as a GitHub Actions artifact.
- The separate API prototype's Python tests completed.

It does **not** establish independent detector accuracy, false-positive/false-negative rates, fairness, production readiness, or successful emulator execution.

## Artifact availability

The workflow artifact is named PRISM-QuickLens-debug. GitHub Actions artifacts are temporary (the workflow retention is 14 days) and may expire. Open the [workflow run](https://github.com/kv-creates/prism-trust-lens/actions/runs/51637154780) and use its Artifacts section while it remains available.

The artifact is a **debug APK**, not a signed Play Store release.

## Reproduce locally

From apps/android/PRISMQuickLens with JDK 17, Android SDK 34, and Gradle 8.7:

~~~bash
gradle --no-daemon clean testDebugUnitTest lintDebug assembleDebug
gradle --no-daemon connectedDebugAndroidTest
~~~

The connected test requires a compatible Android emulator or physical device with USB debugging enabled. For model-load proof, confirm that the instrumented test reports execution of both local ONNX sessions rather than relying solely on compilation.

## Required pre-release checks

- [ ] Capture real screenshots from the current app on an Android device.
- [ ] Run the model-load/inference instrumentation test on a supported device or emulator.
- [ ] Verify the merged manifest has no Internet or network-state permissions.
- [ ] Test photo, video, face-crop, OCR, overlay, screen-consent, share-sheet, and history-clear flows on physical Android hardware.
- [ ] Evaluate precision, recall, F1, false-positive rate, false-negative rate, calibration, and subgroup behavior on a consented, representative, held-out dataset.
- [ ] Publish dataset provenance and document the license/consent basis for every evaluation asset.
- [ ] Confirm a release APK's signing, ABI coverage, install size, and upgrade path.

No benchmark metric should be added to the project README until PRISM has measured it on an independent evaluation set and documented the dataset and protocol.
