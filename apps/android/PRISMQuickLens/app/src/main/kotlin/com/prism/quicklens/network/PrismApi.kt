package com.prism.quicklens.network

import com.google.gson.Gson
import com.prism.quicklens.BuildConfig
import com.prism.quicklens.model.ClaimVerificationResult
import com.prism.quicklens.model.ClaimVerificationStatus
import com.prism.quicklens.model.ScanResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Request/response DTOs match services/api/app/schemas.py.
 * Raw text is sent only when the user enables the optional online fact-check setting.
 */
data class ClientRiskPayload(
    val label: String,
    val signals: List<String> = emptyList(),
)

data class AnalyzeRequest(
    val schema_version: String = "1.0",
    val scan_id: String,
    val text: String,
    val language: String = "en",
    val mode: String = "online",
    val client_risk: ClientRiskPayload,
)

data class ApiRiskSignal(
    val code: String = "",
    val explanation: String = "",
)

data class ApiRisk(
    val label: String = "unknown",
    val score_internal: Double? = null,
    val signals: List<ApiRiskSignal> = emptyList(),
)

data class ApiFactCheckMatch(
    val title: String = "",
    val publisher: String = "",
    val rating: String = "",
    val review_date: String? = null,
    val url: String = "",
)

data class ApiClaimCheck(
    val status: String = "unavailable",
    val matches: List<ApiFactCheckMatch> = emptyList(),
    val explanation: String = "",
)

data class ApiMediaAuthenticity(
    val status: String = "not_assessed",
    val signals: List<String> = emptyList(),
)

data class AnalyzeResponse(
    val schema_version: String = "1.0",
    val scan_id: String = "",
    val risk: ApiRisk = ApiRisk(),
    val claim_check: ApiClaimCheck = ApiClaimCheck(),
    val media_authenticity: ApiMediaAuthenticity = ApiMediaAuthenticity(),
    val recommended_actions: List<String> = emptyList(),
    val limitations: List<String> = emptyList(),
)

interface PrismApi {
    suspend fun analyzeText(localResult: ScanResult, text: String): ScanResult
}

class RealPrismApi(private val baseUrl: String) : PrismApi {
    private val gson = Gson()

    override suspend fun analyzeText(localResult: ScanResult, text: String): ScanResult {
        val trimmedText = text.trim()
        val submittedText = trimmedText.take(MAX_QUERY_CHARACTERS)
        if (submittedText.isBlank()) return localResult

        val request = AnalyzeRequest(
            scan_id = localResult.contentId,
            text = submittedText,
            language = localResult.language.ifBlank { "en" },
            mode = "online",
            client_risk = ClientRiskPayload(
                label = when (localResult.scamRisk.level.name) {
                    "LOW_RISK" -> "low"
                    "MEDIUM_RISK" -> "medium"
                    "HIGH_RISK" -> "high"
                    else -> "unknown"
                },
                signals = localResult.reasonCodes.take(8).map { it.take(120) },
            ),
        )
        val response = postAnalyze(request)
        return response.applyTo(localResult, trimmedText.length > MAX_QUERY_CHARACTERS)
    }

    private suspend fun postAnalyze(request: AnalyzeRequest): AnalyzeResponse {
        return withContext(Dispatchers.IO) {
            val connection = (URL("${baseUrl.trimEnd('/')}/v1/analyze")
                .openConnection() as HttpURLConnection)
            try {
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connection.setRequestProperty("Accept", "application/json")
                connection.connectTimeout = 8_000
                connection.readTimeout = 8_000
                connection.useCaches = false
                connection.doOutput = true

                val payload = gson.toJson(request).toByteArray(Charsets.UTF_8)
                connection.outputStream.use { it.write(payload) }

                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (status !in 200..299) {
                    throw IOException("PRISM API returned HTTP $status")
                }
                gson.fromJson(body, AnalyzeResponse::class.java)
                    ?: throw IOException("PRISM API returned an empty response")
            } finally {
                connection.disconnect()
            }
        }
    }

    private companion object {
        const val MAX_QUERY_CHARACTERS = 5_000
    }
}

object ApiClient {
    fun isConfigured(): Boolean = BuildConfig.PRISM_API_BASE_URL.isNotBlank()

    /**
     * Optional API factory. A missing endpoint is a normal offline configuration,
     * not an application-startup error.
     */
    fun createOrNull(): PrismApi? {
        val endpoint = BuildConfig.PRISM_API_BASE_URL.trim()
        return endpoint.takeIf { it.isNotBlank() }?.let(::RealPrismApi)
    }

    /** Strict factory for call sites that explicitly require an online endpoint. */
    fun create(): PrismApi = createOrNull()
        ?: throw IllegalStateException("PRISM_API_BASE_URL was not configured for this build.")
}

private fun AnalyzeResponse.applyTo(local: ScanResult, queryTruncated: Boolean): ScanResult {
    val claimStatus = mapClaimCheckStatus(claim_check.status)

    val matchEvidence = claim_check.matches.take(5).map { match ->
        buildString {
            append(match.title.ifBlank { "Untitled fact-check" })
            if (match.publisher.isNotBlank()) append(" — ${match.publisher}")
            if (match.rating.isNotBlank()) append(": publisher rating “${match.rating}”")
            if (!match.review_date.isNullOrBlank()) append(" (${match.review_date})")
            if (match.url.isNotBlank()) append("\n${match.url}")
        }
    }
    val claimEvidence = buildList {
        if (claim_check.explanation.isNotBlank()) add(claim_check.explanation)
        addAll(matchEvidence)
        if (queryTruncated) add("Only the first 5,000 characters were submitted for online fact-check lookup.")
    }

    val limitations = limitations.filter { it.isNotBlank() }
    val summaryParts = listOf(local.evidenceSummary, claim_check.explanation) +
        if (queryTruncated) listOf("Online lookup used only the first 5,000 characters.") else emptyList()

    return local.copy(
        // This API does not independently classify scam risk or authenticate media.
        // Preserve the actual on-device model result as the risk source of record.
        claimVerification = ClaimVerificationResult(
            status = claimStatus,
            evidence = claimEvidence,
        ),
        mediaAuthenticity = local.mediaAuthenticity,
        provenance = local.provenance,
        evidenceSummary = summaryParts.filter { it.isNotBlank() }.distinct().joinToString(" "),
        recommendedActions = (local.recommendedActions + recommended_actions).filter { it.isNotBlank() }.distinct(),
        unverifiedItems = (local.unverifiedItems + limitations).filter { it.isNotBlank() }.distinct(),
    )
}


/** Keep provider lookup outcomes distinct from factual truth verdicts. */
internal fun mapClaimCheckStatus(status: String): ClaimVerificationStatus = when (status) {
    "matched" -> ClaimVerificationStatus.MATCHES_FOUND
    "no_match" -> ClaimVerificationStatus.NO_MATCH
    "unavailable" -> ClaimVerificationStatus.UNAVAILABLE
    else -> ClaimVerificationStatus.NOT_CHECKED
}
