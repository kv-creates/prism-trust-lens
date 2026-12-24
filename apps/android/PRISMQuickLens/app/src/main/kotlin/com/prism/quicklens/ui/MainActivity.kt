package com.prism.quicklens.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.text.method.LinkMovementMethod
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.prism.quicklens.R
import com.prism.quicklens.database.AppDatabase
import com.prism.quicklens.di.AppModule
import com.prism.quicklens.storage.PrismCache
import com.prism.quicklens.ml.ScanEngine
import com.prism.quicklens.network.RealPrismApi
import com.prism.quicklens.network.PrismServerConfig
import com.prism.quicklens.model.ContentType
import com.prism.quicklens.model.OverallState
import com.prism.quicklens.model.RiskLevel
import com.prism.quicklens.model.ScanHistoryEntity
import com.prism.quicklens.model.ScanResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.cancel
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_LAUNCH_ACTION = "com.prism.quicklens.extra.LAUNCH_ACTION"
        const val ACTION_TEXT = "TEXT"
        const val ACTION_IMAGE = "IMAGE"
        const val ACTION_HOME = "HOME"
        const val ACTION_SCREEN = "SCREEN"
        const val ACTION_SCREEN_TEXT = "SCREEN_TEXT"
        const val EXTRA_SCREEN_TEXT = "com.prism.quicklens.extra.SCREEN_TEXT"
    }

    private val coroutineScope = CoroutineScope(Job() + Dispatchers.Main)
    private lateinit var container: ViewGroup

    private var currentScanResult: ScanResult? = null
    private var currentImageUri: Uri? = null
    private var currentImageFile: File? = null
    private var pendingCameraUri: Uri? = null
    private var ocrRequestToken: Int = 0
    private var activeOcrClose: (() -> Unit)? = null
    private var overlayPermissionRequested = false

    // Legacy fallback for all Android versions
    private val pickImageLegacyLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        onImageSelected(uri)
    }

    // Camera capture launcher
    private val captureImageLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val resultUri = pendingCameraUri
        pendingCameraUri = null
        if (success && resultUri != null) {
            onImageSelected(resultUri)
        } else {
            showContentSelection()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        container = findViewById(R.id.container)

        // Route explicit overlay actions and incoming content before choosing a start screen.
        if (!handleLaunchAction(intent) && !handleShareIntent(intent)) {
            coroutineScope.launch {
                val onboardingCompleted = AppModule.settings().hasCompletedOnboarding()
                if (!isFinishing && !isDestroyed) {
                    if (onboardingCompleted) showHome() else showOnboarding()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!::container.isInitialized) return
        coroutineScope.launch {
            val settings = AppModule.settings()
            val lensEnabled = settings.loadSettings().floatingLensEnabled
            val hasOverlayPermission = Settings.canDrawOverlays(this@MainActivity)

            if (lensEnabled && hasOverlayPermission) {
                startFloatingLensService()
            } else if (lensEnabled && (overlayPermissionRequested || !hasOverlayPermission)) {
                // Do not leave the switch looking enabled after permission is denied or revoked.
                settings.setFloatingLensEnabled(false)
                container.findViewById<Switch>(R.id.switchFloatingLens)?.isChecked = false
                if (overlayPermissionRequested) {
                    Toast.makeText(
                        this@MainActivity,
                        "Overlay permission was not granted. The floating lens remains off.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            overlayPermissionRequested = false
        }
    }

    private fun handleLaunchAction(intent: Intent): Boolean {
        return when (intent.getStringExtra(EXTRA_LAUNCH_ACTION)) {
            ACTION_TEXT -> {
                showOcrPreview("")
                true
            }
            ACTION_IMAGE -> {
                startActivity(Intent(this, PrismMultimodalActivity::class.java))
                true
            }
            ACTION_HOME -> {
                showHome()
                true
            }
            ACTION_SCREEN -> {
                Toast.makeText(
                    this,
                    "To inspect another app, return to it and tap the floating PRISM lens.",
                    Toast.LENGTH_LONG
                ).show()
                showHome()
                true
            }
            ACTION_SCREEN_TEXT -> {
                currentImageUri = null
                showOcrPreview(intent.getStringExtra(EXTRA_SCREEN_TEXT).orEmpty())
                // Screen capture temporarily hides the lens so it cannot appear in the frame.
                // Restore it after OCR returns, respecting the user's saved toggle.
                coroutineScope.launch {
                    if (AppModule.settings().loadSettings().floatingLensEnabled) {
                        startFloatingLensService()
                    }
                }
                true
            }
            else -> false
        }
    }

    private fun handleShareIntent(intent: Intent): Boolean {
        val action = intent.action
        val type = intent.type

        if (action == Intent.ACTION_PROCESS_TEXT) {
            currentImageUri = null
            val selected = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
            showOcrPreview(selected)
            return true
        }

        if (action == Intent.ACTION_SEND || action == Intent.ACTION_SEND_MULTIPLE) {
            if ("text/plain" == type) {
                intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.let { text ->
                    if (text.isNotBlank()) {
                        currentImageUri = null
                        showOcrPreview(text)
                        return true
                    }
                }
            }
            if (type?.startsWith("image/") == true) {
                val sharedUri = if (action == Intent.ACTION_SEND_MULTIPLE) {
                    intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.firstOrNull()
                } else {
                    intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                } ?: intent.data
                sharedUri?.let { shared ->
                    val mediaIntent = Intent(this, PrismMultimodalActivity::class.java)
                    mediaIntent.setAction(Intent.ACTION_SEND)
                    mediaIntent.setType(type)
                    mediaIntent.putExtra(Intent.EXTRA_STREAM, shared)
                    mediaIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    startActivity(mediaIntent)
                    return true
                }
            }
        }
        return false
    }

    private fun onImageSelected(uri: Uri?) {
        if (uri == null) {
            // User cancelled picker
            showContentSelection()
            return
        }
        currentImageUri = uri
        showImagePreviewWithUri(uri)
    }

    private fun showImagePreviewWithUri(uri: Uri) {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_image_preview, container, false)
        container.removeAllViews()
        container.addView(view)

        val ivImage = view.findViewById<ImageView>(R.id.ivSelectedImage)
        val tvEmpty = view.findViewById<TextView>(R.id.tvImageEmpty)
        val tvInfo = view.findViewById<TextView>(R.id.tvImageInfo)
        val btnBack = view.findViewById<Button>(R.id.btnImgBack)
        val btnAnalyze = view.findViewById<Button>(R.id.btnImgAnalyze)

        currentImageUri = uri
        btnAnalyze.isEnabled = false
        try {
            val bitmap = decodePreviewBitmap(uri)
            if (bitmap != null) {
                ivImage.setImageBitmap(bitmap)
                tvEmpty.visibility = View.GONE
                ivImage.visibility = View.VISIBLE
                tvInfo.text = "Image ready. PRISM will extract readable text with offline OCR; it does not authenticate the image itself."
                btnAnalyze.isEnabled = true
            } else {
                tvEmpty.visibility = View.VISIBLE
                ivImage.visibility = View.GONE
                tvInfo.text = "This image could not be decoded. Try another image or screenshot."
            }
        } catch (_: Exception) {
            tvEmpty.visibility = View.VISIBLE
            ivImage.visibility = View.GONE
            tvInfo.text = "This image could not be opened. Try another image or screenshot."
        }

        btnBack.setOnClickListener {
            currentImageUri = null
            showContentSelection()
        }
        btnAnalyze.setOnClickListener {
            currentImageUri?.let(::runOcrOnImage)
        }
    }

    /** Decode a bounded preview; OCR still receives the original Uri. */
    private fun decodePreviewBitmap(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        val maxDimension = 1600
        while (bounds.outWidth / sampleSize > maxDimension ||
            bounds.outHeight / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }

    private fun runOcrOnImage(imageUri: Uri) {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_analysis_progress, container, false)
        container.removeAllViews()
        container.addView(view)
        view.findViewById<TextView>(R.id.tvProgressTitle).text = "Reading image text"
        view.findViewById<TextView>(R.id.tvProgressSubtitle).text =
            "Bundled Latin OCR runs on this device. Image pixels are not uploaded."

        // Cancel and release any previous recognition request before starting another.
        ocrRequestToken += 1
        val requestToken = ocrRequestToken
        activeOcrClose?.invoke()
        activeOcrClose = null

        val btnCancel = view.findViewById<Button>(R.id.btnCancelScan)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val closed = AtomicBoolean(false)

        fun closeRecognizer() {
            if (closed.compareAndSet(false, true)) {
                recognizer.close()
            }
        }

        activeOcrClose = { closeRecognizer() }
        btnCancel.setOnClickListener {
            ocrRequestToken += 1
            closeRecognizer()
            activeOcrClose = null
            showImagePreviewWithUri(imageUri)
        }

        try {
            // ML Kit's bundled Latin model is packaged in the APK and runs on-device.
            val inputImage = InputImage.fromFilePath(applicationContext, imageUri)
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    closeRecognizer()
                    if (requestToken != ocrRequestToken || isFinishing || isDestroyed) {
                        return@addOnSuccessListener
                    }
                    activeOcrClose = null

                    val extractedText = visionText.text.trim()
                    if (extractedText.isEmpty()) {
                        Toast.makeText(
                            this,
                            "No readable text detected. You can enter text manually.",
                            Toast.LENGTH_LONG
                        ).show()
                        showOcrPreview("")
                    } else {
                        showOcrPreview(extractedText)
                    }
                }
                .addOnFailureListener { error ->
                    closeRecognizer()
                    if (requestToken != ocrRequestToken || isFinishing || isDestroyed) {
                        return@addOnFailureListener
                    }
                    activeOcrClose = null
                    Toast.makeText(
                        this,
                        "OCR failed: ${error.localizedMessage ?: "Please try another image."}",
                        Toast.LENGTH_LONG
                    ).show()
                    showImagePreviewWithUri(imageUri)
                }
        } catch (error: Exception) {
            closeRecognizer()
            if (requestToken == ocrRequestToken && !isFinishing && !isDestroyed) {
                activeOcrClose = null
                Toast.makeText(
                    this,
                    "Could not read this image: ${error.localizedMessage ?: "Please choose it again."}",
                    Toast.LENGTH_LONG
                ).show()
                showImagePreviewWithUri(imageUri)
            }
        }
    }

    private fun showOnboarding() {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_onboarding, container, false)
        container.removeAllViews()
        container.addView(view)

        val btnGetStarted = view.findViewById<Button>(R.id.btnGetStarted)
        val btnSkip = view.findViewById<Button>(R.id.btnSkip)

        btnGetStarted.setOnClickListener { completeOnboardingAndOpenHome() }
        btnSkip.setOnClickListener { completeOnboardingAndOpenHome() }
    }

    private fun completeOnboardingAndOpenHome() {
        coroutineScope.launch {
            try {
                AppModule.settings().setOnboardingCompleted(true)
            } catch (_: Exception) {
                // Continue into the app even if settings persistence is temporarily unavailable.
            }
            if (!isFinishing && !isDestroyed) showHome()
        }
    }

    private fun showHome() {
        currentImageUri = null
        val view = LayoutInflater.from(this).inflate(R.layout.screen_home, container, false)
        container.removeAllViews()
        container.addView(view)

        val btnScan = view.findViewById<Button>(R.id.btnScanContent)
        val btnHistory = view.findViewById<Button>(R.id.btnScanHistory)
        val btnSettings = view.findViewById<Button>(R.id.btnSettings)
        val switchLens = view.findViewById<Switch>(R.id.switchFloatingLens)

        btnScan.setOnClickListener { showContentSelection() }
        btnHistory.setOnClickListener { showScanHistory() }
        btnSettings.setOnClickListener { showPrivacySettings() }

        var applyingStoredLensState = true
        coroutineScope.launch {
            switchLens.isChecked = AppModule.settings().loadSettings().floatingLensEnabled
            applyingStoredLensState = false
        }
        switchLens.setOnCheckedChangeListener { _, isChecked ->
            if (applyingStoredLensState) return@setOnCheckedChangeListener
            coroutineScope.launch {
                AppModule.settings().setFloatingLensEnabled(isChecked)
                if (isChecked) startFloatingLensService() else stopFloatingLensService()
            }
        }
    }

    private fun showContentSelection() {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_content_selection, container, false)
        container.removeAllViews()
        container.addView(view)

        val btnInspectScreen = view.findViewById<Button>(R.id.btnInspectScreen)
        val btnSelectText = view.findViewById<Button>(R.id.btnSelectText)
        val btnImportImage = view.findViewById<Button>(R.id.btnImportImage)
        val btnShare = view.findViewById<Button>(R.id.btnShareToPrism)
        val btnScreenshot = view.findViewById<Button>(R.id.btnChooseScreenshot)
        val btnCapture = view.findViewById<Button>(R.id.btnStartCapture)

        btnInspectScreen.setOnClickListener {
            Toast.makeText(
                this,
                "Return to the app you want to inspect, then tap the floating PRISM lens.",
                Toast.LENGTH_LONG
            ).show()
            showHome()
        }
        btnSelectText.setOnClickListener {
            currentImageUri = null
            showOcrPreview("")
        }
        btnImportImage.setOnClickListener {
            startActivity(Intent(this, PrismMultimodalActivity::class.java))
        }
        btnShare.setOnClickListener {
            Toast.makeText(
                this,
                "Open the source app, select Share, then choose PRISM QuickLens.",
                Toast.LENGTH_LONG
            ).show()
        }
        btnScreenshot.setOnClickListener {
            startActivity(Intent(this, PrismMultimodalActivity::class.java))
        }
        btnCapture.setOnClickListener {
            // Create a file for camera capture
            val file = createImageFile()
            if (file != null) {
                currentImageFile = file
                val photoUri = FileProvider.getUriForFile(
                    this,
                    "${packageName}.fileprovider",
                    file
                )
                pendingCameraUri = photoUri
                captureImageLauncher.launch(photoUri)
            }
        }
    }

    private fun showOcrPreview(initialText: String) {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_ocr_preview, container, false)
        container.removeAllViews()
        container.addView(view)

        val etText = view.findViewById<android.widget.EditText>(R.id.etOcrText)
        etText.setText(initialText)
        if (initialText.isBlank()) {
            etText.requestFocus()
            etText.post {
                (getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager)
                    ?.showSoftInput(etText, InputMethodManager.SHOW_IMPLICIT)
            }
        }

        val btnBack = view.findViewById<Button>(R.id.btnOcrBack)
        val btnAnalyze = view.findViewById<Button>(R.id.btnOcrAnalyze)

        btnBack.setOnClickListener {
            val selectedImage = currentImageUri
            if (selectedImage != null) {
                // Keep the URI alive so the image preview can be analysed again.
                showImagePreviewWithUri(selectedImage)
            } else {
                showContentSelection()
            }
        }
        btnAnalyze.setOnClickListener {
            (getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager)
                ?.hideSoftInputFromWindow(etText.windowToken, 0)
            val text = etText.text.toString()
            if (text.isNotBlank()) {
                runScan(text)
            } else {
                // No text to analyze - show empty result
                val emptyResult = ScanResult(
                    contentId = java.util.UUID.randomUUID().toString(),
                    contentType = if (currentImageUri != null) ContentType.IMAGE else ContentType.TEXT,
                    language = "en",
                    scamRisk = com.prism.quicklens.model.ScamRiskAssessment(
                        level = RiskLevel.UNVERIFIED,
                        score = 0.0,
                        reasons = emptyList(),
                    ),
                    mediaAuthenticity = com.prism.quicklens.model.MediaAuthenticityResult(
                        status = com.prism.quicklens.model.MediaAuthenticityStatus.NOT_ASSESSED,
                    ),
                    claimVerification = com.prism.quicklens.model.ClaimVerificationResult(
                        status = com.prism.quicklens.model.ClaimVerificationStatus.NOT_CHECKED,
                    ),
                    provenance = com.prism.quicklens.model.ProvenanceResult(
                        status = com.prism.quicklens.model.ProvenanceStatus.NOT_CHECKED,
                        note = "No readable text was detected in the image.",
                    ),
                    overallState = OverallState.UNVERIFIED,
                    reasonCodes = listOf("No readable text detected"),
                    evidenceSummary = "No readable text was found. PRISM could not assess scam signals in this image.",
                    recommendedActions = listOf(
                        "Try a clearer image with legible text",
                        "Manually enter the text if you suspect fraud",
                        "Verify independently through official channels"
                    ),
                    unverifiedItems = listOf("Media authenticity", "Claim verification", "Media provenance"),
                )
                currentScanResult = emptyResult
                coroutineScope.launch {
                    saveScanToHistory(emptyResult, "")
                }
                showTrustCard(emptyResult)
            }
        }
    }

    private fun runScan(text: String) {
        showAnalysisProgress(text)
        coroutineScope.launch {
            try {
                // The offline model always runs first and remains the source of scam-risk scoring.
                val contentType = if (currentImageUri != null) ContentType.IMAGE else ContentType.TEXT
                val localResult = withContext(Dispatchers.Default) {
                    AppModule.engine().analyzeText(text).copy(contentType = contentType)
                }

                // Online lookup is opt-in and only adds published references. It never overrides
                // the local risk score or labels a claim true/false based on a publisher rating.
                val settings = AppModule.settings().loadSettings()
                val localServerUrl = PrismServerConfig.get(this@MainActivity)
                val result = if (settings.onlineVerificationEnabled && localServerUrl.isNotBlank()) {
                    try {
                        RealPrismApi(localServerUrl).analyzeText(localResult, text)
                    } catch (_: Exception) {
                        localResult.copy(
                            claimVerification = com.prism.quicklens.model.ClaimVerificationResult(
                                status = com.prism.quicklens.model.ClaimVerificationStatus.UNAVAILABLE,
                                evidence = listOf("Online fact-check lookup is unavailable. The local assessment is still shown."),
                            ),
                            evidenceSummary = localResult.evidenceSummary +
                                " Online fact-check lookup was unavailable; no online conclusion was made.",
                        )
                    }
                } else {
                    localResult
                }

                currentScanResult = result
                saveScanToHistory(result, text)
                if (!isFinishing && !isDestroyed) showTrustCard(result)
            } catch (_: Exception) {
                if (!isFinishing && !isDestroyed) {
                    Toast.makeText(
                        this@MainActivity,
                        "The local scan could not be completed. Please try again.",
                        Toast.LENGTH_LONG
                    ).show()
                    showOcrPreview(text)
                }
            }
        }
    }

    private fun showAnalysisProgress(text: String) {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_analysis_progress, container, false)
        container.removeAllViews()
        container.addView(view)

        view.findViewById<TextView>(R.id.tvProgressTitle).text = "Assessing scam signals"
        view.findViewById<TextView>(R.id.tvProgressSubtitle).text =
            "The English scam-signal model runs locally first. Optional published fact-check lookup runs only when enabled in Settings."

        view.findViewById<Button>(R.id.btnCancelScan).setOnClickListener {
            showOcrPreview(text)
        }
    }

    private suspend fun saveScanToHistory(result: ScanResult, contentPreview: String) {
        withContext(Dispatchers.IO) {
            try {
                val db = AppDatabase.getDatabase(applicationContext)
                db.scanDao().insert(ScanHistoryEntity(
                    id = java.util.UUID.randomUUID().toString(),
                    contentType = result.contentType.name,
                    contentPreview = contentPreview.take(100),
                    overallState = result.overallState.name,
                    scamLevel = result.scamRisk.level.name,
                    score = result.scamRisk.score,
                    timestampMs = result.timestampMs,
                ))
            } catch (e: Exception) {
                // Database errors are non-fatal
            }
        }
    }

    private fun showTrustCard(result: ScanResult) {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_trust_card, container, false)
        container.removeAllViews()
        container.addView(view)

        val tvOverallState = view.findViewById<TextView>(R.id.tvOverallState)
        val tvEvidenceSummary = view.findViewById<TextView>(R.id.tvEvidenceSummary)
        val tvScamRisk = view.findViewById<TextView>(R.id.tvScamRisk)
        val tvScamReasons = view.findViewById<TextView>(R.id.tvScamReasons)
        val tvEvidenceDetail = view.findViewById<TextView>(R.id.tvEvidenceDetail)
        val tvMediaTitle = view.findViewById<TextView>(R.id.tvMediaAuthenticityTitle)
        val tvMediaBody = view.findViewById<TextView>(R.id.tvMediaAuthenticityBody)
        val tvClaimTitle = view.findViewById<TextView>(R.id.tvClaimCredibilityTitle)
        val tvClaimBody = view.findViewById<TextView>(R.id.tvClaimCredibilityBody)
        val tvProvenanceTitle = view.findViewById<TextView>(R.id.tvProvenanceTitle)
        val tvProvenanceBody = view.findViewById<TextView>(R.id.tvProvenanceBody)
        val llActions = view.findViewById<LinearLayout>(R.id.llActions)
        val btnDone = view.findViewById<Button>(R.id.btnTrustCardDone)

        // Overall state is independent of the scam-risk dimension.
        tvOverallState.text = result.overallState.label
        tvOverallState.setTextColor(result.overallState.color)
        tvEvidenceSummary.text = result.evidenceSummary

        val scamLabel = result.scamRisk.level.label.replace('_', ' ')
        tvScamRisk.text = "Scam / manipulation risk  ·  $scamLabel"
        tvScamRisk.setTextColor(result.scamRisk.level.color)
        tvScamReasons.text = if (result.scamRisk.reasons.isEmpty()) {
            "No strong model indicators matched. This is not a safety guarantee."
        } else {
            result.scamRisk.reasons.joinToString("  •  ")
        }

        val mediaDescription = when (result.mediaAuthenticity.status) {
            com.prism.quicklens.model.MediaAuthenticityStatus.NOT_ASSESSED ->
                "Not assessed. OCR can read visible text, but this build does not test image, audio or video manipulation."
            com.prism.quicklens.model.MediaAuthenticityStatus.AUTHENTIC ->
                "No manipulation indicators were found by the configured media checks."
            com.prism.quicklens.model.MediaAuthenticityStatus.MANIPULATED ->
                "Manipulation indicators were reported by the configured media checks."
            com.prism.quicklens.model.MediaAuthenticityStatus.SUSPICIOUS ->
                "Some media signals need further review."
        }
        tvMediaTitle.text = "Media authenticity  ·  " +
            result.mediaAuthenticity.status.name.replace('_', ' ')
        tvMediaBody.text = mediaDescription

        val claimDescription = when (result.claimVerification.status) {
            com.prism.quicklens.model.ClaimVerificationStatus.NOT_CHECKED ->
                "Not checked. Enable optional online fact-check lookup in settings to search published reviews."
            com.prism.quicklens.model.ClaimVerificationStatus.MATCHES_FOUND ->
                "Published fact-check references were found. Their publisher ratings are shown as reported; PRISM does not convert them into a true/false verdict."
            com.prism.quicklens.model.ClaimVerificationStatus.NO_MATCH ->
                "No matching published fact-check was found. A missing match does not mean the claim is true or false."
            com.prism.quicklens.model.ClaimVerificationStatus.UNAVAILABLE ->
                "Online fact-check lookup is unavailable. The on-device scam-risk assessment remains available."
            com.prism.quicklens.model.ClaimVerificationStatus.SUPPORTED ->
                "Available evidence supports this claim."
            com.prism.quicklens.model.ClaimVerificationStatus.CONTRADICTED ->
                "Available evidence contradicts this claim."
            com.prism.quicklens.model.ClaimVerificationStatus.MISLEADING ->
                "Available evidence suggests the claim is presented misleadingly."
            com.prism.quicklens.model.ClaimVerificationStatus.UNVERIFIABLE ->
                "There is not enough reliable evidence to assess this claim."
        }
        tvClaimTitle.text = "Published claim checks  ·  " +
            result.claimVerification.status.name.replace('_', ' ')
        tvClaimBody.text = claimDescription

        val provenanceDescription = when (result.provenance.status) {
            com.prism.quicklens.model.ProvenanceStatus.NOT_CHECKED ->
                result.provenance.note ?: "Not checked. Missing provenance does not mean content is fake."
            com.prism.quicklens.model.ProvenanceStatus.CREDENTIALS_PRESENT ->
                "Content credentials or provenance metadata were reported as present."
            com.prism.quicklens.model.ProvenanceStatus.CREDENTIALS_ABSENT ->
                "No provenance credentials were found. Their absence does not prove fakery."
            com.prism.quicklens.model.ProvenanceStatus.NOT_APPLICABLE ->
                "Provenance metadata is not applicable to this input."
        }
        tvProvenanceTitle.text = "Media provenance  ·  " +
            result.provenance.status.name.replace('_', ' ')
        tvProvenanceBody.text = provenanceDescription

        val evidenceLines = mutableListOf<String>()
        val reasons = result.scamRisk.reasons.joinToString(", ").ifBlank { "No strong indicators matched." }
        evidenceLines.add("Scam-risk indicators: $reasons")
        evidenceLines.add("Media authenticity: ${result.mediaAuthenticity.status.name.replace('_', ' ')}")
        evidenceLines.add("Published claim checks: ${result.claimVerification.status.name.replace('_', ' ')}")
        result.claimVerification.evidence.forEach { evidenceLines.add(it) }
        evidenceLines.add("Media provenance: ${result.provenance.status.name.replace('_', ' ')}")
        if (result.reasonCodes.isNotEmpty()) {
            evidenceLines.add("")
            evidenceLines.add("Model reason codes:")
            evidenceLines.addAll(result.reasonCodes)
        }
        if (result.unverifiedItems.isNotEmpty()) {
            evidenceLines.add("")
            evidenceLines.add("Limitations / not assessed:")
            evidenceLines.addAll(result.unverifiedItems.distinct().map { "•  $it" })
        }
        tvEvidenceDetail.text = evidenceLines.joinToString("\n")
        tvEvidenceDetail.movementMethod = LinkMovementMethod.getInstance()

        // Recommended actions are guidance, not inert buttons.
        llActions.removeAllViews()
        for (action in result.recommendedActions) {
            val actionView = TextView(this).apply {
                text = "•  $action"
                textSize = 14f
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.onSurface))
                val padding = (14 * resources.displayMetrics.density).toInt()
                setPadding(padding, padding, padding, padding)
                background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_prism_option)
                contentDescription = action
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.topMargin = (8 * resources.displayMetrics.density).toInt()
            llActions.addView(actionView, params)
        }

        btnDone.setOnClickListener { showHome() }
    }

    private fun showScanHistory() {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_scan_history, container, false)
        container.removeAllViews()
        container.addView(view)

        val btnBack = view.findViewById<Button>(R.id.btnHistoryBack)
        btnBack.setOnClickListener { showHome() }

        // Load and display history
        coroutineScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val db = AppDatabase.getDatabase(applicationContext)
                    val scans = db.scanDao().getAllScans().first()
                    withContext(Dispatchers.Main) {
                        renderHistoryList(view, scans)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    // Database error - show empty state
                }
            }
        }
    }

    private fun renderHistoryList(view: View, scans: List<ScanHistoryEntity>) {
        // The inflated screen is a ScrollView; its first child owns the history rows.
        val root = if (view is android.widget.ScrollView) {
            view.getChildAt(0) as? LinearLayout
        } else {
            view as? LinearLayout
        } ?: return

        val emptyIcon = root.findViewById<ImageView>(R.id.ivHistoryEmpty)
        val emptyLabel = root.findViewById<TextView>(R.id.tvHistoryEmpty)
        if (scans.isEmpty()) return

        (emptyIcon?.parent as? View)?.visibility = View.GONE
        emptyLabel?.visibility = View.GONE

        for (scan in scans) {
            val itemView = LayoutInflater.from(this).inflate(
                R.layout.item_history_scan,
                root,
                false
            )
            itemView.findViewById<TextView>(R.id.tvHistoryPreview).text =
                scan.contentPreview.ifBlank { "Text scan" }
            itemView.findViewById<TextView>(R.id.tvHistoryState).text =
                scan.overallState.replace('_', ' ')
            itemView.findViewById<TextView>(R.id.tvHistoryRisk).text =
                scan.scamLevel.replace('_', ' ')
            itemView.findViewById<TextView>(R.id.tvHistoryScore).visibility = View.GONE
            itemView.findViewById<TextView>(R.id.tvHistoryTime).text =
                SimpleDateFormat("MMM dd  ·  HH:mm", Locale.getDefault()).format(Date(scan.timestampMs))

            itemView.findViewById<Button>(R.id.btnHistoryDelete).setOnClickListener {
                coroutineScope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            AppDatabase.getDatabase(applicationContext).scanDao().deleteScan(scan.id)
                        } catch (_: Exception) { }
                    }
                    if (!isFinishing && !isDestroyed) showScanHistory()
                }
            }

            // Keep the Done button last in the scroll content.
            root.addView(itemView, (root.childCount - 1).coerceAtLeast(0))
        }
    }

    private fun showPrivacySettings() {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_privacy_settings, container, false)
        container.removeAllViews()
        container.addView(view)

        val btnDone = view.findViewById<Button>(R.id.btnSettingsDone)
        val btnClearHistory = view.findViewById<Button>(R.id.btnClearHistory)
        val switchOnline = view.findViewById<Switch>(R.id.switchOnlineVerification)
        val tvOnlineStatus = view.findViewById<TextView>(R.id.tvOnlineVerificationStatus)
        val switchLens = view.findViewById<Switch>(R.id.switchFloatingLens)
        val etServerUrl = view.findViewById<EditText>(R.id.etPrismServerUrl)
        val tvServerStatus = view.findViewById<TextView>(R.id.tvPrismServerStatus)
        val btnSaveServer = view.findViewById<Button>(R.id.btnSavePrismServer)
        val btnTestServer = view.findViewById<Button>(R.id.btnTestPrismServer)

        btnDone.setOnClickListener { showHome() }
        btnClearHistory.setOnClickListener {
            coroutineScope.launch {
                withContext(Dispatchers.IO) {
                    try {
                        val db = AppDatabase.getDatabase(applicationContext)
                        db.scanDao().deleteAllScans()
                    } catch (e: Exception) {
                        // Ignore
                    }
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Scan history cleared.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val savedServerUrl = PrismServerConfig.get(this)
        etServerUrl.setText(savedServerUrl)
        tvServerStatus.text = if (savedServerUrl.isBlank()) {
            "No local server connected. Offline text checks still work; full image/video forensics will be unavailable."
        } else {
            "Saved server: " + savedServerUrl
        }

        btnSaveServer.setOnClickListener {
            val entered = etServerUrl.text.toString().trim().trimEnd('/')
            if (entered.isNotBlank() &&
                !entered.startsWith("http://", ignoreCase = true) &&
                !entered.startsWith("https://", ignoreCase = true)
            ) {
                tvServerStatus.text = "Enter a complete URL beginning with http:// or https://."
                return@setOnClickListener
            }
            PrismServerConfig.save(this, entered)
            val configured = entered.isNotBlank()
            switchOnline.isEnabled = configured
            tvOnlineStatus.text = if (configured) {
                "Optional published fact-check lookup is available through your connected local PRISM server."
            } else {
                "No server connected. Offline text scoring remains available."
            }
            tvServerStatus.text = if (configured) {
                "Saved. Keep your phone and computer on the same Wi-Fi, then test the connection."
            } else {
                "Local server address cleared. Offline mode is active."
            }
        }

        btnTestServer.setOnClickListener {
            val entered = etServerUrl.text.toString().trim().trimEnd('/')
            if (entered.isBlank()) {
                tvServerStatus.text = "Enter your computer's local server URL first."
            } else {
                tvServerStatus.text = "Checking local server…"
                coroutineScope.launch {
                    val message = withContext(Dispatchers.IO) {
                        runCatching {
                            val connection = java.net.URL(entered + "/health")
                                .openConnection() as java.net.HttpURLConnection
                            try {
                                connection.connectTimeout = 4000
                                connection.readTimeout = 4000
                                connection.requestMethod = "GET"
                                val code = connection.responseCode
                                val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                                if (code !in 200..299 || !body.contains("status")) {
                                    error("Server returned HTTP " + code)
                                }
                                "Connected. PRISM API health check passed."
                            } finally {
                                connection.disconnect()
                            }
                        }.getOrElse {
                            "Connection failed: " + (it.localizedMessage ?: "check the URL and Wi-Fi")
                        }
                    }
                    if (!isFinishing && !isDestroyed) tvServerStatus.text = message
                }
            }
        }

        val onlineConfigured = savedServerUrl.isNotBlank()
        switchOnline.isEnabled = onlineConfigured
        tvOnlineStatus.text = if (onlineConfigured) {
            "Optional published fact-check lookup uses your local PRISM API when enabled."
        } else {
            "No local API connected. Offline scam-signal assessment still works."
        }
        var applyingOnlineState = true
        coroutineScope.launch {
            val enabled = AppModule.settings().loadSettings().onlineVerificationEnabled
            switchOnline.isEnabled = onlineConfigured
            switchOnline.isChecked = onlineConfigured && enabled
            applyingOnlineState = false
        }
        switchOnline.setOnCheckedChangeListener { _, isChecked ->
            if (applyingOnlineState) return@setOnCheckedChangeListener
            coroutineScope.launch {
                AppModule.settings().setOnlineVerificationEnabled(isChecked)
            }
        }

        var applyingStoredLensState = true
        coroutineScope.launch {
            switchLens.isChecked = AppModule.settings().loadSettings().floatingLensEnabled
            applyingStoredLensState = false
        }
        switchLens.setOnCheckedChangeListener { _, isChecked ->
            if (applyingStoredLensState) return@setOnCheckedChangeListener
            coroutineScope.launch {
                AppModule.settings().setFloatingLensEnabled(isChecked)
                if (isChecked) startFloatingLensService() else stopFloatingLensService()
            }
        }
    }

    private fun startFloatingLensService() {
        if (!Settings.canDrawOverlays(this)) {
            requestOverlayPermission()
            return
        }
        val intent = Intent(this, FloatingLensService::class.java).apply {
            action = "com.prism.quicklens.action.SHOW_LENS"
        }
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (_: SecurityException) {
            coroutineScope.launch { AppModule.settings().setFloatingLensEnabled(false) }
            Toast.makeText(this, "Android did not allow the floating lens to start.", Toast.LENGTH_LONG).show()
        } catch (_: IllegalStateException) {
            coroutineScope.launch { AppModule.settings().setFloatingLensEnabled(false) }
            Toast.makeText(this, "Open PRISM first, then enable the floating lens again.", Toast.LENGTH_LONG).show()
        }
    }

    private fun stopFloatingLensService() {
        stopService(Intent(this, FloatingLensService::class.java))
    }

    private fun requestOverlayPermission() {
        overlayPermissionRequested = true
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${packageName}")
        )
        startActivity(intent)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!handleLaunchAction(intent)) {
            handleShareIntent(intent)
        }
    }

    override fun onDestroy() {
        ocrRequestToken += 1
        activeOcrClose?.invoke()
        activeOcrClose = null
        coroutineScope.cancel()
        super.onDestroy()
    }

    private fun createImageFile(): File? =
        runCatching { PrismCache.createCameraFile(this) }.getOrNull()
}
