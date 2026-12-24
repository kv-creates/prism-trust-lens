# Android Permission Flow

**Project:** PRISM QuickLens  
**Owner:** Krishna — Android + offline model  
**Phase:** HackNova'27 2.0 — TrustAI PS 4.3

## Permissions and entry points

| Capability | Android mechanism | Permission / consent | Current status |
|---|---|---|---|
| Floating lens | TYPE_APPLICATION_OVERLAY | User grants Display over other apps in Android Settings | Implemented |
| Keep the lens available | Foreground service using specialUse | Foreground-service permissions and ongoing notification; user enables the lens | Implemented |
| Selected text | ACTION_PROCESS_TEXT | Android text-selection menu; supported apps only | Implemented |
| Shared text or image | ACTION_SEND / ACTION_SEND_MULTIPLE | User invokes Share and chooses PRISM | Implemented |
| Image/screenshot | System content picker via GetContent | User chooses one image; no broad gallery permission | Implemented |
| Camera photo | TakePicture + FileProvider | User launches camera capture flow | Implemented |
| Current-screen inspection | MediaProjection + ScreenCaptureService | Android system consent for each capture session; media-projection foreground-service type | Implemented; one visible frame |
| Optional online evidence | INTERNET + configured API base URL | User enables published fact-check lookup; provider key stays server-side | Implemented in client |

## Actual screen-capture flow

1. User enables the floating lens and grants overlay permission.
2. User switches to the app or page they want to inspect.
3. User taps the floating PRISM bubble and selects Inspect current screen.
4. PRISM hides the floating bubble so it is not included in the frame.
5. A transparent consent activity launches Android's MediaProjection system dialog while the source app remains visible.
6. After consent, ScreenCaptureService captures one visible display frame.
7. Bundled ML Kit Latin OCR extracts readable text on-device.
8. The user reviews the text and chooses whether to analyse it.
9. After OCR returns, the floating lens is restored if its saved setting is enabled.

The feature does not capture a full scrollable page, continuously monitor the display or expose protected/secure content. The bitmap is not uploaded.

## Other content routes

- PROCESS_TEXT for compatible selected-text actions.
- Share sheet for user-selected text or images.
- System picker for a user-selected image/screenshot.
- Camera photo through the external camera activity.
- Manual paste/type.

## Privacy boundaries

- No AccessibilityService.
- No hidden window scraping or automatic screen reading.
- No silent clipboard polling.
- OCR and the offline model run on-device.
- Only reviewed text can be sent to the optional API, and only after online lookup is enabled.
- Scan history stores a short preview and result locally; the user can delete individual records or clear history.

## Foreground service declaration

The floating overlay is declared as a specialUse foreground service because it is a user-enabled, persistent, visible overlay. The screen-capture service uses the mediaProjection foreground-service type. If distributing through Google Play, complete the matching special-use declaration and review the platform requirements in Play Console.
