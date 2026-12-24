# Privacy and Consent UX

**Product:** PRISM QuickLens  
**Current implementation:** Android offline-first proof of concept

## Privacy principles

- **User controlled:** content is typed, selected, shared, picked or captured only after a user action.
- **No silent monitoring:** no AccessibilityService, background window scraping or clipboard polling.
- **Local analysis first:** bundled OCR and the English scam-signal model run on-device.
- **No automatic media upload:** selected images and one-frame screen captures are not sent as image files to the backend.
- **Optional network evidence:** reviewed text is sent only when the user enables published fact-check lookup and the build has a configured API URL.
- **Honest scope:** OCR is not image authentication; no audio/video forensics or provenance validation is implemented.

## What is stored

- Scan history stores a short text preview, result state, risk level, score field and timestamp in a local Room database.
- Settings, including the online lookup opt-in, are stored using Preferences DataStore.
- Image attachments and captured screen bitmaps are not retained in scan history.
- Text previews can contain information the user chose to scan. Clear history on shared devices.
- Android system app-storage controls can clear all app data; a separate in-app full app-data deletion flow is not implemented.

## User controls

- **Floating lens:** enable/disable from Home or Settings; Android's Display over other apps permission is required.
- **Screen inspection:** Android MediaProjection system consent is requested for each capture session; the bubble hides during capture and is restored when OCR returns.
- **Online fact-check lookup:** off by default. The setting is available only when the build has a configured API URL.
- **Scan history:** delete individual records or clear all history.
- **Offline path:** remains available without internet and always runs before any optional online lookup.

## Consent points

1. **Onboarding:** explains product scope, local OCR/model processing, optional online lookup, history and permissions.
2. **Overlay permission:** user grants Display over other apps in Android Settings.
3. **Selected text:** user selects text and invokes PRISM from Android's PROCESS_TEXT action in supported apps.
4. **Share:** user explicitly invokes Share and chooses PRISM.
5. **Image/screenshot:** user selects one item through the system picker.
6. **Camera photo:** user launches the camera capture flow.
7. **Current-screen inspection:** user taps the floating lens action and approves Android's MediaProjection prompt; one visible frame is OCR'd on-device.
8. **Online lookup:** user enables the optional setting; only reviewed text (up to 5,000 characters) is sent to the configured PRISM API.

## Transparency

- The Trust Card identifies the local scam-risk signal separately from published fact-check references, media authenticity and provenance.
- no_match does not mean true; unavailable does not change the local score.
- Unchecked dimensions remain NOT_CHECKED / NOT_ASSESSED.
- Synthetic classifier metrics are not real-world accuracy estimates.
- No content is silently scanned or automatically uploaded.
