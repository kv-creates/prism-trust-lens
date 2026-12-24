# Historical API integration notes

> **Superseded.** The current Android delivery no longer integrates a remote or local API. These notes are kept for historical planning context only.

The active design is offline-first: bundled TFLite image screening, local video keyframe sampling, bundled ML Kit OCR and the Kotlin scam-text model. No API URL, upload flow or online fact-check fallback is present in the Android APK.

See [the current architecture](../architecture/system-overview.md) and [the Android client guide](../../apps/android/PRISMQuickLens/README.md).