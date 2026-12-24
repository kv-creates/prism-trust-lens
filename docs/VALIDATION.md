# PRISM QuickLens — validation and evidence log

This document records automated build evidence separately from application behaviour, model quality, and release readiness. CI results apply only to the commit and workflow run named in each entry.

## Current main-branch validation snapshot

**Android/application revision:** fd8e9adfb29d2548a49859953668b8355624af35  
**Workflow run:** [PRISM QuickLens CI #162](https://github.com/kv-creates/prism-trust-lens/actions/runs/51646190224)  
**Snapshot:** 25 December 2026 (Asia/Kolkata)

| Check | Snapshot result | Evidence |
|---|---|---|
| Android unit tests | Passed | testDebugUnitTest completed successfully. |
| Android lint | Passed | lintDebug completed successfully. |
| Android debug APK | Built | assembleDebug completed successfully. |
| APK artifact upload | Passed | The PRISM-QuickLens-debug artifact was uploaded. |
| Retained API prototype tests | Passed | The separate Python API test suite completed successfully. |
| Synthetic holdout evaluator tests | Passed | Python tests for tests/evaluation/ completed successfully. |
| Android emulator model-load/inference test | In progress at snapshot | The emulator step had started but had not returned a final result when this record was updated. Do not claim emulator inference passed until the workflow confirms it. |

The only subsequent main-branch commit at the time of this update changes screenshot-capture documentation; it does not change Android source, model weights, or build configuration.

Check the linked workflow run for the final emulator result. A successful compile or APK upload is not equivalent to a successful ONNX inference test.

## Previous emulator attempt

[PRISM QuickLens CI #158](https://github.com/kv-creates/prism-trust-lens/actions/runs/51637154780), revision d159e43df69583f67bfe5fd8dca761ab9794e3ac:

- Android unit tests, lint, APK assembly, and artifact upload passed.
- Retained API prototype tests passed.
- Emulator instrumentation failed while installing the test APK; the instrumentation test body did not execute. This is not evidence that the model inference test passed.

## What CI does and does not prove

The passing build steps show that the Android source compiled, the listed unit-test task completed, lint completed, and a debug APK was packaged and uploaded for the recorded revision. The Python jobs show that the separate API suite and synthetic-evaluator unit tests completed.

These results do not establish:

- successful ONNX inference on every device or a completed emulator instrumentation run;
- model precision, recall, F1, calibration, or false-positive/false-negative rates on real-world media;
- fairness, robustness, or performance across demographic, language, generator, or device subgroups;
- full physical-device QA of every permission and UI flow;
- Play Store release signing, ABI coverage, or production readiness.

## Reproducing the Android checks

From apps/android/PRISMQuickLens, with JDK 17 and Android SDK 34:

~~~bash
./gradlew clean testDebugUnitTest lintDebug assembleDebug
./gradlew connectedDebugAndroidTest
~~~

The connected test requires a compatible running emulator or physical Android device. Confirm that the instrumentation test actually executed both ONNX sessions; compilation alone is not enough.

## Reproducing the separate evaluation and API tests

From the repository root, after installing pytest and the API requirements:

~~~bash
python -m pytest -q tests/evaluation
~~~

From services/api:

~~~bash
python -m pip install -r requirements.txt
python -m pytest -q
~~~

The evaluation holdout is synthetic and exploratory. It is not a representative real-world dataset and has no measured model-prediction results recorded in this repository.

## Release checklist

- [ ] Commit genuine screenshots from the current running app; do not use concept mockups as implementation proof.
- [ ] Complete the Android emulator/physical-device model-load and inference test and save its run evidence.
- [ ] Verify the merged manifest for the exact release variant and confirm the intended network permissions.
- [ ] Test photo, video, face-crop, OCR, overlay, screen-consent, share-sheet, and history-clear flows on supported physical devices.
- [ ] Evaluate both vision models on independent, appropriately licensed/consented, held-out datasets.
- [ ] Publish dataset provenance, evaluation protocol, thresholds, confusion matrices, precision, recall, F1, FPR/FNR, calibration and subgroup results.
- [ ] Generate a complete dependency/model licence inventory.
- [ ] Choose and add a root source-code licence if the project owner intends to grant reuse rights.
- [ ] Create and verify a signed release build, including package size, ABI coverage, install and upgrade behaviour.

No benchmark number should be added to the README until the corresponding PRISM evaluation has been run and documented.
