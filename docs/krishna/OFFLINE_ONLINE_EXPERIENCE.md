# PRISM runtime modes

> **Current behavior: offline-only Android inference.** The earlier online fallback proposal was not retained.

The Android client has one media-processing path:

- TFLite image screening runs on-device.
- Video is sampled into up to six frames and each frame is screened locally.
- Bundled ML Kit OCR and the offline English scam-text model run on-device.
- Media, screenshots and extracted text are not uploaded.
- Public news, provenance and published fact-check lookups are not queried in the offline build and remain explicitly unverified.

There is no online inference toggle, server URL setting, Gemini key or backend requirement. GitHub Pages is static-only.

See [the system overview](../architecture/system-overview.md), [data policy](../DATA_POLICY_AND_PRIVACY.md) and [Android client guide](../../apps/android/PRISMQuickLens/README.md).