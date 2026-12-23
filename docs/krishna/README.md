# PRISM — Krishna's Phase 1 Product Package

**Branch:** `docs/krishna-phase1-product`
**Owner:** Krishna (Product design, Android UX, mobile interaction architecture, privacy UX, system diagrams, Phase 1 presentation content)
**Event:** HackNova 2027 — Phase 1

## Purpose

This directory contains Krishna's complete Phase 1 submission for PRISM (Privacy-first Reality Intelligence & Safety Monitor), an Android-first, offline-first universal trust lens for protecting citizens from AI-enabled fraud and misinformation.

Per HackNova Phase 1 rules, this is **documentation, static diagrams, and mockups only**. No runnable Android app, no Kotlin/Java code, no APK, no backend, and no ML models are included here. Working-app development is reserved for Phase 2.

## What Parth owns (do not touch)

Parth owns AI/ML, scam-detection research, backend intelligence, fairness evaluation, explainability, and model documentation. His work lives under `docs/parth/`, `ml/`, `services/`, and `tests/`. This package only defines the **interfaces** to those components; it does not implement them.

## Directory structure

```
docs/krishna/
├── README.md                      # This file
├── PRODUCT_BRIEF.md               # One-page product concept & value proposition
├── PROBLEM_DEFINITION.md          # Problem statement, Indian context, PS 4.3
├── PRODUCT_REQUIREMENTS.md        # Functional & non-functional requirements
├── ANDROID_USER_JOURNEY.md        # End-to-end Android user journey
├── ANDROID_PERMISSION_FLOW.md     # Overlay, MediaProjection, share-intent permissions
├── ANDROID_COMPONENT_SPEC.md      # Android UI component specifications
├── TRUST_CARD_SPEC.md             # Trust Card result screen specification
├── OFFLINE_ONLINE_EXPERIENCE.md   # Offline-first vs online verification UX
├── PRIVACY_AND_CONSENT_UX.md      # Privacy UX and consent design
├── ACCESSIBILITY_AND_LOCALISATION.md  # Accessibility & multilingual (EN/HI/MR)
├── TECHNICAL_ARCHITECTURE.md      # Proposed architecture & module split
├── API_INTEGRATION_REQUIREMENTS.md  # API boundary contract (Krishna <-> Parth)
├── PHASE1_DECK_CONTENT.md         # 10-12 slide presentation outline
├── DEMO_STORYBOARD.md             # Demo walkthrough for the 36-hour hackathon
├── IMPLEMENTATION_ROADMAP.md      # Feasible two-person roadmap
├── diagrams/                      # Mermaid diagrams
│   ├── system-architecture.mmd
│   ├── user-journey.mmd
│   ├── android-permission-flow.mmd
│   ├── offline-online-flow.mmd
│   └── responsibility-split.mmd
└── mockups/                       # Static SVG mockups (1080 x 1920)
    ├── 01-onboarding.svg
    ├── 02-floating-lens.svg
    ├── 03-content-selection.svg
    ├── 04-trust-card.svg
    └── 05-privacy-settings.svg
```

## Compliance highlights

- User-initiated only — no AccessibilityService, no silent screen monitoring.
- Offline by default; online deep verification is opt-in.
- No single "fake/real" score — four separate result states.
- Four assessed dimensions: Media Authenticity, Claim Credibility, Scam/Manipulation Risk, Media Provenance.
- Responsible AI aligned to PS 4.3: fairness testing across EN/HI/MR, evidence-based explanations, privacy-first data handling.
- All detection metrics left blank pending Parth's evaluation.

## Next steps

Review each document, confirm the mockups match the specs, then commit and push on `docs/krishna-phase1-product`. See `IMPLEMENTATION_ROADMAP.md` for the Phase 2 build plan.
