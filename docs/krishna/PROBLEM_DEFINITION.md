# Problem Definition

**Project:** PRISM  
**Owner:** Krishna  
**Phase:** HackNova 2027 — Phase 1  
**Problem statement ID:** PS 4.3 (AI-enabled fraud and misinformation protection)

---

## The problem

AI-generated fraud and misinformation are reaching citizens through everyday channels — WhatsApp messages, screenshots, voice notes, images, videos, URLs, and QR codes. A non-technical user has no quick, trustworthy way to check whether a piece of content is manipulated, misleading, or a scam. Existing tools require the user to open a separate app, type a question, manually upload a file, and interpret an opaque "real/fake" score.

In the Indian context this is acute because:
- Misinformation spreads rapidly through vernacular-language messaging (Hindi, Marathi, and other regional languages).
- Scams use urgency, impersonation of officials/family, and financial pressure in local languages.
- Citizens may not be technically literate enough to run forensic checks or interpret model outputs.
- Many users are on constrained networks and cannot depend on cloud-only verification.

## Why existing solutions fall short

- Most deepfake detectors target a single modality (image OR video OR audio) and return one opaque score.
- They do not separate media authenticity from claim credibility from scam tactics.
- They rarely support Indian languages or explain *why* a warning was raised.
- They often require cloud uploads, raising privacy concerns for personal messages.
- None offer a lightweight, always-available Android floating lens for in-context checking.

## Refined PS 4.3 problem statement

> Citizens need a privacy-first, offline-capable, multilingual tool to assess suspicious digital content — messages, images, screenshots, videos, voice notes, URLs, and QR codes — for AI-enabled fraud and misinformation, without opening a chatbot, without manual uploads, and without being misled by a single fake/real score.

PRISM answers this by being a **contextual trust engine** that evaluates four dimensions separately, runs offline by default, and presents evidence-based Trust Cards with clear recommended actions.

## Guiding constraints

- User initiated: nothing scans without an explicit tap.
- Privacy first: local processing; no silent screen monitoring; no unnecessary uploads.
- Multilingual: English, Hindi, Marathi supported and tested separately.
- Accessible to non-technical citizens: plain language, minimal taps.
- Transparent about uncertainty: "UNVERIFIED" is a valid result; no invented accuracy.
