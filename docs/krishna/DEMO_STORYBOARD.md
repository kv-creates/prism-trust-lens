# Demo Storyboard

**Project:** PRISM  
**Owner:** Krishna  
**Phase:** HackNova 2027 — Phase 1 (demo uses mock adapter, not real detection)

---

## Demo flow (3-minute hackathon demo)

### Step 1 — Onboarding (30 sec)
- Open PRISM. Onboarding shows what PRISM does, why overlay permission is needed, offline default, data stored, how to disable the lens.
- User taps "Get started".

### Step 2 — Floating lens (30 sec)
- Overlay permission granted (via Android Settings).
- Translucent floating lens appears. User drags it to a corner.
- User taps lens → action panel opens.

### Step 3 — Content selection (30 sec)
- User chooses "Share suspicious content to PRISM" (simulated share intent: a scammy message).
- OR imports an image / chooses screenshot / starts screen capture.
- Overlay and MediaProjection permissions explained on screen.

### Step 4 — Scanning experience (45 sec)
- Stages animate: content identification → language recognition (Hindi detected) → text/metadata analysis → scam-signal assessment (urgency + impersonation detected).
- Forensic assessment shown as optional/locked (offline default).
- No accuracy numbers shown.

### Step 5 — Trust Card (45 sec)
- Result: HIGH RISK.
- Four dimensions shown separately: media authenticity, claim credibility (contradicted), scam risk (urgency/impersonation), provenance (missing).
- Evidence explanation: "Message claims you won a lottery you never entered; sender impersonates a bank; urgency tactic used."
- Recommended actions: "Do not send money", "Verify with your bank directly", "Block and report the number".

### Step 6 — Settings & privacy (15 sec)
- User opens Settings: offline/online toggle (off), lens enable/disable, language (EN/HI/MR), clear history, delete data.
- Demo ends.

---

## What the demo proves

- In-context checking without opening a chatbot.
- Offline-first local assessment.
- Evidence-based, multi-dimension result.
- Privacy controls visible and usable.

---

## What the demo does NOT claim

- Real detection accuracy (mock adapter used).
- Working online verification (shown as opt-in toggle only).
- Parth's real engines integrated (Phase 2).
