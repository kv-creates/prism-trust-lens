package com.prism.quicklens.network

import com.prism.quicklens.model.OverallState
import org.junit.Test
import org.junit.Assert.*

class ApiResponseParserTest {

    @Test
    fun `verifyResponse maps to scan result correctly`() {
        val response = VerifyResponse(
            schema_version = "1.0",
            request_id = "demo-001",
            overall_status = "HIGH_RISK",
            scam_risk = ScamRiskResponse(label = "HIGH_RISK", score = 0.86, reasons = listOf("urgency", "impersonation")),
            claim_verification = ClaimVerificationResponse(status = "CONTRADICTED", evidence = listOf("source mismatch")),
            media_authenticity = MediaAuthenticityResponse(status = "NOT_ASSESSED"),
            recommended_actions = listOf("Do not transfer money", "Verify independently"),
            limitations = listOf("Offline model only"),
        )

        val result = response.toScanResult(contentId = "test-123")
        assertEquals(OverallState.HIGH_RISK, result.overallState)
        assertEquals(0.86, result.scamRisk.score, 0.001)
        assertTrue(result.recommendedActions.contains("Do not transfer money"))
        assertEquals("test-123", result.contentId)
    }

    @Test
    fun `unknown overall status defaults to unverified`() {
        val response = VerifyResponse(
            schema_version = "1.0",
            request_id = "demo-001",
            overall_status = "UNKNOWN",
            scam_risk = ScamRiskResponse(label = "LOW_RISK", score = 0.1),
            claim_verification = ClaimVerificationResponse(status = "UNVERIFIABLE"),
            media_authenticity = MediaAuthenticityResponse(status = "NOT_ASSESSED"),
        )
        val result = response.toScanResult(contentId = "x")
        assertEquals(OverallState.UNVERIFIED, result.overallState)
    }
}
