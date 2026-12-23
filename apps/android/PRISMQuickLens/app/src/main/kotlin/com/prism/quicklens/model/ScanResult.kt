package com.prism.quicklens.model

import com.prism.quicklens.model.RiskLevel
import com.prism.quicklens.model.OverallState

data class ScamRiskAssessment(
    val level: RiskLevel,
    val score: Double,
    val reasons: List<String> = emptyList(),
)

data class MediaAuthenticityResult(
    val status: MediaAuthenticityStatus = MediaAuthenticityStatus.NOT_ASSESSED,
    val indicators: List<String> = emptyList(),
)

data class ClaimVerificationResult(
    val status: ClaimVerificationStatus = ClaimVerificationStatus.NOT_CHECKED,
    val evidence: List<String> = emptyList(),
)

data class ProvenanceResult(
    val status: ProvenanceStatus = ProvenanceStatus.NOT_CHECKED,
    val note: String? = null,
)

data class ScanResult(
    val contentId: String,
    val contentType: ContentType,
    val language: String = "unknown",
    val scamRisk: ScamRiskAssessment,
    val mediaAuthenticity: MediaAuthenticityResult = MediaAuthenticityResult(),
    val claimVerification: ClaimVerificationResult = ClaimVerificationResult(),
    val provenance: ProvenanceResult = ProvenanceResult(),
    val overallState: OverallState,
    val reasonCodes: List<String> = emptyList(),
    val evidenceSummary: String = "",
    val recommendedActions: List<String> = emptyList(),
    val unverifiedItems: List<String> = emptyList(),
    val timestampMs: Long = System.currentTimeMillis(),
) {

    companion object {
        fun empty(): ScanResult = ScanResult(
            contentId = "",
            contentType = ContentType.TEXT,
            language = "en",
            scamRisk = ScamRiskAssessment(level = RiskLevel.UNVERIFIED, score = 0.0),
            overallState = OverallState.UNVERIFIED,
            evidenceSummary = "No scan has been performed.",
            recommendedActions = emptyList(),
            unverifiedItems = emptyList(),
        )
    }
}
