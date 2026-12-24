# PRISM QuickLens — validation and evidence log

This document records automated build evidence separately from application behaviour, model quality, and release readiness. CI results apply only to the commit and workflow run named in each entry.

## Latest recorded CI snapshot

**Revision:** 0589563938c3951cc13fa31b4ca0d601615c1118  
**Workflow run:** [PRISM QuickLens CI #159](https://github.com/kv-creates/prism-trust-lens/actions/runs/51643586647)  
**Snapshot:** 25 December 2026 (Asia/Kolkata)

At the time of the repository audit:

| Check | Snapshot result | What the evidence means |
|---|---|---|
| Android unit tests | Passed | testDebugUnitTest completed successfully. |
| Android lint | Passed | lintDebug completed successfully. |
| Android debug APK | Built | assembleDebug completed successfully. |
| Debug APK artifact upload | Passed | The PRISM-QuickLens-debug artifact was uploaded. |
| Android emulator instrumentation | In progress | The workflow had not yet completed the model-load/inference instrumentation step. |
| Retained API prototype tests | Passed | The separate Python API test job completed successfully. |

**Do not describe run #159 as a full emulator/inference pass unless the linked run later shows that step completed successfully.** Check the actual job result before a submission or release that claims emulator validation.

## Previous completed run

[PRISM QuickLens CI #158](https://github.com/kv-creates/prism-trust-lens/actions/runs/51637154780), revision d159e43df69583f67bfe5fd8dca761ab9794e3ac:

- Android unit tests, lint, APK assembly, and artifact upload passed.
- Retained API prototype tests passed.
- Emulator instrumentation failed while installing the test APK; the instrumentation test body did not execute. This is not evidence that the model inference test passed.

## What CI does and does not prove

The passing build steps show that the Android source compiled, the listed unit-test task completed, lint completed, and a debug APK was packaged and uploaded for the recorded revision. The separate Python job shows that the retained API tests completed.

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
