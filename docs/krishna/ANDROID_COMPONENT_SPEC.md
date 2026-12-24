# Android Component Specification

**Product:** PRISM QuickLens  
**Current implementation:** Android proof of concept

## Visual system

- Main app surfaces: warm light neutral (#F6F6F3).
- Primary action: violet (#5B55E7) with a darker gradient.
- Secondary accent: teal (#16A99A).
- Deep ink and soft borders; rounded white cards with restrained shadows.
- Floating lens uses a contrasting dark compact surface with violet/teal accent.
- Large readable headings, smaller explanatory labels and no decorative accuracy percentages.
- Keep status colour and written status together; colour is not the only signal.

## Floating contextual lens

- User-enabled, draggable PRISM bubble.
- Bubble snaps to the nearest screen edge after dragging.
- Tap opens a compact contextual action panel.
- Actions include text entry, image/screenshot input, camera, open PRISM and Inspect current screen.
- Panel placement adapts to available space near the bubble.
- Ongoing notification explains that the lens is active.
- The overlay never reads another app by itself.
- For screen inspection the bubble hides before MediaProjection consent, then returns after OCR when enabled.

## Content entry routes

1. **Selected text:** Android PROCESS_TEXT action in supported host apps.
2. **Share:** ACTION_SEND / ACTION_SEND_MULTIPLE for user-shared text or images.
3. **Image/screenshot:** user selects one item through the system picker.
4. **Paste/type:** manual text entry in PRISM.
5. **Camera:** user takes a photo through the external camera activity.
6. **Current screen:** one user-consented MediaProjection frame; ML Kit Latin OCR runs on-device.

## Screens

1. **Onboarding:** product scope, overlay permission, one-frame screen-capture consent, optional online lookup and model limits.
2. **Home:** inspection entry, history, settings and floating-lens control.
3. **Contextual panel:** lightweight overlay with direct actions and clear close affordance.
4. **Content preview:** image preview or editable text/OCR review.
5. **Analysis progress:** local model first; online lookup only when enabled and configured.
6. **Trust Card:** separate scam-risk, published claim checks, media-authenticity and provenance states.
7. **History:** locally stored text previews and scan outcomes; delete individual records or clear history.
8. **Privacy settings:** optional published fact-check lookup, floating-lens toggle and history controls.

## Trust Card contract

- Scam-risk level: LOW_RISK / MEDIUM_RISK / HIGH_RISK / UNVERIFIED from the offline English text classifier.
- Published claim checks: MATCHES_FOUND / NO_MATCH / UNAVAILABLE / NOT_CHECKED.
- Publisher ratings are shown as published references, not mapped to universal truth labels.
- Media authenticity: NOT_ASSESSED.
- Media provenance: NOT_CHECKED.
- No single combined fake/real score.
- Every suggested action is plain-language guidance, not a factual verification claim.

## Accessibility and language

- Label interactive controls with content descriptions.
- Use scalable text and sufficient contrast.
- Avoid tiny touch targets in the floating panel.
- The current model and OCR are English/Latin oriented; Hindi/Marathi are not validated.
