package com.prism.quicklens.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Fully on-device image screening model, executed by the LiteRT CPU Interpreter.
 *
 * The upstream model is a small ResNet50 TFLite binary classifier. Its published
 * card reports about 84% validation accuracy after five epochs and warns about
 * bias toward the fake class. Treat its output as an experimental signal only.
 */
class OfflineImageDetector(context: Context) : AutoCloseable {
    private val appContext = context.applicationContext
    @Volatile private var interpreter: Interpreter? = null

    @Synchronized
    private fun getInterpreter(): Interpreter {
        interpreter?.let { return it }
        val bytes = appContext.assets.open(MODEL_ASSET).use { it.readBytes() }
        require(bytes.size > MIN_MODEL_BYTES) { "The on-device image model is missing or incomplete." }
        require(bytes.size > 8 && String(bytes, 4, 4, Charsets.US_ASCII) == "TFL3") {
            "The bundled image model is not a valid TFLite file."
        }
        val modelBuffer = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
        modelBuffer.put(bytes)
        modelBuffer.rewind()
        val options = Interpreter.Options().setNumThreads(3)
        val loaded = Interpreter(modelBuffer, options)
        val inputShape = loaded.getInputTensor(0).shape()
        require(inputShape.contentEquals(intArrayOf(1, INPUT_SIZE, INPUT_SIZE, 3))) {
            "Unexpected image model input shape: ${inputShape.contentToString()}"
        }
        interpreter = loaded
        return loaded
    }

    /**
     * Returns the model's fake-like score in [0, 1].
     * The model card defines output[0][0] as the REAL-class score.
     */
    @Synchronized
    fun fakeLikeScore(bitmap: Bitmap): Float {
        val model = getInterpreter()
        val input = preprocess(bitmap)
        val output = Array(1) { FloatArray(1) }
        model.run(input, output)
        val rawScore = output[0][0]
        require(rawScore.isFinite()) { "The image model returned a non-finite score." }
        val realScore = rawScore.coerceIn(0f, 1f)
        return (1f - realScore).coerceIn(0f, 1f)
    }

    private fun preprocess(source: Bitmap): ByteBuffer {
        val resized = Bitmap.createScaledBitmap(source, INPUT_SIZE, INPUT_SIZE, true)
        val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
        resized.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
        if (resized !== source) resized.recycle()

        val buffer = ByteBuffer.allocateDirect(INPUT_SIZE * INPUT_SIZE * 3 * 4)
            .order(ByteOrder.nativeOrder())
        for (pixel in pixels) {
            buffer.putFloat(Color.red(pixel) / 255.0f)
            buffer.putFloat(Color.green(pixel) / 255.0f)
            buffer.putFloat(Color.blue(pixel) / 255.0f)
        }
        buffer.rewind()
        return buffer
    }

    @Synchronized
    override fun close() {
        interpreter?.close()
        interpreter = null
    }

    private companion object {
        const val MODEL_ASSET = "prism_ai_image_detector.tflite"
        const val INPUT_SIZE = 128
        const val MIN_MODEL_BYTES = 15_000_000
    }
}
