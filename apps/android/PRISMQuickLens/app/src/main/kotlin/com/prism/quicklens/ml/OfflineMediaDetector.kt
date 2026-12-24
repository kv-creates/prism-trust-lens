package com.prism.quicklens.ml

import android.content.Context
import android.graphics.Bitmap
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/**
 * Two specialist image models, executed locally with ONNX Runtime:
 * - broad AI-generated image screening
 * - face-manipulation screening on face crops supplied by the caller
 *
 * This class never opens a network connection. Model files are copied from the
 * APK assets into app-private cache before ONNX Runtime opens them.
 */
class OfflineMediaDetector(context: Context) : AutoCloseable {
    private val appContext = context.applicationContext
    private val environment = OrtEnvironment.getEnvironment()
    private val retainedOptions = mutableListOf<OrtSession.SessionOptions>()

    @Volatile private var aiImageSession: OrtSession? = null
    @Volatile private var faceSession: OrtSession? = null

    @Synchronized
    fun warmUp() {
        ensureAiSession()
        ensureFaceSession()
    }

    /** Returns the AI-generated class signal in [0, 1]. */
    @Synchronized
    fun aiGeneratedScore(bitmap: Bitmap): Float {
        val logits = runImageModel(
            session = ensureAiSession(),
            bitmap = bitmap,
            size = AI_SIZE,
            normalizer = Normalizer.IMAGENET
        )
        require(logits.isNotEmpty() && logits[0].isFinite()) {
            "The AI-image model returned an invalid result."
        }
        return sigmoid(logits[0])
    }

    /** Returns the deepfake class signal in [0, 1] for a face crop. */
    @Synchronized
    fun faceManipulationScore(faceCrop: Bitmap): Float {
        val logits = runImageModel(
            session = ensureFaceSession(),
            bitmap = faceCrop,
            size = FACE_SIZE,
            normalizer = Normalizer.HALF
        )
        require(logits.size >= 2 && logits[0].isFinite() && logits[1].isFinite()) {
            "The face model returned an invalid result."
        }
        val maxLogit = max(logits[0], logits[1])
        val real = exp((logits[0] - maxLogit).toDouble())
        val fake = exp((logits[1] - maxLogit).toDouble())
        return (fake / (real + fake)).toFloat().coerceIn(0f, 1f)
    }

    private fun ensureAiSession(): OrtSession {
        aiImageSession?.let { return it }
        return createSession(AI_MODEL_ASSET).also { aiImageSession = it }
    }

    private fun ensureFaceSession(): OrtSession {
        faceSession?.let { return it }
        return createSession(FACE_MODEL_ASSET).also { faceSession = it }
    }

