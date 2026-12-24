package com.prism.quicklens.ui

import android.app.Activity
import android.app.Notification
import android.app.PendingIntent
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.ServiceCompat
import com.google.mlkit.vision.common.InputImage
import com.prism.quicklens.storage.PrismCache
import java.io.File
import java.io.FileOutputStream
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean

/** One-shot screen capture after Android's explicit MediaProjection consent. */
class ScreenCaptureService : Service() {
    companion object {
        const val EXTRA_RESULT_CODE = "com.prism.quicklens.capture.RESULT_CODE"
        const val EXTRA_RESULT_DATA = "com.prism.quicklens.capture.RESULT_DATA"
        private const val CHANNEL_ID = "prism_screen_capture"
        private const val NOTIFICATION_ID = 4207
        private const val ACTION_STOP = "com.prism.quicklens.capture.STOP"
    }

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var worker: HandlerThread? = null
    private val completed = AtomicBoolean(false)
    private val frameProcessing = AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            completed.set(true)
            cleanup()
            stopSelf()
            return START_NOT_STICKY
        }
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        @Suppress("DEPRECATION")
        val resultData = intent?.getParcelableExtra<Intent>(EXTRA_RESULT_DATA)
        if (resultCode != Activity.RESULT_OK || resultData == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        createNotificationChannel()
        val stopIntent = PendingIntent.getService(
            this, 1, Intent(this, ScreenCaptureService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(com.prism.quicklens.R.drawable.ic_prism_mark)
            .setContentTitle("PRISM is inspecting your screen")
            .setContentText("One-time, on-device text extraction.")
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_pause, "Stop", stopIntent).build())
            .setOngoing(true)
            .build()
        ServiceCompat.startForeground(
            this, NOTIFICATION_ID, notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION else 0
        )

        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, resultData)
            startCapture()
        } catch (_: Exception) {
            finishWithText("")
        }
        return START_NOT_STICKY
    }

    private fun startCapture() {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        val display = (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay
        @Suppress("DEPRECATION")
        display.getRealMetrics(metrics)
        val width = metrics.widthPixels.coerceAtLeast(1)
        val height = metrics.heightPixels.coerceAtLeast(1)

        worker = HandlerThread("PrismScreenCapture").apply { start() }
        val handler = Handler(worker!!.looper)
        imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        projection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { finishWithText("") }
        }, handler)
        imageReader?.setOnImageAvailableListener({ reader ->
            if (completed.get() || !frameProcessing.compareAndSet(false, true)) return@setOnImageAvailableListener
            val image = reader.acquireLatestImage() ?: run {
                frameProcessing.set(false)
                return@setOnImageAvailableListener
            }
            try {
                runLocalOcr(imageToBitmap(image))
            } catch (_: Exception) {
                finishWithText("")
            } finally {
                image.close()
            }
        }, handler)
        virtualDisplay = projection?.createVirtualDisplay(
            "PRISM-OneShotScreen", width, height, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface, null, handler
        )
        if (virtualDisplay == null) finishWithText("")
    }

    private fun imageToBitmap(image: Image): Bitmap {
        val plane = image.planes[0]
        val pixelStride = plane.pixelStride
        val rowPadding = plane.rowStride - pixelStride * image.width
        val paddedWidth = image.width + rowPadding / pixelStride
        val padded = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
        padded.copyPixelsFromBuffer(plane.buffer)
        return Bitmap.createBitmap(padded, 0, 0, image.width, image.height).also {
            if (it !== padded) padded.recycle()
        }
    }

    private fun runLocalOcr(bitmap: Bitmap) {
        // Retain one downsampled private-cache frame so Gemini Nano can reason over
        // the visual content, not only OCR text. OCR itself uses the full bitmap.
        val captureFile = runCatching {
            val file = PrismCache.createScreenCaptureFile(this)
            val scale = minOf(1f, 1600f / maxOf(bitmap.width, bitmap.height).toFloat())
            val saved = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else bitmap
            try {
                FileOutputStream(file).use { output ->
                    if (!saved.compress(Bitmap.CompressFormat.JPEG, 82, output)) {
                        throw IllegalStateException("Could not encode the captured screen.")
                    }
                }
            } finally {
                if (saved !== bitmap) saved.recycle()
            }
            file
        }.getOrNull()

        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { result ->
                recognizer.close()
                bitmap.recycle()
                finishWithMedia(result.text.trim().take(24000), captureFile?.absolutePath)
            }
            .addOnFailureListener {
                recognizer.close()
                bitmap.recycle()
                finishWithMedia("", captureFile?.absolutePath)
            }
    }

    private fun finishWithText(text: String) = finishWithMedia(text, null)

    private fun finishWithMedia(text: String, imagePath: String?) {
        if (!completed.compareAndSet(false, true)) return
        val hasImage = !imagePath.isNullOrBlank() && File(imagePath).isFile
        val result = if (hasImage) {
            Intent(this, PrismMultimodalActivity::class.java).apply {
                putExtra(PrismMultimodalActivity.EXTRA_SCREEN_IMAGE_PATH, imagePath)
                putExtra(PrismMultimodalActivity.EXTRA_SCREEN_TEXT, text)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        } else {
            Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_LAUNCH_ACTION, MainActivity.ACTION_SCREEN_TEXT)
                putExtra(MainActivity.EXTRA_SCREEN_TEXT, text)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        }
        startActivity(result)
        cleanup()
        stopSelf()
    }

    private fun cleanup() {
        try { virtualDisplay?.release() } catch (_: Exception) { }
        virtualDisplay = null
        try { imageReader?.close() } catch (_: Exception) { }
        imageReader = null
        try { projection?.stop() } catch (_: Exception) { }
        projection = null
        worker?.quitSafely()
        worker = null
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "PRISM screen inspection", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    override fun onDestroy() {
        // Mark cancelled before stopping MediaProjection; its onStop callback must not relaunch UI.
        completed.set(true)
        cleanup()
        super.onDestroy()
    }
}
