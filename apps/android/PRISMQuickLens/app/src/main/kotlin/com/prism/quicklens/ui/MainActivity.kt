package com.prism.quicklens.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.prism.quicklens.R
import com.prism.quicklens.di.AppModule
import com.prism.quicklens.ml.ScanEngine
import com.prism.quicklens.model.OverallState
import com.prism.quicklens.model.ScanResult
import com.prism.quicklens.model.RiskLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private val coroutineScope = CoroutineScope(Job() + Dispatchers.Main)
    private lateinit var container: ViewGroup

    private var currentScanResult: ScanResult? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        container = findViewById(R.id.container)

        // Request overlay permission if not granted
        if (!Settings.canDrawOverlays(this)) {
            requestOverlayPermission()
        }

        // Show onboarding first
        showOnboarding()
    }

    private fun requestOverlayPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${packageName}"))
        startActivity(intent)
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
        switchLens.setOnCheckedChangeListener { _, isChecked ->
            coroutineScope.launch {
                AppModule.settings().setFloatingLensEnabled(isChecked)
                if (isChecked) {
                    startFloatingLensService()
                } else {
                    stopFloatingLensService()
                }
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
        btnImportImage.setOnClickListener { showImagePreview() }
        btnShare.setOnClickListener { /* handled by share intent */ }
        btnScreenshot.setOnClickListener { showImagePreview() }
        btnCapture.setOnClickListener {
            // MediaProjection - stretch feature
        }
    }

    private fun showImagePreview() {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_image_preview, container, false)
        container.removeAllViews()
        container.addView(view)

        val btnBack = view.findViewById<Button>(R.id.btnImgBack)
        val btnAnalyze = view.findViewById<Button>(R.id.btnImgAnalyze)

        btnBack.setOnClickListener { showContentSelection() }
        btnAnalyze.setOnClickListener {
            showAnalysisProgress()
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

        btnBack.setOnClickListener { showContentSelection() }
        btnAnalyze.setOnClickListener {
            val text = etText.text.toString()
            if (text.isNotBlank()) {
                runScan(text)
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

    private fun runScan(text: String) {
        showAnalysisProgress()
        coroutineScope.launch {
            try {
                val result = AppModule.engine().analyzeText(text)
                currentScanResult = result
                withContext(Dispatchers.Main) {
                    showTrustCard(result)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    // Show error - for now just go back
                    showContentSelection()
                }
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

        val stateColor = when (result.overallState) {
            OverallState.HIGH_RISK -> ContextCompat.getColor(this, R.color.error)
            OverallState.MISLEADING_CONTRADICTED -> ContextCompat.getColor(this, R.color.warning)
            OverallState.EVIDENCE_SUPPORTS -> ContextCompat.getColor(this, R.color.success)
            OverallState.UNVERIFIED -> ContextCompat.getColor(this, R.color.tertiary)
        }
        tvOverallState.setText(result.overallState.label)
        tvOverallState.setTextColor(stateColor)

        tvEvidenceSummary.text = result.evidenceSummary
        tvScamRisk.text = "Scam / Manipulation Risk: ${result.scamRisk.level.label}"
        tvScamReasons.text = result.scamRisk.reasons.joinToString(" • ")
        tvEvidenceDetail.text = result.reasonCodes.joinToString("\n• ") { "• $it" }

        // Add action buttons
        for (action in result.recommendedActions) {
            val btn = Button(this)
            btn.text = action
            btn.setTextColor(ContextCompat.getColor(this, R.color.onPrimary))
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.topMargin = 8
            llActions.addView(btn, params)
        }

        btnDone.setOnClickListener { showHome() }
    }

    private fun showScanHistory() {
        val view = LayoutInflater.from(this).inflate(R.layout.screen_scan_history, container, false)
        container.removeAllViews()
        container.addView(view)

        val btnBack = view.findViewById<Button>(R.id.btnHistoryBack)
        btnBack.setOnClickListener { showHome() }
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
                val db = com.prism.quicklens.database.AppDatabase.getDatabase(this@MainActivity)
                db.scanDao().deleteAllScans()
            }
        }

        switchOffline.setOnCheckedChangeListener { _, isChecked ->
            coroutineScope.launch {
                AppModule.settings().setOfflineModeEnabled(isChecked)
            }
        }

        switchLens.setOnCheckedChangeListener { _, isChecked ->
            coroutineScope.launch {
                AppModule.settings().setFloatingLensEnabled(isChecked)
                if (isChecked) {
                    startFloatingLensService()
                } else {
                    stopFloatingLensService()
                }
            }
        }
    }

    private fun startFloatingLensService() {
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
        startService(intent)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }
}
