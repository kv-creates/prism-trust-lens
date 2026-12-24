# Legacy API research

The API service in services/api/ is retained for backend experimentation and historical work only. It is not used by the current PRISM QuickLens Android APK.

The current APK performs image screening, video keyframe sampling, OCR and English scam-text analysis on-device. It does not require a URL, server process, API key or network permission.

See the [on-device architecture](../architecture/system-overview.md) and [mobile model card](../MODEL_CARD_ON_DEVICE.md).