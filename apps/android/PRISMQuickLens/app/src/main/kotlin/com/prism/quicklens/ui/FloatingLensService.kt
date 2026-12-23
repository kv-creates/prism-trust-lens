package com.prism.quicklens.ui

import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.ServiceCompat
import com.prism.quicklens.R
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * User-invoked contextual overlay.
 *
 * The service does not read another app's window, clipboard or accessibility tree.
 * Every inspection route requires an explicit Android selection, share or picker action.
 */
class FloatingLensService : Service() {
    private lateinit var windowManager: WindowManager
    private var floatingLens: View? = null
    private var panelView: View? = null
    private var lensParams: WindowManager.LayoutParams? = null

    private var downRawX = 0f
    private var downRawY = 0f
    private var downWindowX = 0
    private var downWindowY = 0
    private var isDragging = false

    private companion object {
        const val CHANNEL_ID = "prism_lens_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_HIDE = "com.prism.quicklens.action.HIDE_LENS"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_HIDE) {
            hideFloatingLens()
            stopSelf()
        } else {
            showFloatingLens()
        }
        return START_NOT_STICKY
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun createNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PRISM Lens",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shown while the user-enabled PRISM lens is active"
                enableLights(false)
                enableVibration(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("PRISM QuickLens is ready")
            .setContentText("Tap the lens to choose content to inspect")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()

        // A visible, user-started overlay is a special-use foreground service.
        val serviceType = if (Build.VERSION.SDK_INT >= 34) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
    }

