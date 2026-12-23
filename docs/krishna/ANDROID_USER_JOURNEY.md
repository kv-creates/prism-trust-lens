# Android User Journey

**Product:** PRISM QuickLens  
**Current build:** English text scam-signal proof of concept

## End-to-end flow

1. Install and open PRISM.
2. Review onboarding and go to Home.
3. Enable the floating lens; grant Android's Display over other apps permission when requested.
4. Tap the PRISM bubble. The contextual panel opens.
5. Choose one of the explicit input routes:
   - Paste/type text.
   - Select text in another app and choose PRISM from Android's text-selection toolbar.
   - Share text or an image to PRISM.
   - Choose an image or screenshot with the system picker.
6. For an image, review the preview and run bundled on-device Latin OCR.
7. Review or edit the extracted text.
8. Run the offline English scam-signal model.
9. Review the Trust Card, including dimensions that remain unassessed.
10. Return Home, inspect local history or clear it in Settings.

## What the current build assesses

- **English text:** TF-IDF + Logistic Regression scam/manipulation signal.
- **Image input:** OCR extracts visible text, then that text is assessed by the same English model.
- **Risk explanation:** model reason indicators and safe next-step guidance.

## What is not assessed by this build

- Image/video/audio deepfake authenticity.
- Voice cloning or speaker identity.
- Factual claim verification against trusted sources.
- Content credentials/provenance.
- Hindi/Marathi model performance.
- Live screen capture.

These dimensions remain visible as NOT_ASSESSED or NOT_CHECKED. A low scam signal is not a proof of truth or safety.

## Floating lens behaviour

The lens is a shortcut, not a screen-reading agent. It does not inspect the app underneath it. The user must use Android's text-selection action, Share, the picker, or manual entry to provide content.

## History and privacy

The app saves a short text preview and result locally. Individual records can be deleted; all history can be cleared from Settings. Images are not stored as history attachments.
