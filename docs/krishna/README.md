# PRISM — Android and product design notes

This directory contains product planning, interaction specifications, permission-flow notes, mockups, and hackathon preparation documents created during PRISM's earlier design stages.

**Source of truth for the current shipped Android behavior:**
- [Root project README](../../README.md)
- [Android implementation README](../../apps/android/PRISMQuickLens/README.md)
- [On-device model card](../MODEL_CARD_ON_DEVICE.md)
- [Privacy policy](../DATA_POLICY_AND_PRIVACY.md)
- [Current architecture](../architecture/system-overview.md)

## Current app scope

The active Android build is an offline-first media screening proof of concept. It includes:

- User-enabled floating lens and contextual action panel.
- Photo/video picker and Android share-sheet entry points.
- One-frame screen capture after Android MediaProjection consent.
- Detectra v3 AI-generated-image screening.
- Deep-Fake Detector v2 face-manipulation screening on locally detected face crops.
- Up to six sampled video frames from the first 90 seconds.
- Bundled ML Kit face detection and OCR.
- Local English scam-wording screening.
- Human-readable findings and local scan history.

The app does not currently perform audio/voice-clone analysis, temporal video forensics, public fact-check search, C2PA provenance verification, reverse-image search, or validated Hindi/Marathi scam detection.

## Historical design material

The SVG files in mockups/ are conceptual mockups from an earlier iteration. They are not screenshots of the current Android application and should not be used as implementation proof in a hackathon submission.

For genuine runtime captures, follow [SCREENSHOT_CAPTURE.md](../SCREENSHOT_CAPTURE.md).

## Team ownership

The project planning material was organized around two workstreams:

- **Krishna:** Android application, overlay and permissions, offline inference integration, and app experience.
- **Paarth:** retained API research, evidence-service exploration, and evaluation/red-team planning.

The current Android module is independently buildable and does not require the backend prototype.
