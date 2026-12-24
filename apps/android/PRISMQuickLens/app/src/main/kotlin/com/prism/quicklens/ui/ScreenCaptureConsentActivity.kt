package com.prism.quicklens.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * Transparent, separate-task trampoline for Android's MediaProjection consent dialog.
 *
 * Keeping this window translucent lets the source app remain visible underneath it.
 * The overlay bubble is hidden before this Activity is launched, so the one-frame
 * capture contains the user's source app rather than PRISM's own controls.
 */
class ScreenCaptureConsentActivity : AppCompatActivity() {

    private val captureConsentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val captureIntent = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, result.data)
            }
            try {
                ContextCompat.startForegroundService(this, captureIntent)
            } catch (_: Exception) {
                restoreFloatingLens()
                Toast.makeText(
                    this,
                    "Screen inspection could not start. Please try again.",
                    Toast.LENGTH_LONG
                ).show()
            }
        } else {
            restoreFloatingLens()
            Toast.makeText(
                this,
                "Screen inspection cancelled. Nothing was captured.",
                Toast.LENGTH_SHORT
            ).show()
        }
        finishWithoutAnimation()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // No PRISM content is rendered. The source app remains visible below this window.
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.attributes = window.attributes.apply { dimAmount = 0f }

        val projectionManager =
            getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager

        window.decorView.post {
            if (!isFinishing && !isDestroyed) {
                captureConsentLauncher.launch(projectionManager.createScreenCaptureIntent())
            }
        }
    }

    private fun restoreFloatingLens() {
        try {
            startService(Intent(this, FloatingLensService::class.java).apply {
                action = "com.prism.quicklens.action.SHOW_LENS"
            })
        } catch (_: Exception) {
            // The user can reopen PRISM and re-enable the lens if Android blocks restart.
        }
    }

    private fun finishWithoutAnimation() {
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
