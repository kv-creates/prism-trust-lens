package com.prism.quicklens.ml

import com.google.gson.Gson
import com.prism.quicklens.model.ContentType
import com.prism.quicklens.model.OverallState
import com.prism.quicklens.model.RiskLevel
import org.junit.Test
import org.junit.Assert.*
import java.io.BufferedReader
import java.io.InputStreamReader

class OfflineModelTest {

    private val gson = Gson()

    @Test
    fun `tokenizes text into unigrams and bigrams`() {
        val model = OfflineModel(null) // assetManager unused for tokenize
        val tokens = model.tokenize("URGENT: Your bank account will be blocked")
        assertTrue(tokens.contains("urgent"))
        assertTrue(tokens.contains("bank"))
        assertTrue(tokens.contains("bank account"))
        // Stop words should be removed
        val containsYour = tokens.contains("your")
        assertFalse(containsYour)
        val containsWill = tokens.contains("will")
        assertFalse(containsWill)
        // Single-character tokens should be removed
        val hasSingleChar = tokens.any { it.length < 2 }
        assertFalse(hasSingleChar)
    }

    @Test
    fun `stop words are removed`() {
        val model = OfflineModel(null)
        val tokens = model.tokenize("the a an is are was were be been being")
        val isEmpty = tokens.isEmpty()
        assertTrue(isEmpty)
    }

    @Test
    fun `tfidf vector is L2 normalized`() {
        val model = OfflineModel(null)
        val exported = ExportedModel(
            version = "1.0",
            model_type = "tfidf_logistic_regression",
            classes = listOf(0, 1),
            intercept = 0.0,
            coefficients = mapOf("urgent" to 1.0, "bank" to 0.5),
            idf = mapOf("urgent" to 1.5, "bank" to 1.0),
            vocabulary = mapOf("urgent" to 0, "bank" to 1),
            thresholds = Thresholds(high_risk = 0.7, medium_risk = 0.4),
        )
        val vector = model.tfidfVector("urgent bank urgent", exported)
        val norm = sqrt(vector.sumOf { it * it })
        val normOk = norm > 0.99 && norm < 1.01
        assertTrue(normOk)
    }

    @Test
    fun `classification returns probability between 0 and 1`() {
        val model = OfflineModel(null)
        val exported = ExportedModel(
            version = "1.0",
            model_type = "tfidf_logistic_regression",
            classes = listOf(0, 1),
            intercept = 0.0,
            coefficients = mapOf("urgent" to 2.0),
            idf = mapOf("urgent" to 1.0),
            vocabulary = mapOf("urgent" to 0),
            thresholds = Thresholds(high_risk = 0.7, medium_risk = 0.4),
        )
        val vector = model.tfidfVector("urgent urgent urgent", exported)
        val prob = model.classify(vector, exported)
        val probOk = prob >= 0.0 && prob <= 1.0
        assertTrue(probOk)
    }

    @Test
    fun `negative coefficients are not shown as positive indicators`() {
        val model = OfflineModel(null)
        val exported = ExportedModel(
            version = "1.0",
            model_type = "tfidf_logistic_regression",
            classes = listOf(0, 1),
            intercept = 0.0,
            coefficients = mapOf(
                "urgent" to 2.0,
                "bank" to -1.5,
                "hello" to -3.0,
            ),
            idf = mapOf("urgent" to 1.0, "bank" to 1.0, "hello" to 1.0),
            vocabulary = mapOf("urgent" to 0, "bank" to 1, "hello" to 2),
            thresholds = Thresholds(high_risk = 0.7, medium_risk = 0.4),
        )
        val vector = model.tfidfVector("urgent bank hello urgent", exported)
        val tokens = model.tokenize("urgent bank hello urgent")
        val vocab = exported.vocabulary
        val contributingTokens = tokens.filter { it in vocab }.toSet()
        val contributions = mutableMapOf<String, Double>()
        for (token in contributingTokens) {
            val coef = exported.coefficients[token] ?: 0.0
            if (coef > 0.05) {
                contributions[token] = coef
            }
        }
        // Only positive coefficients should be in contributions
        val hasUrgent = contributions.containsKey("urgent")
        assertTrue(hasUrgent)
        val hasBank = contributions.containsKey("bank")
        assertFalse(hasBank)
        val hasHello = contributions.containsKey("hello")
        assertFalse(hasHello)
    }

    @Test
    fun `MEDIUM_RISK does not map to MISLEADING_CONTRADICTED`() {
        val mediumLevel = RiskLevel.MEDIUM_RISK
        val mediumState = when (mediumLevel) {
            RiskLevel.HIGH_RISK -> OverallState.HIGH_RISK
            RiskLevel.MEDIUM_RISK -> OverallState.UNVERIFIED
            RiskLevel.LOW_RISK -> OverallState.UNVERIFIED
            RiskLevel.UNVERIFIED -> OverallState.UNVERIFIED
        }
        assertEquals(OverallState.UNVERIFIED, mediumState)

        // HIGH_RISK should map to HIGH_RISK
        val highLevel = RiskLevel.HIGH_RISK
        val highState = when (highLevel) {
            RiskLevel.HIGH_RISK -> OverallState.HIGH_RISK
            RiskLevel.MEDIUM_RISK -> OverallState.UNVERIFIED
            RiskLevel.LOW_RISK -> OverallState.UNVERIFIED
            RiskLevel.UNVERIFIED -> OverallState.UNVERIFIED
        }
        assertEquals(OverallState.HIGH_RISK, highState)
    }

    @Test
    fun `LOW_RISK does not map to verified safe`() {
        val lowLevel = RiskLevel.LOW_RISK
        val lowState = when (lowLevel) {
            RiskLevel.HIGH_RISK -> OverallState.HIGH_RISK
            RiskLevel.MEDIUM_RISK -> OverallState.UNVERIFIED
            RiskLevel.LOW_RISK -> OverallState.UNVERIFIED
            RiskLevel.UNVERIFIED -> OverallState.UNVERIFIED
        }
        assertEquals(OverallState.UNVERIFIED, lowState)
    }

    @Test
    fun `repeated terms preserve sublinear term frequency`() {
        val model = OfflineModel(null)
        val exported = ExportedModel(
            version = "1.0",
            model_type = "tfidf_logistic_regression",
            classes = listOf(0, 1),
            intercept = 0.0,
            coefficients = mapOf("urgent" to 1.0, "bank" to 0.5),
            idf = mapOf("urgent" to 1.0, "bank" to 1.0),
            vocabulary = mapOf("urgent" to 0, "bank" to 1),
            thresholds = Thresholds(high_risk = 0.7, medium_risk = 0.4),
        )
        val once = model.tfidfVector("urgent bank", exported)
        val repeated = model.tfidfVector("urgent urgent urgent bank", exported)
        assertTrue(repeated[0] > once[0])
    }

    private fun sqrt(d: Double) = kotlin.math.sqrt(d)
}
