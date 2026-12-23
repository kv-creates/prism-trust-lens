package com.prism.quicklens.network

import com.google.gson.Gson
import com.prism.quicklens.model.OverallState
import com.prism.quicklens.model.ScanResult
import com.prism.quicklens.model.MediaAuthenticityStatus
import com.prism.quicklens.model.ClaimVerificationStatus
import com.prism.quicklens.model.MediaAuthenticityResult
import com.prism.quicklens.model.ClaimVerificationResult
import com.prism.quicklens.model.ContentType
import com.prism.quicklens.model.ProvenanceResult
import com.prism.quicklens.model.ProvenanceStatus
import com.prism.quicklens.model.RiskLevel
import com.prism.quicklens.model.ScamRiskAssessment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

data class VerifyRequest(
    val schema_version: String = "1.0",
    val request_id: String,
    val input_type: String,
    val extracted_text: String,
    val language_hint: String = "auto",
    val include_web_verification: Boolean = false,
)

data class ScamRiskResponse(
    val label: String,
    val score: Double,
    val reasons: List<String> = emptyList(),
)

data class ClaimVerificationResponse(
    val status: String,
    val evidence: List<String> = emptyList(),
)

data class MediaAuthenticityResponse(
    val status: String,
)

data class VerifyResponse(
    val schema_version: String,
    val request_id: String,
    val overall_status: String,
    val scam_risk: ScamRiskResponse,
    val claim_verification: ClaimVerificationResponse,
    val media_authenticity: MediaAuthenticityResponse,
    val recommended_actions: List<String> = emptyList(),
    val limitations: List<String> = emptyList(),
)

interface PrismApi {
    suspend fun verifyText(request: VerifyRequest): VerifyResponse
    suspend fun verifyImage(request: VerifyRequest): VerifyResponse
}

class RealPrismApi(private val baseUrl: String) : PrismApi {
    private val gson = Gson()

    override suspend fun verifyText(request: VerifyRequest): VerifyResponse {
        return verify("/api/v1/verify", request)
    }

    override suspend fun verifyImage(request: VerifyRequest): VerifyResponse {
        return verify("/api/v1/verify", request)
    }

    private suspend fun verify(path: String, request: VerifyRequest): VerifyResponse {
        return withContext(Dispatchers.IO) {
            val url = URL("$baseUrl$path")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connection.setRequestProperty("Accept", "application/json")
            connection.doOutput = true
            connection.connectTimeout = 10000
            connection.readTimeout = 10000

            val json = gson.toJson(request)
            connection.outputStream.write(json.toByteArray(StandardCharsets.UTF_8))
            connection.outputStream.flush()
            connection.outputStream.close()

            val responseCode = connection.responseCode
            if (responseCode != 200) {
                throw IOException("HTTP error code: $responseCode")
            }

            val inputStream = connection.inputStream
            val reader = java.io.BufferedReader(java.io.InputStreamReader(inputStream, StandardCharsets.UTF_8))
            val responseBody = reader.readText()
            reader.close()
            inputStream.close()
            connection.disconnect()

            gson.fromJson(responseBody, VerifyResponse::class.java)
        }
    }
}

object ApiClient {
    private const val DEFAULT_BASE_URL = "http://10.0.2.2:8000"

    fun create(): PrismApi {
        return RealPrismApi(DEFAULT_BASE_URL)
    }
}

fun VerifyResponse.toScanResult(contentId: String): ScanResult {
    val scamLevel = when (scam_risk.label) {
        "HIGH_RISK" -> com.prism.quicklens.model.RiskLevel.HIGH_RISK
        "MEDIUM_RISK" -> com.prism.quicklens.model.RiskLevel.MEDIUM_RISK
        "LOW_RISK" -> com.prism.quicklens.model.RiskLevel.LOW_RISK
        else -> com.prism.quicklens.model.RiskLevel.UNVERIFIED
    }

    val overallState = when (overall_status) {
        "HIGH_RISK" -> OverallState.HIGH_RISK
        "MISLEADING_CONTRADICTED" -> OverallState.MISLEADING_CONTRADICTED
        "EVIDENCE_SUPPORTS" -> OverallState.EVIDENCE_SUPPORTS
        else -> OverallState.UNVERIFIED
    }

    val claimStatus = when (claim_verification.status) {
        "SUPPORTED" -> com.prism.quicklens.model.ClaimVerificationStatus.SUPPORTED
        "CONTRADICTED" -> com.prism.quicklens.model.ClaimVerificationStatus.CONTRADICTED
        "MISLEADING" -> com.prism.quicklens.model.ClaimVerificationStatus.MISLEADING
        "UNVERIFIABLE" -> com.prism.quicklens.model.ClaimVerificationStatus.UNVERIFIABLE
        else -> com.prism.quicklens.model.ClaimVerificationStatus.NOT_CHECKED
    }

    val mediaStatus = when (media_authenticity.status) {
        "AUTHENTIC" -> com.prism.quicklens.model.MediaAuthenticityStatus.AUTHENTIC
        "MANIPULATED" -> com.prism.quicklens.model.MediaAuthenticityStatus.MANIPULATED
        "SUSPICIOUS" -> com.prism.quicklens.model.MediaAuthenticityStatus.SUSPICIOUS
        else -> com.prism.quicklens.model.MediaAuthenticityStatus.NOT_ASSESSED
    }

    return ScanResult(
        contentId = contentId,
        contentType = com.prism.quicklens.model.ContentType.TEXT,
        language = "en",
        scamRisk = com.prism.quicklens.model.ScamRiskAssessment(
            level = scamLevel,
            score = scam_risk.score,
            reasons = scam_risk.reasons,
        ),
        mediaAuthenticity = com.prism.quicklens.model.MediaAuthenticityResult(
            status = mediaStatus,
        ),
        claimVerification = com.prism.quicklens.model.ClaimVerificationResult(
            status = claimStatus,
            evidence = claim_verification.evidence,
        ),
        provenance = com.prism.quicklens.model.ProvenanceResult(
            status = com.prism.quicklens.model.ProvenanceStatus.NOT_CHECKED,
        ),
        overallState = overallState,
        reasonCodes = scam_risk.reasons,
        evidenceSummary = limitations.joinToString(" "),
        recommendedActions = recommended_actions,
        unverifiedItems = limitations,
    )
}