    private fun createSession(assetName: String): OrtSession {
        val modelFile = copyAssetToCache(assetName)
        val options = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(max(2, Runtime.getRuntime().availableProcessors().coerceAtMost(4)))
            setInterOpNumThreads(1)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }
        return try {
            environment.createSession(modelFile.absolutePath, options).also {
                retainedOptions += options
            }
        } catch (error: Throwable) {
            options.close()
            throw IllegalStateException("PRISM could not load a local media model.", error)
        }
    }

    private fun copyAssetToCache(assetName: String): File {
        val modelDirectory = File(appContext.cacheDir, "prism-models")
        if (!modelDirectory.exists() && !modelDirectory.mkdirs()) {
            error("PRISM could not prepare its local model storage.")
        }
        val target = File(modelDirectory, assetName)
        if (target.isFile && target.length() > MIN_MODEL_BYTES) return target

        val temporary = File(modelDirectory, "$assetName.tmp")
        appContext.assets.open(assetName).buffered().use { input ->
            temporary.outputStream().buffered().use { output -> input.copyTo(output) }
        }
        check(temporary.length() > MIN_MODEL_BYTES) {
            "A PRISM model file is missing or incomplete."
        }
        if (target.exists() && !target.delete()) {
            temporary.delete()
            error("PRISM could not update its local model.")
        }
        check(temporary.renameTo(target)) {
            temporary.delete()
            "PRISM could not prepare a local model."
        }
        return target
    }

    private fun runImageModel(
        session: OrtSession,
        bitmap: Bitmap,
        size: Int,
        normalizer: Normalizer
    ): FloatArray {
        val inputName = session.inputNames.firstOrNull()
            ?: error("PRISM could not read a model input.")
        val outputName = session.outputNames.firstOrNull()
            ?: error("PRISM could not read a model output.")
        val inputShape = session.inputInfo[inputName]?.info
        require(inputShape != null) { "PRISM could not read a model input shape." }

        val pixels = preprocess(bitmap, size, normalizer)
        val input = OnnxTensor.createTensor(
            environment,
            pixels,
            longArrayOf(1, 3, size.toLong(), size.toLong())
        )
        return input.use { tensor ->
            session.run(mapOf(inputName to tensor)).use { result ->
                val output = result.get(outputName).orElseThrow {
                    IllegalStateException("PRISM did not receive a model result.")
                } as? OnnxTensor ?: error("PRISM received an unsupported model result.")
                val values = output.floatBuffer ?: error("PRISM received an empty model result.")
                FloatArray(values.remaining()).also { values.get(it) }
            }
        }
    }

    private fun preprocess(source: Bitmap, size: Int, normalizer: Normalizer): FloatBuffer {
        val working = when (normalizer) {
            Normalizer.IMAGENET -> centerCropForAiDetector(source, size)
            Normalizer.HALF -> Bitmap.createScaledBitmap(source, size, size, true)
        }
        val pixels = IntArray(size * size)
        working.getPixels(pixels, 0, size, 0, 0, size, size)
        if (working !== source) working.recycle()

        val floatBuffer = java.nio.ByteBuffer
            .allocateDirect(size * size * 3 * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()

        val means = if (normalizer == Normalizer.IMAGENET) {
            floatArrayOf(0.485f, 0.456f, 0.406f)
        } else {
            floatArrayOf(0.5f, 0.5f, 0.5f)
        }
        val deviations = if (normalizer == Normalizer.IMAGENET) {
            floatArrayOf(0.229f, 0.224f, 0.225f)
        } else {
            floatArrayOf(0.5f, 0.5f, 0.5f)
        }

        for (channel in 0..2) {
            for (pixel in pixels) {
                val value = when (channel) {
                    0 -> android.graphics.Color.red(pixel)
                    1 -> android.graphics.Color.green(pixel)
                    else -> android.graphics.Color.blue(pixel)
                } / 255f
                floatBuffer.put((value - means[channel]) / deviations[channel])
            }
        }
        floatBuffer.rewind()
        return floatBuffer
    }

    private fun centerCropForAiDetector(source: Bitmap, size: Int): Bitmap {
        val scale = AI_RESIZE_EDGE.toFloat() / min(source.width, source.height).toFloat()
        val width = max(size, (source.width * scale).toInt())
        val height = max(size, (source.height * scale).toInt())
        val resized = Bitmap.createScaledBitmap(source, width, height, true)
        val left = ((width - size) / 2).coerceAtLeast(0)
        val top = ((height - size) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(resized, left, top, size, size)
        if (cropped !== resized) resized.recycle()
        return cropped
    }

    private fun sigmoid(value: Float): Float {
        val score = if (value >= 0f) {
            1.0 / (1.0 + exp(-value.toDouble()))
        } else {
            val expValue = exp(value.toDouble())
            expValue / (1.0 + expValue)
        }
        return score.toFloat().coerceIn(0f, 1f)
    }

    @Synchronized
    override fun close() {
        runCatching { faceSession?.close() }
        runCatching { aiImageSession?.close() }
        faceSession = null
        aiImageSession = null
        retainedOptions.forEach { runCatching { it.close() } }
        retainedOptions.clear()
    }

    private enum class Normalizer { IMAGENET, HALF }

    private companion object {
        const val AI_MODEL_ASSET = "prism_ai_image_detector_v3.onnx"
        const val FACE_MODEL_ASSET = "prism_face_deepfake_detector_q4f16.onnx"
        const val AI_SIZE = 384
        const val FACE_SIZE = 224
        const val AI_RESIZE_EDGE = 440
        const val MIN_MODEL_BYTES = 30L * 1024L * 1024L
    }
}

/** Stable, human-readable grouping used by the media result card. */
internal object MediaVerdict {
    enum class Signal { LIKELY, MIXED, NOT_LIKELY, NOT_FOUND }

    fun classify(score: Float): Signal = when {
        !score.isFinite() -> Signal.NOT_FOUND
        score >= 0.65f -> Signal.LIKELY
        score >= 0.40f -> Signal.MIXED
        else -> Signal.NOT_LIKELY
    }

    fun overall(aiScores: List<Float>, faceScores: List<Float>): String {
        val ai = aggregate(aiScores)
        val face = aggregate(faceScores)
        return when {
            ai == null && face == null -> "PRISM couldn't get a clear result from this file."
            classify(ai ?: 0f) == Signal.LIKELY &&
                classify(face ?: 0f) == Signal.LIKELY ->
                "We found signs of AI generation and possible face manipulation."
            classify(face ?: 0f) == Signal.LIKELY ->
                "This face may have been digitally changed."
            classify(ai ?: 0f) == Signal.LIKELY ->
                "This media may contain AI-generated content."
            classify(ai ?: 0f) == Signal.MIXED ||
                classify(face ?: 0f) == Signal.MIXED ->
                "We found a few unusual signs. Take another look before sharing."
            else -> "We didn't find strong signs of AI generation or face manipulation."
        }
    }

    fun aggregate(scores: List<Float>): Float? {
        val valid = scores.filter { it.isFinite() }.sorted()
        if (valid.isEmpty()) return null
        val middle = valid.size / 2
        return if (valid.size % 2 == 0) {
            (valid[middle - 1] + valid[middle]) / 2f
        } else {
            valid[middle]
        }
    }
}
