# Offline / Online Experience

**Project:** PRISM  
**Owner:** Krishna  
**Phase:** HackNova 2027 — Phase 1

---

## Core principle

**Offline by default.** The core PRISM assessment runs entirely on the device. Internet is used only for optional deep verification, and only when the user explicitly opts in.

---

## Offline mode (default)

- Content identification, language recognition, text/metadata analysis, and scam-signal assessment run locally.
- Trust Card is produced from local results.
- No data leaves the device.
- Works on constrained or no network.
- Result states: all four available (HIGH RISK, MISLEADING / CONTRADICTED, EVIDENCE SUPPORTS, UNVERIFIED).
- Forensic assessment and online verification are shown as locked/optional until the user enables online mode.

## Online mode (opt-in)

- User explicitly enables online deep verification (toggle in Settings + per-scan consent).
- Optional forensic assessment and online claim verification use network.
- Disclosure shown before any upload: "This will send the content to PRISM's verification service for a deeper check."
- User can cancel at any time.
- Result may be upgraded/refined after online verification.

## Data flow (see `diagrams/offline-online-flow.mmd`)

```
User initiates scan
   ↓
Local offline assessment (device only)
   ├─→ Offline complete → Trust Card (offline result)
   └─→ User opts into online verification
          ↓
       Content sent to verification service (explicit consent)
          ↓
       Online result merged → Trust Card (online-enhanced result)
   └─→ User cancels → Trust Card (offline result only)
```

## UX indicators

- Offline badge: "Processing on your device — no data sent."
- Online badge (when active): "Deep verification online — you can cancel anytime."
- Toggle in Settings: "Online deep verification (off by default)".
- Per-scan opt-in chip on Screen 4 when online mode is available.

## Privacy note

No cloud upload happens without explicit user consent. Temporary local history is never uploaded unless the user chooses to export/delete it.
