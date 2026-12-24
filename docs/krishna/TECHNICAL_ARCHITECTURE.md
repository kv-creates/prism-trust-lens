# Historical technical architecture notes

> **Superseded by the Android on-device architecture.** The API-first design below is no longer the delivery path.

The shipped Android app now performs image and sampled-video-frame screening locally with a bundled TensorFlow Lite model, extracts visible text with bundled ML Kit OCR, and screens English scam wording with the bundled Kotlin model. There is no server URL, API client, media upload or Internet permission in the app.

The services/api/ code is separate research-only backend material. GitHub Pages serves static HTML/CSS only.

See [the current architecture](../architecture/system-overview.md) and [the mobile model card](../MODEL_CARD_ON_DEVICE.md).