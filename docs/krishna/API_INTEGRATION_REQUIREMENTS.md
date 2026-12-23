# API Integration Requirements

**Project:** PRISM  
**Owner:** Krishna (defines boundary) & Parth (implements intelligence side)  
**Phase:** HackNova 2027 — Phase 1

---

## Purpose

This document defines the boundary between Krishna's Android UI layer and Parth's intelligence layer. Krishna owns the Android side of the boundary; Parth owns the engine side. Neither side depends on the other's internal implementation.

---

## Boundary contract

The Android UI calls Parth's engines through a single interface:

```
interface TrustEngine {
  suspend fun analyze(request: AnalysisRequest): AnalysisResult
}

data class AnalysisRequest(
  val content: ContentInput,
  val contentType: ContentType,
  val language: Language?,
  val onlineVerificationEnabled: Boolean = false,
  val forensicAssessmentEnabled: Boolean = false
)

sealed class ContentInput {
  data object Text(val text: String) : ContentInput()
  data class Image(val uri: Uri) : ContentInput()
  data class Video(val uri: Uri) : ContentInput()
  data class Audio(val uri: Uri) : ContentInput()
  data class Url(val url: String) : ContentInput()
  data class QrCode(payload: String) : ContentInput()
}
```

`AnalysisResult` is defined in `TECHNICAL_ARCHITECTURE.md` (shared analysis result contract).

---

## Error handling

- Engine returns a result with `overallState = UNVERIFIED` when it cannot assess, rather than crashing.
- Network failures during online verification fall back gracefully to offline result.
- UI shows "could not be verified" for failed engine outputs; never invents a result.

---

## Mock adapter

Until Parth's engine is ready, Krishna's UI uses a mock `TrustEngine` that returns fixture `AnalysisResult`s. The mock is clearly marked and exercises every dimension, state, and error path.

---

## Versioning & evolution

- The contract is versioned (v1 for Phase 1).
- Parth may extend `AnalysisResult` with additional fields in Phase 2 without breaking Krishna's UI, provided existing fields remain stable.
- Any change to `AnalysisRequest` requires coordination between Krishna and Parth.

---

## What Krishna does NOT do

- No ML model implementation.
- No scam-detection, media-forensics, or claim-verification logic.
- No backend API implementation.
- No fairness evaluation or explainability implementation (interfaces only).
