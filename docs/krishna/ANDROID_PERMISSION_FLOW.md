# Android Permission Flow

**Project:** PRISM  
**Owner:** Krishna  
**Phase:** HackNova 2027 — Phase 1

---

## Permissions PRISM requests

| Permission | Purpose | Grant method | When requested |
|---|---|---|---|
| `SYSTEM_ALERT_WINDOW` (overlay) | Display the floating lens bubble on top of other apps. | Android Settings → Special app access → Display over other apps | First launch, after onboarding |
| `MediaProjection` | Capture the screen when the user explicitly chooses screen capture. | System-provided dialog (user must tap "Start now") | At time of screen capture, only |
| `READ_MEDIA_IMAGES` / photo picker | Import an image from gallery. | Android photo picker (no permission required on modern Android) | At time of image import |
| Internet (optional) | Online deep verification. | Declared but only used when user opts in | At time of online verification |

---

## Permission flow diagram (see `diagrams/android-permission-flow.mmd`)

1. App launches → Onboarding explains permissions.
2. User taps "Enable floating lens" → system opens overlay permission settings.
3. User grants overlay → floating lens appears.
4. User taps lens → Content Selection screen.
5. If user chooses screen capture → MediaProjection system dialog → user taps Start.
6. If user shares content from another app → share intent delivers content to PRISM (no extra permission).
7. If user opts into online verification → internet used only for that scan.

---

## What PRISM does NOT do (explicit boundaries)

- **No AccessibilityService** to read other applications' screens or content.
- **No silent background screen monitoring** or recording.
- **No content accessed without user initiation** (tap lens, choose capture, or share).
- **No cloud upload by default** — online verification only when explicitly opted in.

---

## User controls

- Disable floating lens anytime via Settings toggle or Android Settings (revoke overlay permission).
- Revoke screen-capture permission anytime; PRISM does not persist a MediaProjection grant across sessions.
- Clear temporary history and delete all local data via Settings.
