package com.prism.quicklens.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.method.LinkMovementMethod
import android.text.util.Linkify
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
import com.prism.quicklens.network.PrismServerConfig
import com.prism.quicklens.R
import com.prism.quicklens.di.AppModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

/** One-tap, no-prompt media check. Uploads only after a clear one-time consent. */
class PrismMultimodalActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_SCREEN_IMAGE_PATH = "com.prism.quicklens.media.SCREEN_IMAGE_PATH"
        const val EXTRA_SCREEN_TEXT = "com.prism.quicklens.media.SCREEN_TEXT"
        private const val MAX_UPLOAD_BYTES = 25 * 1024 * 1024
    }

    private enum class Kind { IMAGE, VIDEO, AUDIO }
    private var kind: Kind? = null
    private var uri: Uri? = null
    private var screenPath: String? = null
    private var screenText = ""
    private var preview: Bitmap? = null

    private lateinit var selected: TextView
    private lateinit var status: TextView
    private lateinit var result: TextView
    private lateinit var image: ImageView
    private lateinit var consent: CheckBox
    private lateinit var analyze: Button

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { onPicked(it, Kind.IMAGE) }
    private val pickVideo = registerForActivityResult(ActivityResultContracts.GetContent()) { onPicked(it, Kind.VIDEO) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.screen_media_lab)
        selected = findViewById(R.id.tvSelectedMedia)
        status = findViewById(R.id.tvScanStatus)
        result = findViewById(R.id.tvMediaResult)
        image = findViewById(R.id.ivMediaPreview)
        consent = findViewById(R.id.cbMediaConsent)
        analyze = findViewById(R.id.btnAnalyzeMedia)
        result.movementMethod = LinkMovementMethod.getInstance()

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
        screenPath?.let { if (it.startsWith(cacheDir.absolutePath)) File(it).delete() }
        screenPath = null
        screenText = ""
        preview?.let { if (!it.isRecycled) it.recycle() }
        preview = null
        uri = item
        kind = selectedKind
        image.setImageDrawable(null)
        image.visibility = View.GONE
        consent.isChecked = false
        selected.text = selectedKind.name.lowercase() + " · " + displayName(item)
        when (selectedKind) {
            Kind.IMAGE -> showPreview(decodeImage(item))
            Kind.VIDEO -> result.text = "Video selected. PRISM will inspect representative frames and any readable on-screen text."
            Kind.AUDIO -> result.text = "Voice-clone screening is not enabled in this build. Select an image or video instead."
        }
        refreshState()
    }

    private fun decodeImage(item: Uri): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(item)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) null else {
            var sample = 1
            while (bounds.outWidth / sample > 1280 || bounds.outHeight / sample > 1280) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            contentResolver.openInputStream(item)?.use { BitmapFactory.decodeStream(it, null, options) }
        }
    } catch (_: Exception) {
        null
    }

    private fun showPreview(bitmap: Bitmap?) {
        if (bitmap == null) return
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
            val duration = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L).coerceAtMost(30_000L)
            if (duration <= 0L) return emptyList()
            for (i in 0 until 6) {
                val timeMs = ((duration - 1).coerceAtLeast(0) * i / 5)
                val frame = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: continue
                val scale = minOf(1f, 768f / maxOf(frame.width, frame.height).toFloat())
                val resized = if (scale < 1f) Bitmap.createScaledBitmap(frame, (frame.width * scale).toInt().coerceAtLeast(1), (frame.height * scale).toInt().coerceAtLeast(1), true) else frame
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

    private suspend fun extractOcrContext(): String {
        val collected = StringBuilder()
        if (screenText.isNotBlank()) collected.append(screenText.take(2500)).append("\n")
        val frames = withContext(Dispatchers.IO) {
            when (kind) {
                Kind.IMAGE -> listOfNotNull(screenPath?.let { BitmapFactory.decodeFile(it) } ?: uri?.let { decodeImage(it) })
                Kind.VIDEO -> uri?.let { sampleVideo(it) }.orEmpty()
                else -> emptyList()
            }
        }
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            for (bitmap in frames.take(6)) {
                try {
                    val text = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await().text
                    if (text.isNotBlank()) collected.append(text).append("\n")
                } catch (_: Exception) {
                    // A bad frame or unsupported text region should not cancel the full scan.
                }
            }
        } finally {
            recognizer.close()
            frames.forEach { if (!it.isRecycled) it.recycle() }
        }
        return collected.toString().replace(Regex("\\s+"), " ").take(5000)
    }

    private fun readSelectedMediaBytes(): ByteArray {
        if (!screenPath.isNullOrBlank()) return File(screenPath!!).readBytes().also {
            require(it.size <= MAX_UPLOAD_BYTES) { "Selected screenshot exceeds 25 MB." }
        }
        val item = uri ?: error("Select an image or video first.")
        val output = ByteArrayOutputStream()
        contentResolver.openInputStream(item)?.use { input ->
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count <= 0) break
                total += count
                require(total <= MAX_UPLOAD_BYTES) { "Selected file exceeds 25 MB." }
                output.write(buffer, 0, count)
            }
        } ?: error("Could not open the selected media.")
        return output.toByteArray()
    }

    private fun runAutomaticScan() {
        val current = kind
        if (current != Kind.IMAGE && current != Kind.VIDEO) {
            Toast.makeText(this, "Choose an image or video to scan.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!consent.isChecked) {
            Toast.makeText(this, "Please approve the one-time media scan first.", Toast.LENGTH_LONG).show()
            return
        }
        analyze.isEnabled = false
        status.text = "Reading media and extracting visible text…"
        result.text = "PRISM is checking available detector, provenance and public-source evidence."
        lifecycleScope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { readSelectedMediaBytes() }
                val contextText = extractOcrContext()
                status.text = "Running automatic checks…"
                val localServerUrl = PrismServerConfig.get(this@PrismMultimodalActivity)
                val response = if (localServerUrl.isNotBlank()) {
                    try {
                        withContext(Dispatchers.IO) {
                            postPrismScan(localServerUrl, bytes, current, contextText)
                        }
                    } catch (serverError: Exception) {
                        val direct = withContext(Dispatchers.IO) { runDirectEvidenceChecks(bytes, current, contextText) }
                        direct.put("server_error", serverError.localizedMessage ?: "PRISM server unavailable")
                        direct
                    }
                } else {
                    withContext(Dispatchers.IO) { runDirectEvidenceChecks(bytes, current, contextText) }
                }
                result.text = if (response.has("risk_level")) formatPrismScan(response) else formatDirectEvidence(response, current)
                Linkify.addLinks(result, Linkify.WEB_URLS)
                status.text = "Scan complete · review evidence and limitations"
            } catch (error: Exception) {
                status.text = "Scan could not complete"
                result.text = (error.localizedMessage ?: "An unexpected error occurred.") +
                    "\n\nYour media was not sent unless the scan request had started after your approval."
            } finally {
                analyze.isEnabled = kind == Kind.IMAGE || kind == Kind.VIDEO
            }
        }
    }

    private fun postPrismScan(baseUrl: String, bytes: ByteArray, mediaKind: Kind, contextText: String): JSONObject {
        val base = baseUrl.trim().trimEnd('/')
        val mime = uri?.let { contentResolver.getType(it) } ?: "image/jpeg"
        val filename = (uri?.let { displayName(it) } ?: "prism-screen.jpg").replace("\"", "")
        val fields = linkedMapOf("consent" to "true", "context_text" to contextText.take(5000))
        return postMultipart(base + "/v1/scan/" + mediaKind.name.lowercase(), fields, bytes, mime, filename)
    }

    private fun runDirectEvidenceChecks(bytes: ByteArray, mediaKind: Kind, contextText: String): JSONObject {
        val output = JSONObject()
        output.put("media_kind", mediaKind.name.lowercase())
        output.put("detector_status", "not_available_without_prism_host")
        output.put("context_text_found", contextText.isNotBlank())
        if (mediaKind == Kind.IMAGE) {
            try {
                val mime = uri?.let { contentResolver.getType(it) } ?: "image/jpeg"
                val filename = (uri?.let { displayName(it) } ?: "selected-image.jpg").replace("\"", "")
                val provenance = postMultipart(
                    "https://isgenai.com/v1/check",
                    linkedMapOf("privacy" to "private", "public_receipt" to "false"),
                    bytes,
                    mime,
                    filename
                )
                output.put("provenance_status", "completed")
                output.put("provenance", provenance)
            } catch (error: Exception) {
                output.put("provenance_status", "unavailable")
                output.put("provenance_error", error.localizedMessage ?: "Provenance service unavailable")
            }
        } else {
            output.put("provenance_status", "not_supported_for_video")
        }
        if (contextText.isNotBlank()) {
            try {
                val q = URLEncoder.encode(contextText.take(220), "UTF-8")
                val url = URL("https://api.gdeltproject.org/api/v2/doc/doc?query=" + q + "&mode=ArtList&format=json&maxrecords=6&timespan=3m&sort=HybridRel")
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "PRISM-QuickLens/2.1")
                }
                try {
                    val code = connection.responseCode
                    if (code !in 200..299) error("News search returned HTTP " + code)
                    val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    output.put("news_status", "completed")
                    output.put("news", JSONObject(body))
                } finally {
                    connection.disconnect()
                }
            } catch (error: Exception) {
                output.put("news_status", "unavailable")
                output.put("news_error", error.localizedMessage ?: "Public-news search unavailable")
            }
        } else {
            output.put("news_status", "skipped")
        }
        return output
    }

    private fun postMultipart(
        endpoint: String,
        fields: Map<String, String>,
        bytes: ByteArray,
        mime: String,
        filename: String
    ): JSONObject {
        val boundary = "PRISM-" + UUID.randomUUID().toString()
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15_000
            connection.readTimeout = 180_000
            connection.doOutput = true
            connection.useCaches = false
            connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary)
            DataOutputStream(connection.outputStream).use { output ->
                for ((name, value) in fields) {
                    output.writeBytes("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n")
                    output.write(value.toByteArray(Charsets.UTF_8))
                    output.writeBytes("\r\n")
                }
                output.writeBytes("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + filename + "\"\r\n")
                output.writeBytes("Content-Type: " + mime + "\r\n\r\n")
                output.write(bytes)
                output.writeBytes("\r\n--" + boundary + "--\r\n")
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(body).optString("detail") }.getOrDefault("")
                error(detail.ifBlank { "Provider returned HTTP " + code })
            }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun formatPrismScan(json: JSONObject): String {
        val risk = json.optString("risk_level", "INCONCLUSIVE").replace('_', ' ')
        val detector = json.optJSONObject("detector") ?: JSONObject()
        val local = json.optJSONObject("local_detector") ?: JSONObject()
        val provenance = json.optJSONObject("provenance") ?: JSONObject()
        val matches = json.optJSONObject("visual_matches") ?: JSONObject()
        val news = json.optJSONObject("public_news") ?: JSONObject()
        val factChecks = json.optJSONObject("published_fact_checks") ?: JSONObject()
        val videoAi = json.optJSONObject("video_ai_detector") ?: JSONObject()
        val provenanceEvidence = provenance.optJSONArray("evidence")
        val provenanceRuns = provenance.optJSONArray("adapter_runs")
        val knownCopies = provenance.optJSONObject("known_copy_matches")
        val visualResults = matches.optJSONArray("results")
        return buildString {
            append("PRISM MEDIA REPORT\n")
            append(json.optString("verdict", "AUTHENTICITY NOT DETERMINED"))
            append("\nRisk status: ").append(risk)
            val aiScore = detector.opt("ai_generated_score")
            if (aiScore is Number) append("\nAI-generated media signal: ").append(String.format(java.util.Locale.US, "%.0f/100", aiScore.toDouble() * 100))
            val faceScore = detector.opt("deepfake_score")
            if (faceScore is Number) append("\nFace-manipulation signal: ").append(String.format(java.util.Locale.US, "%.0f/100", faceScore.toDouble() * 100))
            append("\nDetector: ").append(detector.optString("provider", local.optString("provider", "No detector result")))
            if (json.optString("modality") == "video") {
                append("\n\nTEMPORAL VIDEO MODEL")
                if (videoAi.optString("status") == "completed") {
                    append("\n").append(videoAi.optString("provider", "GPTTrace v8"))
                    append("\nPrimary logit: ").append(String.format(java.util.Locale.US, "%.3f", videoAi.optDouble("primary_logit")))
                    append("\nConservative threshold: ").append(if (videoAi.optBoolean("ai_at_served")) "flagged" else "not flagged")
                    append("\nBalanced threshold: ").append(if (videoAi.optBoolean("ai_at_balanced")) "flagged" else "not flagged")
                    append("\nFrames analysed: ").append(videoAi.optInt("frames_analyzed"))
                    append("\nThis model targets fully AI-generated video, not classic face swaps.")
                } else {
                    append("\nUnavailable: ").append(videoAi.optString("message", "No temporal video-model result"))
                }
            }
            append("\n\nPROVENANCE & SOURCE CLUES")
            append(provenance.optString("public_headline", provenance.optString("summary", provenance.optString("label", provenance.optString("status", "Not checked")))))
            val caseUrl = provenance.optString("case_url")
            if (caseUrl.isNotBlank()) append("\nEvidence record: ").append(caseUrl)
            if (provenanceEvidence != null && provenanceEvidence.length() > 0) {
                for (i in 0 until minOf(provenanceEvidence.length(), 4)) {
                    val item = provenanceEvidence.optJSONObject(i) ?: continue
                    val detail = item.optString("summary", item.optString("mechanism"))
                    if (detail.isNotBlank()) append("\n• ").append(detail)
                }
            }
            if (provenanceRuns != null && provenanceRuns.length() > 0) {
                append("\nEvidence adapters:")
                for (i in 0 until minOf(provenanceRuns.length(), 5)) {
                    val item = provenanceRuns.optJSONObject(i) ?: continue
                    val name = item.optString("adapter")
                    val state = item.optString("status", item.optString("outcome"))
                    if (name.isNotBlank()) append("\n- ").append(name).append(" : ").append(state)
                }
            }
            if (knownCopies != null) {
                append("\nKnown-copy matches: ")
                    .append(knownCopies.optInt("exact"))
                    .append(" exact · ")
                    .append(knownCopies.optInt("near_duplicates"))
                    .append(" near-duplicate · ")
                    .append(knownCopies.optInt("possible_variants"))
                    .append(" possible variants")
                val items = knownCopies.optJSONArray("items")
                if (items != null) for (i in 0 until minOf(items.length(), 3)) {
                    val item = items.optJSONObject(i) ?: continue
                    val url = item.optString("url", item.optString("source_url"))
                    val title = item.optString("title", item.optString("label", "Known-copy reference"))
                    if (url.isNotBlank()) append("\n• ").append(title).append("\n  ").append(url)
                }
            }
            val signals = json.optJSONArray("signals")
            if (signals != null && signals.length() > 0) {
                append("\n\nMODEL SIGNALS")
                for (i in 0 until minOf(signals.length(), 6)) {
                    val item = signals.optJSONObject(i) ?: continue
                    append("\n• ").append(item.optString("type"))
                    if (item.has("score")) append(" · ").append(String.format(java.util.Locale.US, "%.0f/100", item.optDouble("score") * 100))
                    if (item.has("primary_logit")) {
                        append(" · logit ").append(String.format(java.util.Locale.US, "%.3f", item.optDouble("primary_logit")))
                        append(" · conservative threshold ").append(if (item.optBoolean("flagged_at_served_threshold")) "flagged" else "not flagged")
                    }
                }
            }
            append("\n\nPUBLIC CONTEXT")
            append("\nVisual search: ").append(matches.optString("status", "not checked"))
            if (visualResults != null) {
                for (frameIndex in 0 until minOf(visualResults.length(), 4)) {
                    val frame = visualResults.optJSONObject(frameIndex) ?: continue
                    val pages = frame.optJSONArray("pages_with_matching_images")
                    if (pages != null) for (i in 0 until minOf(pages.length(), 3)) {
                        val page = pages.optJSONObject(i) ?: continue
                        val url = page.optString("url")
                        val title = page.optString("pageTitle", url)
                        if (url.isNotBlank()) append("\n• ").append(title).append("\n  ").append(url)
                    }
                }
            }
            append("\nNews search: ").append(news.optString("status", "not checked"))
            val articles = news.optJSONArray("articles")
            if (articles != null) for (i in 0 until minOf(articles.length(), 5)) {
                val item = articles.optJSONObject(i) ?: continue
                append("\n• ").append(item.optString("title"))
                if (item.optString("url").isNotBlank()) append("\n  ").append(item.optString("url"))
            }
            append("\nFact-check lookup: ").append(factChecks.optString("status", "not checked"))
            val factMatches = factChecks.optJSONArray("matches")
            if (factMatches != null) for (i in 0 until minOf(factMatches.length(), 4)) {
                val item = factMatches.optJSONObject(i) ?: continue
                append("\n• ").append(item.optString("publisher", "Publisher"))
                    .append(": ").append(item.optString("rating", "Rating not supplied"))
                if (item.optString("title").isNotBlank()) append("\n  ").append(item.optString("title"))
                if (item.optString("url").isNotBlank()) append("\n  ").append(item.optString("url"))
            }
            val limitations = json.optJSONArray("limitations")
            if (limitations != null && limitations.length() > 0) {
                append("\n\nLIMITATIONS")
                for (i in 0 until minOf(limitations.length(), 6)) append("\n• ").append(limitations.optString(i))
            }
            append("\n\nDo not use a low score or missing match as proof that content is genuine.")
        }
    }

    private fun formatDirectEvidence(json: JSONObject, mediaKind: Kind): String {
        val provenance = json.optJSONObject("provenance") ?: JSONObject()
        val verdict = provenance.optJSONObject("verdict") ?: JSONObject()
        val case = provenance.optJSONObject("case") ?: JSONObject()
        val evidence = provenance.optJSONArray("evidence")
        val adapterRuns = json.optJSONArray("adapter_runs")
        val publicResult = json.optJSONObject("public_result") ?: JSONObject()
        val news = json.optJSONObject("news") ?: JSONObject()
        val articles = news.optJSONArray("articles")
        return buildString {
            append("PRISM MEDIA REPORT\n")
            append("RISK STATUS: INCONCLUSIVE")
            append("\nNo hosted PRISM detector URL is configured in this APK. Only direct provenance/news evidence checks were attempted.")
            if (mediaKind == Kind.IMAGE && json.optString("provenance_status") == "completed") {
                append("\n\nPRIVATE PROVENANCE CHECK")
                append("\n").append(publicResult.optString("headline", verdict.optString("label", verdict.optString("code", "Evidence returned; no clear verdict"))))
                append("\n").append(publicResult.optString("summary", verdict.optString("summary", "The provenance service returned evidence fields.")))
                append("\nKnown-copy evidence is limited to the provider's corpus; this is not deepfake classification.")
                if (case.optString("earliest_known_source").isNotBlank()) append("\nEarliest known source: ").append(case.optString("earliest_known_source"))
                if (evidence != null) for (i in 0 until minOf(evidence.length(), 4)) {
                    val item = evidence.optJSONObject(i) ?: continue
                    append("\n• ").append(item.optString("summary", item.optString("mechanism")))
                }
                if (adapterRuns != null) {
                    append("\nEvidence adapters:")
                    for (i in 0 until minOf(adapterRuns.length(), 5)) {
                        val item = adapterRuns.optJSONObject(i) ?: continue
                        append("\n- ").append(item.optString("adapter"))
                            .append(" : ").append(item.optString("status", item.optString("outcome")))
                    }
                }
                if (publicResult.optString("caveat").isNotBlank()) append("\n").append(publicResult.optString("caveat"))
            } else if (mediaKind == Kind.VIDEO) {
                append("\n\nVideo frame classification requires the PRISM hosted model endpoint.")
                append("\nNo AI-generated or face-swap score was fabricated.")
            }
            append("\n\nPUBLIC NEWS CONTEXT")
            if (articles == null || articles.length() == 0) {
                append("\nNo related articles were returned, or there was not enough readable text.")
            } else {
                for (i in 0 until minOf(articles.length(), 5)) {
                    val item = articles.optJSONObject(i) ?: continue
                    append("\n• ").append(item.optString("title"))
                    if (item.optString("url").isNotBlank()) append("\n  ").append(item.optString("url"))
                }
            }
            if (json.optString("server_error").isNotBlank()) append("\n\nPRISM server error: ").append(json.optString("server_error"))
            append("\n\nLIMITS")
            append("\n• isGenAI checks available provenance and known-copy evidence; it is not a deepfake model.")
            append("\n• GDELT indexes monitored public news, not the entire internet.")
            append("\n• No detector result means authenticity remains unknown.")
        }
    }

    private fun refreshState() {
        val current = kind
        analyze.isEnabled = current == Kind.IMAGE || current == Kind.VIDEO
        status.text = if (PrismServerConfig.get(this).isBlank()) {
            "Offline mode. Connect your own computer's PRISM server for local AI image/video classification."
        } else {
            "Ready. One-tap scan will use your computer's local PRISM models after your consent."
        }
    }

    override fun onDestroy() {
        preview?.let { if (!it.isRecycled) it.recycle() }
        preview = null
        screenPath?.let { if (it.startsWith(cacheDir.absolutePath)) File(it).delete() }
        super.onDestroy()
    }
}