    private fun showFloatingLens() {
        if (floatingLens != null) return
        if (!android.provider.Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(5), dp(8), dp(5))
            background = GradientDrawable().apply {
                cornerRadius = dp(22).toFloat()
                setColor(Color.rgb(13, 27, 45))
                setStroke(dp(1), Color.rgb(71, 210, 235))
            }
            contentDescription = "PRISM contextual lens. Tap to open actions. Drag to reposition."
            elevation = dp(14).toFloat()
        }
        val mark = TextView(this).apply {
            text = "✦"
            textSize = 25f
            setTextColor(Color.rgb(103, 232, 249))
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        val label = TextView(this).apply {
            text = "PRISM"
            textSize = 8f
            letterSpacing = 0.12f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        bubble.addView(mark, LinearLayout.LayoutParams(dp(42), dp(35)))
        bubble.addView(label, LinearLayout.LayoutParams(dp(42), dp(12)))

        val params = WindowManager.LayoutParams(
            dp(58),
            dp(58),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(14)
            y = dp(220)
        }

        bubble.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    downWindowX = params.x
                    downWindowY = params.y
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) {
                        isDragging = true
                        val metrics = resources.displayMetrics
                        params.x = (downWindowX + dx.toInt())
                            .coerceIn(dp(4), max(dp(4), metrics.widthPixels - params.width - dp(4)))
                        params.y = (downWindowY + dy.toInt())
                            .coerceIn(dp(52), max(dp(52), metrics.heightPixels - params.height - dp(72)))
                        try {
                            windowManager.updateViewLayout(bubble, params)
                        } catch (_: IllegalArgumentException) {
                            // The overlay was removed while a gesture was finishing.
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                        bubble.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        toggleActionPanel()
                    } else {
                        snapBubbleToNearestEdge(bubble, params)
                    }
                    isDragging = false
                    true
                }
                else -> true
            }
        }

        floatingLens = bubble
        lensParams = params
        try {
            windowManager.addView(bubble, params)
            bubble.alpha = 0f
            bubble.scaleX = 0.9f
            bubble.scaleY = 0.9f
            bubble.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(220)
                .setInterpolator(DecelerateInterpolator())
                .start()
        } catch (_: Exception) {
            floatingLens = null
            lensParams = null
            stopSelf()
        }
    }

    private fun snapBubbleToNearestEdge(bubble: View, params: WindowManager.LayoutParams) {
        val width = resources.displayMetrics.widthPixels
        val targetX = if (params.x + params.width / 2 < width / 2) {
            dp(6)
        } else {
            max(dp(6), width - params.width - dp(6))
        }
        ValueAnimator.ofInt(params.x, targetX).apply {
            duration = 180L
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                params.x = animator.animatedValue as Int
                try {
                    windowManager.updateViewLayout(bubble, params)
                } catch (_: IllegalArgumentException) {
                    cancel()
                }
            }
            start()
        }
    }

    private fun toggleActionPanel() {
        if (panelView != null) {
            removeActionPanel()
            return
        }
        if (floatingLens == null || !::windowManager.isInitialized) return

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(15), dp(17), dp(17))
            background = GradientDrawable().apply {
                cornerRadius = dp(25).toFloat()
                setColor(Color.rgb(14, 25, 42))
                setStroke(dp(1), Color.rgb(49, 76, 101))
            }
            elevation = dp(20).toFloat()
            setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                    removeActionPanel()
                    true
                } else {
                    false
                }
            }
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "PRISM  /  QUICK LENS"
            textSize = 10f
            letterSpacing = 0.13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(103, 232, 249))
        }
        val close = TextView(this).apply {
            text = "×"
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(166, 184, 202))
            contentDescription = "Close PRISM action panel"
            setPadding(dp(9), 0, dp(2), 0)
            isClickable = true
            isFocusable = true
            setOnClickListener { removeActionPanel() }
        }
        header.addView(brand, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(close)
        panel.addView(header)

        panel.addView(TextView(this).apply {
            text = "What should we inspect?"
            textSize = 19f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            setPadding(0, dp(7), 0, dp(3))
        })
        panel.addView(TextView(this).apply {
            text = "Select text in its app and choose PRISM, or use one of these actions."
            textSize = 12f
            setTextColor(Color.rgb(166, 184, 202))
            setPadding(0, 0, 0, dp(8))
        })

        addAction(panel, "Paste or type text", "Check a message or copied selection", MainActivity.ACTION_TEXT)
        addAction(panel, "Choose image or screenshot", "Open the system photo picker", MainActivity.ACTION_IMAGE)
        addAction(panel, "Open PRISM", "History, privacy and all inspection tools", MainActivity.ACTION_HOME)

        val metrics = resources.displayMetrics
        val panelWidth = dp(304)
        val maxX = max(dp(8), metrics.widthPixels - panelWidth - dp(8))
        val x = min(max(dp(8), lensParams?.x ?: dp(12)), maxX)
        val bubbleY = lensParams?.y ?: dp(220)
        val estimatedPanelHeight = dp(300)
        val belowY = bubbleY + dp(66)
        val y = if (belowY + estimatedPanelHeight > metrics.heightPixels - dp(24)) {
            max(dp(52), bubbleY - estimatedPanelHeight - dp(8))
        } else {
            belowY
        }
        val params = WindowManager.LayoutParams(
            panelWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
        }

        panelView = panel
        try {
            windowManager.addView(panel, params)
            panel.alpha = 0f
            panel.translationY = dp(10).toFloat()
            panel.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(210)
                .setInterpolator(DecelerateInterpolator())
                .start()
        } catch (_: Exception) {
            panelView = null
        }
    }

    private fun addAction(parent: LinearLayout, title: String, subtitle: String, action: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(12), dp(13), dp(12))
            val shape = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.rgb(24, 41, 62))
                setStroke(dp(1), Color.rgb(42, 65, 88))
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.argb(50, 103, 232, 249)),
                shape,
                null
            )
            isClickable = true
            isFocusable = true
            contentDescription = "$title. $subtitle"
            setOnClickListener { openPrism(action) }
        }
        row.addView(TextView(this).apply {
            text = title
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        row.addView(TextView(this).apply {
            text = subtitle
            textSize = 11f
            setTextColor(Color.rgb(166, 184, 202))
            setPadding(0, dp(3), 0, 0)
        })
        parent.addView(
            row,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(7) }
        )
    }

    private fun openPrism(action: String) {
        removeActionPanel()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_LAUNCH_ACTION, action)
        }
        startActivity(intent)
    }

    private fun removeActionPanel(animated: Boolean = true) {
        val view = panelView ?: return
        panelView = null
        val remove = {
            try {
                if (::windowManager.isInitialized) windowManager.removeView(view)
            } catch (_: IllegalArgumentException) {
                // The window was already removed.
            }
        }
        if (animated && view.isAttachedToWindow) {
            view.animate()
                .alpha(0f)
                .translationY(-dp(8).toFloat())
                .setDuration(140)
                .withEndAction { remove() }
                .start()
        } else {
            remove()
        }
    }

    private fun hideFloatingLens() {
        if (::windowManager.isInitialized) {
            removeActionPanel(animated = false)
            floatingLens?.let {
                try {
                    windowManager.removeView(it)
                } catch (_: IllegalArgumentException) {
                    // Already removed.
                }
            }
        }
        floatingLens = null
        lensParams = null
    }

    override fun onDestroy() {
        hideFloatingLens()
        stopForeground(true)
        super.onDestroy()
    }
}
