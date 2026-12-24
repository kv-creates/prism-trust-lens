package com.prism.quicklens.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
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
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.prism.quicklens.R
import com.prism.quicklens.di.AppModule
import com.prism.quicklens.ml.MediaVerdict
import com.prism.quicklens.ml.OfflineMediaDetector
import com.prism.quicklens.model.RiskLevel
import com.prism.quicklens.model.ScanResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.max

/**
 * User-started media review. Images, video frames, face crops and OCR stay local.
 */
class PrismMultimodalActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_SCREEN_IMAGE_PATH = "com.prism.quicklens.media.SCREEN_IMAGE_PATH"
        const val EXTRA_SCREEN_TEXT = "com.prism.quicklens.media.SCREEN_TEXT"
        private const val MAX_IMAGE_EDGE = 1280
        private const val MAX_VIDEO_SECONDS = 90_000L
        private const val VIDEO_FRAME_COUNT = 6
        private const val MAX_FACES_PER_FRAME = 2
    }

    private enum class Kind { IMAGE, VIDEO, AUDIO }

    private data class FrameFindings(
        val aiScores: List<Float>,
        val faceScores: List<Float>
    )

    private var kind: Kind? = null
    private var uri: Uri? = null
    private var screenPath: String? = null
    private var screenText = ""
    private var preview: Bitmap? = null

    private val detector by lazy(LazyThreadSafetyMode.NONE) {
        OfflineMediaDetector(applicationContext)
    }

    private val faceDetector: FaceDetector by lazy(LazyThreadSafetyMode.NONE) {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
                .build()
        )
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
            selected.text = "Current screen"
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
            Kind.VIDEO -> result.text = "Choose Check this media to review the video."
            Kind.AUDIO -> result.text = "Choose a photo or video to check."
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
            status.text = "We couldn't open that file. Try another one."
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
                    // A text-free frame should not cancel the full media check.
                }
            }
        } finally {
            recognizer.close()
        }
        return collected.toString().replace(Regex("\\s+"), " ").trim().take(5000)
    }

    private suspend fun scanFrames(frames: List<Bitmap>): FrameFindings = withContext(Dispatchers.Default) {
        detector.warmUp()
        val aiScores = mutableListOf<Float>()
        val faceScores = mutableListOf<Float>()

        for (frame in frames) {
            aiScores += detector.aiGeneratedScore(frame)

            val faces = runCatching {
                faceDetector.process(InputImage.fromBitmap(frame, 0)).await()
            }.getOrDefault(emptyList())

            for (face in faces.sortedByDescending { it.boundingBox.width() * it.boundingBox.height() }
                .take(MAX_FACES_PER_FRAME)
            ) {
                val faceCrop = cropFace(frame, face.boundingBox) ?: continue
                try {
                    faceScores += detector.faceManipulationScore(faceCrop)
                } finally {
                    faceCrop.recycle()
                }
            }
        }
        FrameFindings(aiScores, faceScores)
    }

    private fun cropFace(bitmap: Bitmap, detected: Rect): Bitmap? {
        val expandX = (detected.width() * 0.12f).toInt()
        val expandY = (detected.height() * 0.16f).toInt()
        val left = (detected.left - expandX).coerceIn(0, bitmap.width - 1)
        val top = (detected.top - expandY).coerceIn(0, bitmap.height - 1)
        val right = (detected.right + expandX).coerceIn(left + 1, bitmap.width)
        val bottom = (detected.bottom + expandY).coerceIn(top + 1, bitmap.height)
        val width = right - left
        val height = bottom - top
        if (width < 48 || height < 48) return null
        return Bitmap.createBitmap(bitmap, left, top, width, height)
    }

    private fun runAutomaticScan() {
        val current = kind
        if (current != Kind.IMAGE && current != Kind.VIDEO) {
            Toast.makeText(this, "Choose a photo or video first.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!consent.isChecked) {
            Toast.makeText(this, "Please approve the scan to continue.", Toast.LENGTH_LONG).show()
            return
        }

        analyze.isEnabled = false
        status.text = "Getting things ready…"
        result.text = "PRISM is checking the media."
        lifecycleScope.launch {
            var frames: List<Bitmap> = emptyList()
            try {
                frames = loadFrames()
                if (frames.isEmpty()) error("We couldn't read this file. Try another photo or video.")
                status.text = if (current == Kind.VIDEO) {
                    "Looking through the video…"
                } else {
                    "Checking the photo…"
                }

                val findings = scanFrames(frames)
                val ocrText = extractOcrContext(frames)
                val textResult = if (ocrText.isNotBlank()) {
                    withContext(Dispatchers.Default) { AppModule.engine().analyzeText(ocrText) }
                } else {
                    null
                }

                result.text = buildResult(
                    mediaKind = current,
                    frameCount = frames.size,
                    aiScores = findings.aiScores,
                    faceScores = findings.faceScores,
                    textResult = textResult
                )
                status.text = "Check complete"
            } catch (error: Exception) {
                status.text = "Couldn't finish the check"
                result.text = error.message?.takeIf { it.startsWith("We couldn't") }
                    ?: "Something went wrong while checking this file. Please try another one."
            } finally {
                frames.forEach { if (!it.isRecycled) it.recycle() }
                analyze.isEnabled = kind == Kind.IMAGE || kind == Kind.VIDEO
            }
        }
    }

    private fun buildResult(
        mediaKind: Kind,
        frameCount: Int,
        aiScores: List<Float>,
        faceScores: List<Float>,
        textResult: ScanResult?
    ): String {
        val ai = MediaVerdict.aggregate(aiScores)
        val face = MediaVerdict.aggregate(faceScores)
        return buildString {
            append(MediaVerdict.overall(aiScores, faceScores)).append("\n\n")

            if (mediaKind == Kind.VIDEO) {
                append("Video checked · ").append(frameCount).append(" moments reviewed\n")
            } else {
                append("Photo checked\n")
            }

            append("\nAI-made content\n")
            append(signalText(ai)).append('\n')

            append("\nFace editing\n")
            append(
                if (face == null) "No clear face was found to check."
                else signalText(face)
            ).append('\n')

            if (textResult != null) {
                append("\nText in the media\n")
                when (textResult.scamRisk.level) {
                    RiskLevel.HIGH_RISK -> append("This text has several scam warning signs.")
                    RiskLevel.MEDIUM_RISK -> append("This text has a few suspicious signs.")
                    RiskLevel.LOW_RISK -> append("No strong scam wording was found.")
                    RiskLevel.UNVERIFIED -> append("There wasn't enough readable text to check.")
                }
                if (textResult.scamRisk.reasons.isNotEmpty()) {
                    append("\nWatch for: ")
                    append(textResult.scamRisk.reasons.take(3).joinToString(", ") {
                        it.substringAfter(": ").substringBefore(" (weight:")
                    })
                }
            }
            append("\n\nBefore sharing, check the original source if something feels off.")
        }
    }

    private fun signalText(score: Float?): String {
        return when (MediaVerdict.classify(score ?: Float.NaN)) {
            MediaVerdict.Signal.LIKELY -> "Likely — PRISM found strong signs."
            MediaVerdict.Signal.MIXED -> "Possible — a few signs were found."
            MediaVerdict.Signal.NOT_LIKELY -> "No strong signs found."
            MediaVerdict.Signal.NOT_FOUND -> "Couldn't get a clear result."
        }
    }

    private fun refreshState() {
        analyze.isEnabled = kind == Kind.IMAGE || kind == Kind.VIDEO
        status.text = "Your media is checked on this phone."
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
        runCatching { faceDetector.close() }
        detector.close()
        super.onDestroy()
    }
}
