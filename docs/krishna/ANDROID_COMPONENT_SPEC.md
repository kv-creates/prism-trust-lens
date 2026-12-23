# Android Component Specification

**Product:** PRISM QuickLens  
**Current implementation:** Android proof of concept

## Visual system

- Dark graphite/navy surfaces: `#0B1220`, `#111827`, `#14243A`.
- Controlled cyan/teal accent: `#06B6D4`, `#67E8F9`.
- Rounded surfaces, clear spacing, restrained borders and gradients.
- Large, readable headings; smaller explanatory labels; no accuracy percentages.
- Touch targets designed around Android's standard 48dp guidance.

## Floating contextual lens

- User-enabled, draggable PRISM bubble.
- Bubble snaps to the nearest screen edge after dragging.
- Tap opens a compact contextual action panel with a short entrance/exit motion.
- Actions: paste/type text, choose image/screenshot, open PRISM.
- Panel placement adapts above or below the bubble to avoid the lower screen edge.
- Ongoing notification explains that the lens is active.
- The overlay never reads another app's content by itself.

## Content entry routes

1. **Selected text:** Android `PROCESS_TEXT` action from the text-selection toolbar. Availability depends on the source app.
2. **Share:** `ACTION_SEND` / `ACTION_SEND_MULTIPLE` for user-shared text or image.
3. **Image/screenshot:** user selects one item through the system content picker.
4. **Paste/type:** manual text entry in PRISM.
5. **Camera:** user takes a photo using the external camera activity.

Live screen capture is not implemented. There is no AccessibilityService.

## Screens

1. **Onboarding:** product scope, consent, offline behaviour, current model limits and permission explanation.
2. **Home:** primary inspection action, history, settings and floating lens control.
3. **Contextual panel:** lightweight overlay with direct actions and clear close affordance.
4. **Content preview:** image preview or editable text/OCR review.
5. **Local assessment:** on-device OCR or English scam-signal model; no invented stages.
6. **Trust Card:** separate scam-risk, media-authenticity, claim-credibility and provenance states.
7. **History:** locally stored text previews and scan outcomes; delete individual records.
8. **Privacy settings:** offline-only mode for this build, floating lens toggle and clear history.

## Trust Card contract

- Scam-risk level: LOW_RISK / MEDIUM_RISK / HIGH_RISK / UNVERIFIED.
- Overall state remains UNVERIFIED unless the configured assessment supports a stronger supported state; medium/low scam risk does not imply factual verification.
- Media authenticity, claim credibility and provenance are explicitly shown as NOT_ASSESSED / NOT_CHECKED unless a real engine returns a status.
- No single combined fake/real score.
- Every suggested action is plain-language guidance, not a claim that the content has been fact-checked.

## Accessibility

- Label interactive controls with content descriptions.
- Keep visual status and written status together; colour is not the only signal.
- Use scalable text and sufficient contrast.
- Avoid tiny touch targets in the floating panel.
- The current UI is English-only; translations and language-specific evaluation remain future work.
