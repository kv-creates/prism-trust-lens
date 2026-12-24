# PRISM Demo Storyboard — Round 1

**Recommended duration:** 90–120 seconds  
**Use:** current Android proof of concept with a clear distinction between working features and roadmap

## 1. Open with the problem

Use a clearly labelled synthetic English message that creates urgency and asks the recipient to verify an account or make a payment. State that it is fictional and contains no real personal information.

Suggested example:

> SECURITY ALERT: Your bank account will be blocked today. Verify your account immediately using this link or your UPI access will be suspended.

Do not use a real bank, customer account, phone number, payment address or active phishing URL.

## 2. Show the contextual lens

- Open PRISM and enable the floating lens.
- Grant Android's Display over other apps permission.
- Switch to the synthetic message in another app.
- Tap the floating PRISM bubble and choose **Inspect current screen**.
- Approve Android's MediaProjection prompt.
- Explain that PRISM captures one currently visible frame, performs OCR on-device and does not monitor the app continuously.

## 3. Review the extracted content

- Show the OCR text review screen.
- Point out that OCR can miss small, stylised or obscured text.
- The user explicitly chooses whether to run the analysis.
- Also demonstrate Android's selected-text or share-sheet entry point when time allows.

## 4. Run the local assessment

- Tap **Check text**.
- Explain that the English TF-IDF + Logistic Regression model assesses scam/manipulation language signals locally.
- Show the reason indicators (for example, urgency or payment pressure).
- State that the synthetic-only model has not been validated as a real-world fraud detector.
- A LOW_RISK result is not a safety guarantee.

## 5. Show the Trust Card

Explain each dimension separately:

- **Scam / manipulation risk:** the on-device model's text signal, not a factual verdict.
- **Published claim checks:** if online lookup is enabled and configured, show the publisher's review, rating, date and clickable source URL.
- **Media authenticity:** NOT_ASSESSED. OCR is not deepfake or pixel-level forensics.
- **Media provenance:** NOT_CHECKED. Missing credentials do not prove fakery.

A no-match state means no matching published review was returned; it does not prove the claim true.

## 6. Demonstrate optional online evidence (only when configured)

- Start Paarth's FastAPI service with a server-side Google Fact Check Tools key.
- Build the Android app with the development API URL.
- Enable **Optional published fact-check lookup** in Settings.
- Re-run the synthetic example.
- Show a published result, a no-match state, or an unavailable state. Never invent a returned source or rating.

If the live provider is not configured, show the offline path and explain the API contract instead. Do not imply live lookup happened.

## What this demo proves

- A draggable, user-invoked floating contextual entry point.
- One-frame, Android-consented current-screen inspection.
- On-device OCR and offline English scam-signal assessment.
- Optional, separate published fact-check retrieval through the backend.
- A Trust Card that distinguishes model signals, external evidence and unassessed dimensions.

## What this demo does not prove

- Whole-page or scroll-aware screen understanding.
- General visual reasoning over arbitrary screen elements.
- Real-world fraud-prevention effectiveness or calibrated accuracy.
- Deepfake, voice-clone, audio, video or pixel-level image detection.
- Provenance/content-credentials validation.
- Hindi/Marathi model performance.
