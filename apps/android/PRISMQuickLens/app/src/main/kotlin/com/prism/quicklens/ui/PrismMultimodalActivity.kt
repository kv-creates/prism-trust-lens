package com.prism.quicklens.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.prism.quicklens.R
import com.prism.quicklens.di.AppModule
import com.prism.quicklens.ml.OfflineImageDetector
import com.prism.quicklens.model.ScanResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.max

/**
 * No-prompt, on-device media analysis. Selected media is never uploaded.
 *
 * The image model is experimental. Video is assessed only by applying the image
 * model to sparse keyframes; this is explicitly not a temporal deepfake detector.
 */
class PrismMultimodalActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_SCREEN_IMAGE_PATH = "com.prism.quicklens.media.SCREEN_IMAGE_PATH"
        const val EXTRA_SCREEN_TEXT = "com.prism.quicklens.media.SCREEN_TEXT"
        private const val MAX_IMAGE_EDGE = 1280
        private const val MAX_VIDEO_SECONDS = 90_000L
        private const val VIDEO_FRAME_COUNT = 6
    }

    private enum class Kind { IMAGE, VIDEO, AUDIO }

    private var kind: Kind? = null
    private var uri: Uri? = null
    private var screenPath: String? = null
    private var screenText = ""
    private var preview: Bitmap? = null

    private val detector by lazy(LazyThreadSafetyMode.NONE) {
        OfflineImageDetector(applicationContext)
    }

    private lateinit var selected: TextView
    private lateinit var status: TextView
    private lateinit var result: TextView
    private lateinit var image: ImageView
    private lateinit var consent: CheckBox
    private lateinit var analyze: Button

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) {
        onPicked(it, Kind.IMAGE)
    }
    private val pickVideo = registerForActivityResult(ActivityResultContracts.GetContent()) {
        onPicked(it, Kind.VIDEO)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.screen_media_lab)

        selected = findViewById(R.id.tvSelectedMedia)
        status = findViewById(R.id.tvScanStatus)
        result = findViewById(R.id.tvMediaResult)
        image = findViewById(R.id.ivMediaPreview)
        consent = findViewById(R.id.cbMediaConsent)
        analyze = findViewById(R.id.btnAnalyzeMedia)

        findViewById<Button>(R.id.btnPickImage).setOnClickListener { pickImage.launch("image/*") }
        findViewById<Button>(R.id.btnPickVideo).setOnClickListener { pickVideo.launch("video/*") }
        findViewById<Button>(R.id.btnMediaDone).setOnClickListener { finish() }
        analyze.setOnClickListener { runAutomaticScan() }

        screenPath = intent.getStringExtra(EXTRA_SCREEN_IMAGE_PATH)
        screenText = intent.getStringExtra(EXTRA_SCREEN_TEXT).orEmpty()
        if (!screenPath.isNullOrBlank() && File(screenPath!!).isFile) {
            kind = Kind.IMAGE
            selected.text = "Current screen · one user-approved frame"
            showPreview(BitmapFactory.decodeFile(screenPath))
        } else {
            readShareIntent(intent)
        }
        refreshState()
        restoreLens()
    }

    private fun readShareIntent(source: android.content.Intent) {
        if (source.action != android.content.Intent.ACTION_SEND || source.type.isNullOrBlank()) return
        @Suppress("DEPRECATION")
        val shared = source.getParcelableExtra<Uri>(android.content.Intent.EXTRA_STREAM) ?: return
        val selectedKind = when {
            source.type.orEmpty().startsWith("image/") -> Kind.IMAGE
            source.type.orEmpty().startsWith("video/") -> Kind.VIDEO
            source.type.orEmpty().startsWith("audio/") -> Kind.AUDIO
            else -> return
        }
        onPicked(shared, selectedKind)
    }

    private fun restoreLens() {
        lifecycleScope.launch {
            runCatching {
                val enabled = AppModule.settings().loadSettings().floatingLensEnabled
                if (enabled && android.provider.Settings.canDrawOverlays(this@PrismMultimodalActivity)) {
                    startService(android.content.Intent(this@PrismMultimodalActivity, FloatingLensService::class.java).apply {
                        action = "com.prism.quicklens.action.SHOW_LENS"
                    })
                }
            }
        }
    }

    private fun displayName(item: Uri): String = try {
        contentResolver.query(item, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else item.lastPathSegment.orEmpty()
        }.orEmpty().ifBlank { item.lastPathSegment.orEmpty() }
    } catch (_: Exception) {
        item.lastPathSegment.orEmpty()
    }

    private fun onPicked(item: Uri?, selectedKind: Kind) {
        if (item == null) return
        deleteTemporaryScreenCapture()
        screenPath = null
        screenText = ""
        uri = item
        kind = selectedKind
        preview?.let { if (!it.isRecycled) it.recycle() }
        preview = null
        image.setImageDrawable(null)
        image.visibility = View.GONE
        consent.isChecked = false
        selected.text = selectedKind.name.lowercase(Locale.US) + " · " + displayName(item)

        when (selectedKind) {
            Kind.IMAGE -> showPreview(decodeImage(item))
            Kind.VIDEO -> result.text =
                "Video selected. PRISM will sample up to six frames locally and OCR visible text."
            Kind.AUDIO -> result.text =
                "Audio/voice-clone analysis is not included in this offline build. Choose an image or video."
        }
        refreshState()
    }

    private fun decodeImage(item: Uri): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(item)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) null else {
            var sample = 1
            while (bounds.outWidth / sample > MAX_IMAGE_EDGE ||
                bounds.outHeight / sample > MAX_IMAGE_EDGE
            ) sample *= 2
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            contentResolver.openInputStream(item)?.use { BitmapFactory.decodeStream(it, null, options) }
        }
    } catch (_: Exception) {
        null
    }

    private fun showPreview(bitmap: Bitmap?) {
        if (bitmap == null) {
            status.text = "Preview unavailable. You can still try the local scan."
            return
        }
        preview?.let { if (it !== bitmap && !it.isRecycled) it.recycle() }
        preview = bitmap
        image.setImageBitmap(bitmap)
        image.visibility = View.VISIBLE
    }

    private fun sampleVideo(item: Uri): List<Bitmap> {
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        try {
            retriever.setDataSource(this, item)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtMost(MAX_VIDEO_SECONDS) ?: 0L
            if (duration <= 0L) return emptyList()

            for (index in 0 until VIDEO_FRAME_COUNT) {
                val timeMs = (duration - 1).coerceAtLeast(0L) * index / (VIDEO_FRAME_COUNT - 1)
                val frame = retriever.getFrameAtTime(
                    timeMs * 1_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                ) ?: continue
                val scale = minOf(1f, 768f / max(frame.width, frame.height).toFloat())
                val resized = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        frame,
                        (frame.width * scale).toInt().coerceAtLeast(1),
                        (frame.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    frame
                }
                if (resized !== frame) frame.recycle()
                frames.add(resized)
            }
        } catch (_: Exception) {
            frames.forEach { if (!it.isRecycled) it.recycle() }
            frames.clear()
        } finally {
            runCatching { retriever.release() }
        }
        return frames
    }

    private suspend fun loadFrames(): List<Bitmap> = withContext(Dispatchers.IO) {
        when (kind) {
            Kind.IMAGE -> {
                val path = screenPath
                if (!path.isNullOrBlank()) {
                    BitmapFactory.decodeFile(path)?.let(::listOf).orEmpty()
                } else {
                    uri?.let { decodeImage(it) }?.let(::listOf).orEmpty()
                }
            }
            Kind.VIDEO -> uri?.let { sampleVideo(it) }.orEmpty()
            else -> emptyList()
        }
    }

    private suspend fun extractOcrContext(frames: List<Bitmap>): String {
        val collected = StringBuilder()
        if (screenText.isNotBlank()) collected.append(screenText.take(2500)).append('\n')
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            for (frame in frames.take(VIDEO_FRAME_COUNT)) {
                try {
                    val text = recognizer.process(InputImage.fromBitmap(frame, 0)).await().text
                    if (text.isNotBlank()) collected.append(text).append('\n')
                } catch (_: Exception) {
                    // A text-free or damaged frame should not cancel the whole scan.
                }
            }
        } finally {
            recognizer.close()
        }
        return collected.toString().replace(Regex("\\s+"), " ").trim().take(5000)
    }

    private fun runAutomaticScan() {
        val current = kind
        if (current != Kind.IMAGE && current != Kind.VIDEO) {
            Toast.makeText(this, "Choose an image or video to scan.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!consent.isChecked) {
            Toast.makeText(this, "Approve the one-time on-device scan first.", Toast.LENGTH_LONG).show()
            return
        }

        analyze.isEnabled = false
        status.text = "Preparing selected media on this device…"
        result.text = "PRISM is loading local models and extracting visible text. No media is uploaded."
        lifecycleScope.launch {
            var frames: List<Bitmap> = emptyList()
            try {
                frames = loadFrames()
                if (frames.isEmpty()) error("PRISM could not decode this media. Try another file.")
                status.text = "Running bundled image model and offline OCR…"

                val ocrText = extractOcrContext(frames)
                val frameScores = withContext(Dispatchers.Default) {
                    frames.map { detector.fakeLikeScore(it).toDouble() }
                }
                val textResult = if (ocrText.isNotBlank()) {
                    withContext(Dispatchers.Default) { AppModule.engine().analyzeText(ocrText) }
                } else {
                    null
                }

                result.text = buildReport(current, frameScores, frames.size, textResult, ocrText.isNotBlank())
                status.text = "On-device scan complete · review the model limits below"
            } catch (error: Exception) {
                status.text = "Local scan could not complete"
                result.text = buildString {
                    append(error.localizedMessage ?: "An unexpected local inference error occurred.")
                    append("\n\nNo media was sent to a server or third party.")
                    append("\nCheck that the APK build included the bundled PRISM TFLite model.")
                }
            } finally {
                frames.forEach { if (!it.isRecycled) it.recycle() }
                analyze.isEnabled = kind == Kind.IMAGE || kind == Kind.VIDEO
            }
        }
    }

    private fun buildReport(
        mediaKind: Kind,
        frameScores: List<Double>,
        frameCount: Int,
        textResult: ScanResult?,
        hasReadableText: Boolean
    ): String {
        val average = frameScores.average().takeIf { it.isFinite() } ?: 0.0
        val minimum = frameScores.minOrNull() ?: 0.0
        val maximum = frameScores.maxOrNull() ?: 0.0
        return buildString {
            append("PRISM · OFFLINE MEDIA REPORT\n")
            append("Media: ").append(mediaKind.name.lowercase(Locale.US)).append('\n')
            append("Processing: on this Android device · no network upload\n\n")

            append("EXPERIMENTAL IMAGE-MODEL SIGNAL\n")
            if (mediaKind == Kind.IMAGE) {
                append("Fake-like model score: ").append(percent(average)).append('\n')
                append(signalDescription(average)).append('\n')
                append("This is an experimental screening score, not a calibrated probability or a forensic verdict.\n")
            } else {
                append("Sampled keyframes: ").append(frameCount).append('\n')
                append("Mean frame score: ").append(percent(average))
                    .append(" · range ").append(percent(minimum)).append("–").append(percent(maximum)).append('\n')
                append(signalDescription(average)).append('\n')
                append("IMPORTANT: the bundled model was trained for single images. These sparse frame scores are not a validated video or temporal deepfake detector.\n")
            }

            append("\nOCR + SCAM-SIGNAL MODEL\n")
            if (textResult == null || !hasReadableText) {
                append("No readable text was found; text-based scam screening was not run.\n")
            } else {
                append("Risk level: ").append(textResult.scamRisk.level.name.replace('_', ' ')).append('\n')
                append("Text-model score: ").append(percent(textResult.scamRisk.score)).append('\n')
                if (textResult.scamRisk.reasons.isNotEmpty()) {
                    append("Signals: ").append(textResult.scamRisk.reasons.take(4).joinToString("; ")).append('\n')
                }
                append("This bundled English text model screens wording patterns; it does not verify factual claims.\n")
            }

            append("\nNOT CHECKED OFFLINE\n")
            append("• Source provenance and original upload history\n")
            append("• Public news or fact-check databases\n")
            append("• Face-swap, lip-sync, voice-clone or temporal video manipulation\n")

            append("\nMODEL LIMITATIONS\n")
            append("• The image classifier is an upstream MIT-licensed ResNet50 TFLite model. Its model card reports approximately 84% validation accuracy after five training epochs and warns that it may be biased toward the fake class. PRISM has not independently reproduced those metrics.\n")
            append("• A low score, missing signal or failed model does NOT prove media is genuine. A high score is a reason to verify, not proof of fakery.\n")
            append("• Results may be unreliable for heavily compressed, cropped, screenshot, edited or out-of-domain media.\n")
            append("• Video output is keyframe screening only; no temporal video model is bundled.\n")
            append("• The scam-text model is English-focused; Hindi and Marathi performance is not validated.")
        }
    }

    private fun signalDescription(score: Double): String = when {
        score >= 0.65 -> "Elevated experimental signal. Verify the media with an independent trusted source."
        score >= 0.35 -> "Mixed experimental signal. PRISM cannot determine authenticity from this result."
        else -> "No elevated signal from this model. This does not establish that the media is authentic."
    }

    private fun percent(value: Double): String =
        String.format(Locale.US, "%.0f%%", value.coerceIn(0.0, 1.0) * 100.0)

    private fun refreshState() {
        val current = kind
        analyze.isEnabled = current == Kind.IMAGE || current == Kind.VIDEO
        status.text = "Offline-first · bundled models run on this phone. Selected media never leaves your device."
    }

    private fun deleteTemporaryScreenCapture() {
        screenPath?.let { path ->
            if (path.startsWith(cacheDir.absolutePath)) File(path).delete()
        }
    }

    override fun onDestroy() {
        preview?.let { if (!it.isRecycled) it.recycle() }
        preview = null
        deleteTemporaryScreenCapture()
        detector.close()
        super.onDestroy()
    }
}
