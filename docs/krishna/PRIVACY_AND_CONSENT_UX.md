# Privacy and Consent UX

**Product:** PRISM QuickLens  
**Current implementation:** Android offline-first proof of concept

## Privacy principles

- **User controlled:** each item is selected, shared or typed by the user.
- **No silent monitoring:** no background screen reading, window scraping or clipboard polling.
- **No AccessibilityService:** PRISM does not read the accessibility tree of other applications.
- **Local analysis:** selected images are processed with on-device OCR; extracted text is assessed by the on-device English model.
- **No automatic upload:** the current Android scan flow does not send text or images to a server.
- **Honest scope:** the FastAPI service is a separate scaffold and is not connected to the Android scan flow.

## What is stored

- Scan history stores the scan type, a text preview (truncated to 100 characters), result state, scam-risk level, score field and timestamp in a local Room database.
- App settings are stored locally using Jetpack Preferences DataStore.
- The app does not retain image attachments in scan history.
- Text previews may contain information the user scanned; history is local and should be cleared on shared devices.

## User controls currently implemented

- **Floating lens:** enable/disable from Home or Settings; Android's Display over other apps permission is required.
- **Scan history:** delete individual records and clear all history.
- **Offline mode:** the current build keeps offline assessment enabled; online mode is not connected.
- **App data deletion:** Android system app-storage controls can be used to clear all app data. A separate in-app “delete all data” flow is not implemented.

## Consent points

1. **Onboarding:** explains the current scope, local OCR/model processing, stored history and overlay permission.
2. **Overlay permission:** user grants Display over other apps in Android Settings before the floating lens appears.
3. **Selected text:** user selects text and invokes PRISM from Android's PROCESS_TEXT action in supported apps.
4. **Share:** user explicitly invokes Share and chooses PRISM.
5. **Image/screenshot:** user selects one item through the system picker.
6. **Camera photo:** user launches the camera capture flow and confirms a photo.
7. **Online verification:** not available in the current Android UI. The backend scaffold returns UNVERIFIED until an evidence provider is connected.

## Transparency

- The Trust Card identifies the scam-risk signal separately from media authenticity, claim credibility and provenance.
- Unchecked dimensions remain NOT_CHECKED / NOT_ASSESSED.
- No invented accuracy numbers or truth scores are shown.
- No content is silently scanned or uploaded by the current Android scan flow.
