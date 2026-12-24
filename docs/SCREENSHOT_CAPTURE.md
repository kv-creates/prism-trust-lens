# Capture genuine PRISM Android screenshots

The earlier concept mockups have been removed from the submission tree. The repository currently has no runtime captures of the Android 2.0.0 app. Add only genuine screenshots from the running app; do not substitute generated illustrations or mockups.

## Recommended screenshot set

Capture the current app on a real Android device (or a booted emulator) with test media that is synthetic or appropriately licensed.

| Filename | Screen / state | What it demonstrates |
|---|---|---|
| 01-home.png | Main PRISM screen | Current product identity and entry points |
| 02-floating-lens.png | Floating lens visible over a neutral test screen | Contextual access and user-controlled overlay |
| 03-media-selection.png | Photo/video selected in the media lab | User-selected input and preview |
| 04-image-result.png | Completed AI-image screening result | Plain-language media result |
| 05-face-result.png | Completed face-manipulation check | Separate face signal |
| 06-video-result.png | Completed video scan | Multi-frame image-model sampling |
| 07-privacy-settings.png | Privacy/settings screen | Local controls and history management |

Use only screens and capabilities present in the build being submitted. If a state is not available, omit that capture rather than inventing it.

## Capture with ADB

1. Install and open the current debug APK.
2. Navigate to the state listed in the table.
3. Connect the phone with USB debugging enabled and confirm it appears in adb devices.
4. Create the destination folder and capture the device screen:

~~~bash
mkdir -p docs/assets/screenshots
adb shell screencap -p /sdcard/prism-capture.png
adb pull /sdcard/prism-capture.png docs/assets/screenshots/01-home.png
~~~

Repeat with the appropriate filename for each screen.

For a manual capture, use the phone's normal screenshot shortcut and copy the resulting PNGs into docs/assets/screenshots/.

## Evidence hygiene

- Record device model, Android version, app version, and capture date in the image caption or this document.
- Use synthetic demo images or media with a clear redistribution license.
- Do not include private messages, phone numbers, contact names, account details, or real personal media.
- Do not alter the result text, confidence category, or status in a way that changes what the app displayed.
- Crop only status-bar clutter if necessary; retain the complete app result and context.
- Label mockups, diagrams, and generated illustrations as such. Do not call them runtime screenshots.
