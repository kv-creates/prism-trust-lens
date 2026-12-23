package com.prism.quicklens.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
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
import com.prism.quicklens.ml.ScanEngine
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
    }

    private val coroutineScope = CoroutineScope(Job() + Dispatchers.Main)
    private lateinit var container: ViewGroup

    private var currentScanResult: ScanResult? = null
    private var currentImageUri: Uri? = null
    private var currentImageFile: File? = null
    private var ocrRequestToken: Int = 0
    private var activeOcrClose: (() -> Unit)? = null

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
        if (success && currentImageFile != null) {
            onImageSelected(Uri.fromFile(currentImageFile!!))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        container = findViewById(R.id.container)

        // Route explicit overlay actions, selected-text actions and share intents.
        if (!handleLaunchAction(intent)) {
            handleShareIntent(intent)
            if (intent.action != Intent.ACTION_SEND &&
                intent.action != Intent.ACTION_SEND_MULTIPLE &&
                intent.action != Intent.ACTION_PROCESS_TEXT) {
                showOnboarding()
            }
        }
    }

    private fun handleLaunchAction(intent: Intent): Boolean {
        return when (intent.getStringExtra(EXTRA_LAUNCH_ACTION)) {
            ACTION_TEXT -> {
                showOcrPreview("")
                true
            }
            ACTION_IMAGE -> {
                showContentSelection()
                pickImageLegacyLauncher.launch("image/*")
                true
            }
            ACTION_HOME -> {
                showHome()
                true
            }
            else -> false
        }
    }

    private fun handleShareIntent(intent: Intent) {
        val action = intent.action
        val type = intent.type

        if (action == Intent.ACTION_PROCESS_TEXT) {
            val selected = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
            showOcrPreview(selected)
            return
        }

        if (action == Intent.ACTION_SEND || action == Intent.ACTION_SEND_MULTIPLE) {
            if ("text/plain" == type) {
                intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.let { text ->
                    if (text.isNotBlank()) {
                        showOcrPreview(text)
                        return
                    }
                }
            }
            if (type?.startsWith("image/") == true) {
                val sharedUri = if (action == Intent.ACTION_SEND_MULTIPLE) {
                    intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.firstOrNull()
                } else {
                    intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                } ?: intent.data
                sharedUri?.let { uri ->
                    currentImageUri = uri
                    showImagePreviewWithUri(uri)
                    return
                }
            }
        }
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

        // Load and display the image
        try {
            val inputStream: InputStream = contentResolver.openInputStream(uri)!!
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            if (bitmap != null) {
                ivImage.setImageBitmap(bitmap)
                tvEmpty.visibility = View.GONE
                ivImage.visibility = View.VISIBLE
                tvInfo.text = "Selected image (${bitmap.width}x${bitmap.height}) — will be processed locally on your device."
            } else {
                tvEmpty.visibility = View.VISIBLE
                ivImage.visibility = View.GONE
                tvInfo.text = "Could not load this image. Please try a different image."
                btnAnalyze.isEnabled = false
            }
        } catch (e: Exception) {
            tvEmpty.visibility = View.VISIBLE
            ivImage.visibility = View.GONE
            tvInfo.text = "Error loading image: ${e.message}"
            btnAnalyze.isEnabled = false
        }

        btnBack.setOnClickListener {
            currentImageUri = null
            showContentSelection()
        }

        btnAnalyze.setOnClickListener {
            if (currentImageUri != null) {
                runOcrOnImage(currentImageUri!!)
            }
        }
    }

    private fun runOcrOnImage(imageUri: Uri) {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_analysis_progress, container, false)
        container.removeAllViews()
        container.addView(view)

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

        btnGetStarted.setOnClickListener { showHome() }
        btnSkip.setOnClickListener { showHome() }
    }

    private fun showHome() {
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

        val btnSelectText = view.findViewById<Button>(R.id.btnSelectText)
        val btnImportImage = view.findViewById<Button>(R.id.btnImportImage)
        val btnShare = view.findViewById<Button>(R.id.btnShareToPrism)
        val btnScreenshot = view.findViewById<Button>(R.id.btnChooseScreenshot)
        val btnCapture = view.findViewById<Button>(R.id.btnStartCapture)

        btnSelectText.setOnClickListener {
            showOcrPreview("")
        }
        btnImportImage.setOnClickListener {
            pickImageLegacyLauncher.launch("image/*")
        }
        btnShare.setOnClickListener {
            Toast.makeText(
                this,
                "Open the source app, select Share, then choose PRISM QuickLens.",
                Toast.LENGTH_LONG
            ).show()
        }
        btnScreenshot.setOnClickListener {
            pickImageLegacyLauncher.launch("image/*")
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

        val btnBack = view.findViewById<Button>(R.id.btnOcrBack)
        val btnAnalyze = view.findViewById<Button>(R.id.btnOcrAnalyze)

        btnBack.setOnClickListener {
            if (currentImageUri != null) {
                showImagePreviewWithUri(currentImageUri!!)
            } else {
                showContentSelection()
            }
            currentImageUri = null
        }
        btnAnalyze.setOnClickListener {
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
                        level = RiskLevel.LOW_RISK,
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
                    evidenceSummary = "No readable text was found in the provided content.",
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
        showAnalysisProgress()
        coroutineScope.launch {
            try {
                val result = AppModule.engine().analyzeText(text)
                currentScanResult = result
                withContext(Dispatchers.Main) {
                    saveScanToHistory(result, text)
                    showTrustCard(result)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    showContentSelection()
                }
            }
        }
    }

    private fun showAnalysisProgress() {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_analysis_progress, container, false)
        container.removeAllViews()
        container.addView(view)

        val btnCancel = view.findViewById<Button>(R.id.btnCancelScan)
        btnCancel.setOnClickListener { showContentSelection() }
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
        val llActions = view.findViewById<LinearLayout>(R.id.llActions)
        val btnDone = view.findViewById<Button>(R.id.btnTrustCardDone)

        // Set overall state based on scam risk independently
        val stateColor = when (result.scamRisk.level) {
            RiskLevel.HIGH_RISK -> ContextCompat.getColor(this, R.color.error)
            RiskLevel.MEDIUM_RISK -> ContextCompat.getColor(this, R.color.warning)
            RiskLevel.LOW_RISK -> ContextCompat.getColor(this, R.color.success)
            RiskLevel.UNVERIFIED -> ContextCompat.getColor(this, R.color.tertiary)
        }
        tvOverallState.setText(result.scamRisk.level.label)
        tvOverallState.setTextColor(stateColor)

        tvEvidenceSummary.text = result.evidenceSummary

        // Scam risk is separate from claim verification
        val scamLabel = when (result.scamRisk.level) {
            RiskLevel.HIGH_RISK -> "HIGH_RISK"
            RiskLevel.MEDIUM_RISK -> "MEDIUM_RISK"
            RiskLevel.LOW_RISK -> "LOW_RISK"
            RiskLevel.UNVERIFIED -> "UNVERIFIED"
        }
        tvScamRisk.text = "Scam / Manipulation Risk: $scamLabel"
        tvScamReasons.text = result.scamRisk.reasons.joinToString(" • ")

        // Build evidence detail showing what was checked vs not
        val evidenceLines = mutableListOf<String>()
        evidenceLines.add("Scam signals: ${result.scamRisk.reasons.joinToString(", ")}")
        evidenceLines.add("Media authenticity: Not assessed (text-only input)")
        evidenceLines.add("Claim verification: Not checked (offline mode)")
        evidenceLines.add("Media provenance: Not checked")
        evidenceLines.add("")
        evidenceLines.add("Model indicators:")
        evidenceLines.addAll(result.reasonCodes)
        tvEvidenceDetail.text = evidenceLines.joinToString("\n")

        // Recommended actions are guidance, not inert buttons.
        llActions.removeAllViews()
        for (action in result.recommendedActions) {
            val actionView = TextView(this).apply {
                text = "•  $action"
                textSize = 14f
                setTextColor(ContextCompat.getColor(this, R.color.onSurface))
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
        val scrollView = view.parent as? android.widget.ScrollView ?: return
        val root = scrollView.getChildAt(0) as? LinearLayout ?: return

        if (scans.isEmpty()) {
            return // Keep empty state views visible
        }

        // Hide empty state views
        for (i in 0 until root.childCount) {
            val child = root.getChildAt(i)
            if (child.id == R.id.ivHistoryEmpty || child.id == R.id.tvHistoryEmpty) {
                child.visibility = View.GONE
            }
        }

        for (scan in scans) {
            val itemView = LayoutInflater.from(this).inflate(
                R.layout.item_history_scan,
                root,
                false
            )
            itemView.findViewById<TextView>(R.id.tvHistoryPreview).text = scan.contentPreview
            itemView.findViewById<TextView>(R.id.tvHistoryState).text = scan.overallState
            itemView.findViewById<TextView>(R.id.tvHistoryRisk).text = scan.scamLevel
            itemView.findViewById<TextView>(R.id.tvHistoryScore).text = "Score: ${(scan.score * 100).toInt()}%"
            itemView.findViewById<TextView>(R.id.tvHistoryTime).text =
                SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(scan.timestampMs))

            val btnDelete = itemView.findViewById<Button>(R.id.btnHistoryDelete)
            btnDelete.setOnClickListener {
                coroutineScope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            val db = AppDatabase.getDatabase(applicationContext)
                            db.scanDao().deleteScan(scan.id)
                        } catch (e: Exception) {
                            // Ignore
                        }
                    }
                    withContext(Dispatchers.Main) {
                        showScanHistory() // Refresh
                    }
                }
            }

            root.addView(itemView, root.childCount - 1) // Insert before the Done button
        }
    }

    private fun showPrivacySettings() {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_privacy_settings, container, false)
        container.removeAllViews()
        container.addView(view)

        val btnDone = view.findViewById<Button>(R.id.btnSettingsDone)
        val btnClearHistory = view.findViewById<Button>(R.id.btnClearHistory)
        val switchOffline = view.findViewById<Switch>(R.id.switchOfflineMode)
        val switchLens = view.findViewById<Switch>(R.id.switchFloatingLens)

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

        // This build has no live evidence provider; offline assessment is the only active path.
        switchOffline.isChecked = true
        switchOffline.isEnabled = false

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
        // Check overlay permission first
        if (!Settings.canDrawOverlays(this)) {
            requestOverlayPermission()
            return
        }
        val intent = Intent(this, FloatingLensService::class.java)
        intent.action = "com.prism.quicklens.action.SHOW_LENS"
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun stopFloatingLensService() {
        val intent = Intent(this, FloatingLensService::class.java)
        intent.action = "com.prism.quicklens.action.HIDE_LENS"
        stopService(intent)
    }

    private fun requestOverlayPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${packageName}"))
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
        super.onDestroy()
    }

    private fun createImageFile(): File? {
        return try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
            File(storageDir, "PRISM_$timeStamp.jpg")
        } catch (e: Exception) {
            null
        }
    }
}
