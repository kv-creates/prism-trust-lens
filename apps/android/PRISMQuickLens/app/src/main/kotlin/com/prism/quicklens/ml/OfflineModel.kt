package com.prism.quicklens.ml

import android.content.Context
import android.content.res.AssetManager
import com.google.gson.Gson
import com.prism.quicklens.model.ContentType
import com.prism.quicklens.model.MediaAuthenticityResult
import com.prism.quicklens.model.MediaAuthenticityStatus
import com.prism.quicklens.model.ClaimVerificationResult
import com.prism.quicklens.model.ClaimVerificationStatus
import com.prism.quicklens.model.OverallState
import com.prism.quicklens.model.ProvenanceResult
import com.prism.quicklens.model.ProvenanceStatus
import com.prism.quicklens.model.RiskLevel
import com.prism.quicklens.model.ScanResult
import com.prism.quicklens.model.ScamRiskAssessment
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.absoluteValue
import kotlin.math.exp
import kotlin.math.sqrt

// English stop words matching sklearn's stop_words="english"
private val STOP_WORDS = setOf(
    "a", "about", "above", "after", "again", "against", "all", "am", "an", "and",
    "any", "are", "aren", "as", "at", "be", "because", "been", "before", "being",
    "below", "between", "both", "but", "by", "can", "couldn", "did", "didn", "do",
    "does", "doesn", "doing", "don", "down", "during", "each", "few", "for",
    "from", "further", "had", "hadn", "has", "hasn", "have", "haven", "having",
    "he", "her", "here", "hers", "herself", "him", "himself", "his", "how",
    "i", "if", "in", "into", "is", "isn", "it", "its", "itself", "just", "me",
    "more", "most", "mustn", "my", "myself", "no", "nor", "not", "of", "off",
    "on", "once", "only", "or", "other", "ought", "our", "ours", "ourselves",
    "out", "over", "own", "same", "shan", "she", "should", "shouldn", "so",
    "some", "such", "than", "that", "the", "their", "theirs", "them",
    "themselves", "then", "there", "these", "they", "this", "those", "through",
    "to", "too", "under", "until", "up", "very", "was", "wasn", "we", "were",
    "weren", "what", "when", "where", "which", "while", "who", "whom", "why",
    "will", "won", "would", "wouldn", "you", "your", "yours", "yourself",
    "yourselves"
)

data class ExportedModel(
    val version: String,
    val model_type: String,
    val classes: List<Int>,
    val intercept: Double,
    val coefficients: Map<String, Double>,
    val idf: Map<String, Double>,
    val vocabulary: Map<String, Int>,
    val thresholds: Thresholds,
    val metrics: Metrics? = null,
)

data class Thresholds(
    val high_risk: Double,
    val medium_risk: Double,
)

data class Metrics(
    val precision: Double? = null,
    val recall: Double? = null,
    val f1: Double? = null,
    val false_positive_rate: Double? = null,
    val confusion_matrix: List<List<Int>>? = null,
)

class OfflineModel(private val assetManager: AssetManager?) {

    private val gson = Gson()

    fun load(): ExportedModel {
        val inputStream = assetManager!!.open("scam_model.json")
        val reader = BufferedReader(InputStreamReader(inputStream))
        val json = reader.readText()
        reader.close()
        inputStream.close()
        return gson.fromJson(json, ExportedModel::class.java)
    }

    internal fun tokenize(text: String): List<String> {
        val lower = text.lowercase()
        // Match Python TfidfVectorizer default token pattern: (?u)\\b\\w\\w+\\b
        // Only tokens with 2+ word characters, stop words removed
        val words = lower.split(Regex("\\W+")).filter {
            it.isNotEmpty() && it.length >= 2 && it !in STOP_WORDS
        }
        val unigrams = words.toMutableList()
        val bigrams = words.zipWithNext { a, b -> "$a $b" }.toMutableList()
        return (unigrams + bigrams).distinct()
    }

    internal fun tfidfVector(
        text: String,
        model: ExportedModel,
    ): DoubleArray {
        val vocab = model.vocabulary
        val idf = model.idf
        val n = vocab.size
        val vector = DoubleArray(n)

        val tokens = tokenize(text)
        val tfCounts = mutableMapOf<String, Int>()
        tokens.forEach { token ->
            tfCounts[token] = (tfCounts[token] ?: 0) + 1
        }

        for ((term, count) in tfCounts) {
            val index = vocab[term] ?: continue
            val tf = 1.0 + java.lang.Math.log(count.toDouble())
            vector[index] = tf * (idf[term] ?: 1.0)
        }

        val norm = sqrt(vector.sumOf { it * it })
        if (norm > 0.0) {
            for (i in vector.indices) {
                vector[i] /= norm
            }
        }

        return vector
    }

