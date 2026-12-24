# PRISM API — retained research prototype

This FastAPI service is retained for backend experimentation and tests. **It is not used by the current Android app.** The shipped APK does not call this service, does not request Internet permission and does not upload selected media.

The active Android architecture is local: bundled TFLite image screening, sampled video keyframes, bundled ML Kit OCR and a local English scam-text model. GitHub Pages hosts only static site files.

See the repository root README and docs/architecture/system-overview.md for the current delivery architecture.