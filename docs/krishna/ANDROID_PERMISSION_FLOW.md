# Android Permission Flow

**Project:** PRISM QuickLens  
**Owner:** Krishna — Android + offline model  
**Phase:** HackNova'27 2.0 — TrustAI PS 4.3

## Permissions and entry points in the current build

| Capability | Android mechanism | Permission / consent | Current status |
|---|---|---|---|
| Floating lens | `TYPE_APPLICATION_OVERLAY` | User grants **Display over other apps** in Android Settings | Implemented |
| Keep the lens available | Foreground service using `specialUse` | `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_SPECIAL_USE`; ongoing notification; user enables the lens | Implemented |
| Selected text | `ACTION_PROCESS_TEXT` | Android's own text-selection menu; supported apps only | Implemented |
| Shared text or image | `ACTION_SEND` / `ACTION_SEND_MULTIPLE` | User invokes Share and chooses PRISM; Android grants URI access | Implemented |
| Image or screenshot | System content picker via `GetContent` | User chooses a specific image; no broad gallery permission is needed | Implemented |
| Camera photo | `TakePicture` + FileProvider | User launches the external camera app | Implemented |
| Internet | Declared for the API boundary | No content is uploaded by the current Android scan flow | API scaffold only |
| Live screen capture | MediaProjection | A system consent dialog would be required | Not implemented |

## Actual permission flow

1. User opens PRISM and enables the floating lens.
2. PRISM opens Android's **Display over other apps** settings when needed.
3. After permission is granted, PRISM starts its user-visible overlay foreground service and shows an ongoing notification.
4. User taps the bubble. A compact contextual action panel appears.
5. The user chooses paste/type text, chooses an image/screenshot, or opens the full PRISM app.
6. For selected text, the user selects text in the source app and chooses PRISM from Android's text-selection toolbar. Apps that do not expose this action can use Share or copy/paste.
7. The user reviews OCR text, then starts the local English scam-signal assessment.

## Privacy boundaries

- No AccessibilityService.
- No hidden window scraping or automatic screen reading.
- No silent clipboard polling.
- No automatic upload of text or images from the Android app.
- Images are used as user-selected OCR input; OCR does not authenticate image pixels.
- Scan history stores a short text preview and result locally. The user can delete individual records or clear history.

## Foreground service declaration

The floating overlay is declared as a `specialUse` foreground service because it is a user-enabled, persistent, visible overlay rather than a data-sync task. The manifest includes a subtype description. If distributing through Google Play, the matching special-use declaration must also be completed and reviewed in Play Console.

## Explicitly not implemented

MediaProjection screen capture is not part of this build. The UI does not claim that PRISM can inspect a live screen automatically.
