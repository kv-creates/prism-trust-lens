package com.prism.quicklens.ml

import com.prism.quicklens.model.ContentType
import com.prism.quicklens.model.OverallState
import com.prism.quicklens.model.RiskLevel
import org.junit.Test
import org.junit.Assert.*

class OfflineModelTest {

    @Test
    fun `tokenizes text into unigrams and bigrams`() {
        val model = OfflineModel(null) // assetManager unused for tokenize
        val tokens = model.tokenize("URGENT: Your bank account will be blocked")
        assertTrue(tokens.contains("urgent"))
        assertTrue(tokens.contains("bank"))
        assertTrue(tokens.contains("your bank"))
        assertTrue(tokens.contains("bank account"))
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
        assertTrue(norm > 0.99 && norm < 1.01)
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
        assertTrue(prob >= 0.0 && prob <= 1.0)
    }

    private fun sqrt(d: Double) = kotlin.math.sqrt(d)
}
