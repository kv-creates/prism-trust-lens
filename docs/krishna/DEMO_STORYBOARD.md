# PRISM Demo Storyboard — Round 1

**Recommended duration:** 2–3 minutes  
**Use:** Android proof of concept + clearly marked roadmap

## 1. Start with a synthetic suspicious message

Show a synthetic English message that uses urgency and asks the recipient to verify an account or share credentials. State that the example is fictional and contains no real personal information.

## 2. Open the contextual lens

- Open PRISM and enable the floating lens.
- Grant Display over other apps permission.
- Show the draggable PRISM bubble.
- Tap it to open the animated contextual panel.

## 3. Provide content explicitly

Choose one route:
- Paste/type the synthetic text.
- Select the text in a host app and choose PRISM from Android's text-selection toolbar.
- Share the text to PRISM.
- Choose a synthetic screenshot from the image picker and show on-device OCR.

Do not demonstrate live screen capture; it is not implemented.

## 4. Run the local assessment

- Review the text.
- Tap Check text.
- Explain that the current model is English-only and assesses scam/manipulation signals.
- Emphasise that no content is uploaded by the Android scan flow.

## 5. Explain the Trust Card

- Show the scam-risk result and model reason indicators.
- Show media authenticity as NOT_ASSESSED.
- Show claim credibility as NOT_CHECKED.
- Show provenance as NOT_CHECKED.
- Explain why LOW_RISK is not equivalent to verified safe.
- Show practical next steps.

## 6. Show responsible-AI and backend work

- Open the model card and disclose the synthetic-only evaluation.
- Show the FastAPI health/verification scaffold.
- Explain that the API returns UNVERIFIED until a trusted evidence provider is integrated.
- Show Paarth's backend/evidence-provider and fairness-evaluation workstream.

## What this demo proves

- A user-controlled contextual Android entry point.
- Selected-text/share/image OCR flow.
- Offline English scam-signal inference.
- Separate assessment dimensions and explicit uncertainty.
- A backend contract that avoids fabricated evidence.

## What it does not prove

- Real-world fraud prevention effectiveness.
- Deepfake, voice or video detection.
- Fact checking or source corroboration.
- Hindi/Marathi model performance.
- Online verification in the Android UI.
