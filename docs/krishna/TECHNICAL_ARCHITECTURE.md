# Technical Architecture

**Project:** PRISM  
**Owner:** Krishna (Android/UI) & Parth (AI/ML backend intelligence)  
**Phase:** HackNova 2027 — Phase 1

---

## Architecture overview

PRISM is an Android-first app with a clean separation between the **Android user-interface layer** (Krishna-owned) and the **intelligence layer** (Parth-owned). The two layers communicate through a shared **analysis result contract** defined by Krishna.

Krishna can build and demonstrate the UI using a **mock analysis adapter** until Parth's engines are ready.

See `diagrams/system-architecture.mmd` for the visual.

---

## Module responsibility split

### Krishna-owned (Android UI & integration)

- Android user interface (all 6 screens).
- Floating overlay (lens bubble + action panel).
- Permission flow (overlay, MediaProjection, share intent).
- Screen / content selection.
- Share-intent workflow receiver.
- Scan preview / scanning experience UI.
- Trust Card.
- Offline/online settings UI.
- Local privacy controls (history, clear, delete, language).
- Integration interface to Parth's engines (API boundary).
- Mock analysis adapter (stand-in until Parth's engine is ready).

### Parth-owned (document interfaces only — Krishna does NOT implement)

- Scam detection engine.
- Media forensics engine.
- Claim verification engine.
- Risk scoring.
- Explainability / reason codes.
- Fairness evaluation.
- API implementation (backend side of the boundary).

See `diagrams/responsibility-split.mmd`.

---

## Shared analysis result contract

Krishna defines this contract; Parth's engines populate it. No detection logic is implemented by Krishna.

```
AnalysisResult {
  contentId: string
  contentType: "text" | "image" | "video" | "audio" | "screenshot" | "url" | "qr"
  language: "en" | "hi" | "mr" | "unknown"
  
  // Dimension A: Media Authenticity
  mediaAuthenticity: {
    manipulated: boolean | null
    indicators: string[]        // e.g. ["synthetic-voice", "face-swap"]
    confidence: string          // qualitative: low | medium | high | unknown
  }
  
  // Dimension B: Claim Credibility
  claimCredibility: {
    status: "supported" | "contradicted" | "misleading" | "unverifiable"
    evidence: string[]
    sources: string[]
  }
  
  // Dimension C: Scam / Manipulation Risk
  scamRisk: {
    level: "none" | "low" | "medium" | "high"
    tactics: string[]           // e.g. ["urgency", "impersonation", "financial-pressure"]
  }
  
  // Dimension D: Media Provenance
  provenance: {
    credentialsPresent: boolean
    provenanceUrl: string | null
    note: string                // "missing ≠ fake"
  }
  
  // Overall
  overallState: "HIGH_RISK" | "MISLEADING_CONTRADICTED" | "EVIDENCE_SUPPORTS" | "UNVERIFIED"
  reasonCodes: string[]         // explainability reason codes
  evidenceSummary: string       // plain-language summary
  recommendedActions: string[]  // 2–4 actions
  unverifiedItems: string[]     // what could not be verified
}
```

### Contract rules

- No single combined fake/real score.
- Confidence is qualitative (low/medium/high/unknown), never a fabricated percentage.
- `reasonCodes` map to plain-language explanations shown on the Trust Card.
- `unverifiable` is a valid and respected status.

---

## Mock analysis adapter (Krishna-owned, UI-only)

- Returns deterministic fixtures matching the contract above.
- Used to demonstrate screens, states, transitions, and Trust Card layout.
- Clearly labelled as mock — not real detection.
- Replaced by Parth's real engines when available.

---

## Integration interface (API boundary)

See `API_INTEGRATION_REQUIREMENTS.md` for the full boundary contract.

---

## Diagrams

- `diagrams/system-architecture.mmd` — overall system.
- `diagrams/user-journey.mmd` — end-to-end user flow.
- `diagrams/android-permission-flow.mmd` — permission grant flow.
- `diagrams/offline-online-flow.mmd` — offline vs online data flow.
- `diagrams/responsibility-split.mmd` — Krishna vs Parth ownership.
