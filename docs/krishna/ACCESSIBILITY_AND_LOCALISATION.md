# Accessibility and Localisation

## Current build

- Interface language: English.
- Offline scam classifier: English-only.
- Bundled OCR: Latin script only.
- Hindi and Marathi are roadmap targets, not current validated capabilities.
- No language-specific fairness or accuracy result is claimed.

## Accessibility requirements

- TalkBack labels for each interactive element.
- Adequate contrast in dark mode.
- Scalable text that respects system font settings.
- Clear text labels alongside status colours.
- Large tap targets in the overlay panel and main screens.
- Error messages should explain how to recover without blaming the user.

## Localisation plan

Before claiming Hindi or Marathi support:
1. Add reviewed translations for all UI strings.
2. Test screen layouts with longer translated text and larger font settings.
3. Add appropriately licensed/consented language-specific datasets.
4. Evaluate each language independently, including code-switching and transliteration.
5. Publish sample counts, precision, recall, F1, FPR, confidence intervals and known gaps.
6. Ask native speakers to review high-impact warnings and recommended actions.
