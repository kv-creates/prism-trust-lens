# Android User Journey

**Product:** PRISM QuickLens  
**Current build:** offline-first English scam-signal proof of concept

## First-time setup

1. Install and open PRISM.
2. Review onboarding and go to Home.
3. Enable the floating lens and grant Android's Display over other apps permission.
4. Return to the source app or page.

## Inspect text or an image

1. Tap the PRISM bubble to open the contextual panel.
2. Choose a text, share, image/screenshot or camera route; selected text can also be sent through Android's PROCESS_TEXT action in supported apps.
3. For images, PRISM previews the item and runs bundled Latin OCR on-device.
4. Review or edit the extracted text.
5. Choose Check text to run the offline English scam/manipulation signal model.
6. Review the Trust Card and its separate result dimensions.

## Inspect the current screen

1. Open the page or app containing the content.
2. Tap the floating PRISM bubble and select Inspect current screen.
3. Approve Android's MediaProjection consent prompt.
4. PRISM captures one visible frame. The bubble hides during capture so it does not cover the content.
5. ML Kit OCR extracts visible text on-device.
6. Review the OCR output and choose whether to analyse it.
7. The floating lens returns when OCR finishes if the user has left it enabled.

This is one-frame OCR, not full-page scrolling or continuous screen understanding.

## Optional online lookup

- In Settings, enable Optional published fact-check lookup if the build has a configured API URL.
- Offline assessment always runs first.
- When enabled, reviewed text (up to 5,000 characters) can be sent to the configured FastAPI endpoint for published fact-check references.
- Publisher ratings are displayed as reported; no result does not mean true.
- Without a configured URL/key, the online control stays disabled or returns an unavailable state.

## What the current build assesses

- **English text:** TF-IDF + Logistic Regression scam/manipulation signals.
- **Image/screen input:** OCR extracts visible text, then the same English model assesses that text.
- **Optional claim context:** published fact-check references when online lookup is configured and enabled.

## What is not assessed

- Pixel-level image/video/audio deepfake authenticity.
- Voice cloning or speaker identity.
- Content Credentials/provenance.
- General visual reasoning over arbitrary screen elements.
- Hindi/Marathi model performance.

A low scam signal is not proof of truth or safety. A no-match result is not proof of truth.
