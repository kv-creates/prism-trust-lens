package com.prism.quicklens.network

import com.google.gson.Gson
import com.prism.quicklens.model.ClaimVerificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiResponseParserTest {

    @Test
    fun `analyze request serializes to backend v1 schema`() {
        val request = AnalyzeRequest(
            scan_id = "demo-001",
            text = "Your account will be blocked today.",
            language = "en",
            mode = "online",
            client_risk = ClientRiskPayload(
                label = "high",
                signals = listOf("URGENT_PAYMENT", "ACCOUNT_THREAT"),
            ),
        )

        val json = Gson().toJson(request)
        val parsed = Gson().fromJson(json, Map::class.java)

        assertEquals("1.0", parsed["schema_version"])
        assertEquals("demo-001", parsed["scan_id"])
        assertEquals("online", parsed["mode"])
        assertEquals("Your account will be blocked today.", parsed["text"])
        val risk = parsed["client_risk"] as Map<*, *>
        assertEquals("high", risk["label"])
        assertEquals(listOf("URGENT_PAYMENT", "ACCOUNT_THREAT"), risk["signals"])
    }

    @Test
    fun `matched response preserves published review metadata`() {
        val json = """
            {
              "schema_version":"1.0",
              "scan_id":"demo-001",
              "risk":{"label":"high","score_internal":null,"signals":[{"code":"URGENT_PAYMENT","explanation":"Local model signal"}]},
              "claim_check":{"status":"matched","matches":[{"title":"Review of a claim","publisher":"Example Publisher","rating":"Mixture of True and False","review_date":"2026-02-03","url":"https://publisher.example/review"}],"explanation":"Published fact-check references were found."},
              "media_authenticity":{"status":"not_assessed","signals":[]},
              "recommended_actions":["Verify independently."],
              "limitations":["Media authenticity was not assessed."]
            }
        """.trimIndent()

        val response = Gson().fromJson(json, AnalyzeResponse::class.java)
        val match = response.claim_check.matches.single()

        assertEquals("matched", response.claim_check.status)
        assertEquals("Review of a claim", match.title)
        assertEquals("Example Publisher", match.publisher)
        assertEquals("Mixture of True and False", match.rating)
        assertEquals("2026-02-03", match.review_date)
        assertEquals("https://publisher.example/review", match.url)
        assertEquals("high", response.risk.label)
        assertEquals("not_assessed", response.media_authenticity.status)
        assertTrue(response.limitations.isNotEmpty())
    }

    @Test
    fun `no match and unavailable remain neutral response states`() {
        val gson = Gson()
        val noMatch = gson.fromJson(
            """{"claim_check":{"status":"no_match","matches":[],"explanation":"No matching review found."}}""",
            ApiClaimCheck::class.java,
        )
        val unavailable = gson.fromJson(
            """{"claim_check":{"status":"unavailable","matches":[],"explanation":"Lookup unavailable."}}""",
            ApiClaimCheck::class.java,
        )

        assertEquals("no_match", noMatch.status)
        assertTrue(noMatch.matches.isEmpty())
        assertFalse(noMatch.explanation.contains("true", ignoreCase = true))
        assertEquals("unavailable", unavailable.status)
        assertTrue(unavailable.matches.isEmpty())
    }

    @Test
    fun `api claim states map to neutral Android states`() {
        assertEquals(ClaimVerificationStatus.MATCHES_FOUND, mapClaimCheckStatus("matched"))
        assertEquals(ClaimVerificationStatus.NO_MATCH, mapClaimCheckStatus("no_match"))
        assertEquals(ClaimVerificationStatus.UNAVAILABLE, mapClaimCheckStatus("unavailable"))
        assertEquals(ClaimVerificationStatus.NOT_CHECKED, mapClaimCheckStatus("not_checked_offline"))
        assertEquals(ClaimVerificationStatus.NOT_CHECKED, mapClaimCheckStatus("unknown"))
    }
}