    internal fun classify(
        vector: DoubleArray,
        model: ExportedModel,
    ): Double {
        var score = model.intercept
        for ((term, coef) in model.coefficients) {
            val index = model.vocabulary[term] ?: continue
            score += vector[index] * coef
        }
        return 1.0 / (1.0 + exp(-score))
    }
}

class ScanEngine(private val context: Context) {

    private val modelLoader = OfflineModel(context.assets)
    private var model: ExportedModel? = null

    private fun ensureModelLoaded(): ExportedModel {
        if (model == null) {
            model = modelLoader.load()
        }
        return model!!
    }

    suspend fun analyzeText(text: String): ScanResult {
        val m = ensureModelLoaded()
        val vector = modelLoader.tfidfVector(text, m)
        val probability = modelLoader.classify(vector, m)

        val level = when {
            probability >= m.thresholds.high_risk -> RiskLevel.HIGH_RISK
            probability >= m.thresholds.medium_risk -> RiskLevel.MEDIUM_RISK
            else -> RiskLevel.LOW_RISK
        }

        // Only POSITIVE coefficients indicate scam risk.
        // Negative coefficients decrease scam probability and must not be shown as indicators.
        val tokens = modelLoader.tokenize(text)
        val vocab = m.vocabulary
        val contributingTokens = tokens.filter { it in vocab }.toSet()
        val contributions = mutableMapOf<String, Double>()
        for (token in contributingTokens) {
            val coef = m.coefficients[token] ?: 0.0
            if (coef > 0.05) {
                contributions[token] = coef
            }
        }
        val topReasons = contributions.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { "Model indicator: ${it.key} (weight: ${it.value.toString().take(4)})" }

        // Map scam risk to overall state independently of claim verification.
        // MEDIUM_RISK means suspicious indicators exist, NOT that the claim is contradicted.
        // LOW_RISK does not mean verified safe.
        val overallState = when (level) {
            RiskLevel.HIGH_RISK -> OverallState.HIGH_RISK
            RiskLevel.MEDIUM_RISK -> OverallState.UNVERIFIED
            RiskLevel.LOW_RISK -> OverallState.UNVERIFIED
            RiskLevel.UNVERIFIED -> OverallState.UNVERIFIED
        }

        val evidenceSummary = when (level) {
            RiskLevel.HIGH_RISK -> "Strong indicators of scam or manipulation detected in the content."
            RiskLevel.MEDIUM_RISK -> "Some suspicious indicators detected. Proceed with caution."
            RiskLevel.LOW_RISK -> "No strong scam indicators detected, but content could not be fully verified."
            RiskLevel.UNVERIFIED -> "Could not assess the content with available signals."
        }

        val recommendedActions = mutableListOf<String>()
        if (level == RiskLevel.HIGH_RISK || level == RiskLevel.MEDIUM_RISK) {
            recommendedActions.add("Do not share OTPs or passwords")
            recommendedActions.add("Do not transfer money under pressure")
            recommendedActions.add("Verify independently through official channels")
        } else {
            recommendedActions.add("Verify independently if in doubt")
            recommendedActions.add("Use official fraud-reporting channels when appropriate")
        }

        return ScanResult(
            contentId = java.util.UUID.randomUUID().toString(),
            contentType = ContentType.TEXT,
            language = "en",
            scamRisk = ScamRiskAssessment(
                level = level,
                score = probability,
                reasons = topReasons,
            ),
            mediaAuthenticity = MediaAuthenticityResult(
                status = MediaAuthenticityStatus.NOT_ASSESSED,
            ),
            claimVerification = ClaimVerificationResult(
                status = ClaimVerificationStatus.NOT_CHECKED,
            ),
            provenance = ProvenanceResult(
                status = ProvenanceStatus.NOT_CHECKED,
                note = "Missing provenance indicators do not indicate fakery.",
            ),
            overallState = overallState,
            reasonCodes = topReasons,
            evidenceSummary = evidenceSummary,
            recommendedActions = recommendedActions,
            unverifiedItems = listOf("Media authenticity", "Claim verification", "Media provenance"),
        )
    }
}
