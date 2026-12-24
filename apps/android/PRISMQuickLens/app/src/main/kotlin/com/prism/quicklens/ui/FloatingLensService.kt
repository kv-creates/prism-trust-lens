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
import android.widget.FrameLayout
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
    private var pulseAnimator: ValueAnimator? = null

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

        // A compact, assistant-like orb: the outer ring stays still while the inner
        // gradient core breathes gently. The whole target remains easy to drag.
        val bubble = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.TRANSPARENT)
                setStroke(dp(1), Color.argb(210, 103, 232, 249))
            }
            clipChildren = false
            clipToPadding = false
            contentDescription = "PRISM contextual lens. Tap to open actions. Drag to reposition."
            elevation = dp(15).toFloat()
        }
        val orb = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(34, 211, 238), Color.rgb(91, 92, 230), Color.rgb(124, 82, 220))
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(1), Color.argb(220, 190, 245, 255))
            }
            elevation = dp(12).toFloat()
        }
        val mark = TextView(this).apply {
            text = "✦"
            textSize = 28f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            contentDescription = "PRISM"
        }
        orb.addView(mark, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        bubble.addView(orb, FrameLayout.LayoutParams(dp(54), dp(54), Gravity.CENTER))

        val params = WindowManager.LayoutParams(
            dp(66),
            dp(66),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(216)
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
                MotionEvent.ACTION_CANCEL -> {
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
            bubble.scaleX = 0.92f
            bubble.scaleY = 0.92f
            bubble.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(260)
                .setInterpolator(DecelerateInterpolator())
                .start()

            pulseAnimator?.cancel()
            pulseAnimator = ValueAnimator.ofFloat(1f, 1.045f, 1f).apply {
                duration = 2200L
                repeatCount = ValueAnimator.INFINITE
                addUpdateListener { animator ->
                    val scale = animator.animatedValue as Float
                    orb.scaleX = scale
                    orb.scaleY = scale
                }
                start()
            }
        } catch (_: Exception) {
            pulseAnimator?.cancel()
            pulseAnimator = null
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
            setPadding(dp(17), dp(16), dp(17), dp(15))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(17, 30, 49), Color.rgb(9, 18, 34))
            ).apply {
                cornerRadius = dp(27).toFloat()
                setStroke(dp(1), Color.rgb(53, 83, 111))
            }
            elevation = dp(24).toFloat()
            isClickable = true
            isFocusable = true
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
        val logo = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(34, 211, 238), Color.rgb(103, 80, 220))
            ).apply { cornerRadius = dp(12).toFloat() }
        }
        logo.addView(TextView(this).apply {
            text = "✦"
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }, FrameLayout.LayoutParams(dp(36), dp(36)))
        header.addView(logo, LinearLayout.LayoutParams(dp(36), dp(36)))

        val brandStack = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        brandStack.addView(TextView(this).apply {
            text = "PRISM QUICKLENS"
            textSize = 10f
            letterSpacing = 0.12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(224, 242, 254))
        })
        brandStack.addView(TextView(this).apply {
            text = "YOUR PRIVATE TRUST LENS"
            textSize = 8f
            letterSpacing = 0.10f
            setPadding(0, dp(3), 0, 0)
            setTextColor(Color.rgb(125, 158, 184))
        })
        header.addView(brandStack, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val close = TextView(this).apply {
            text = "×"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(173, 194, 213))
            contentDescription = "Close PRISM action panel"
            background = RippleDrawable(
                ColorStateList.valueOf(Color.argb(45, 255, 255, 255)),
                GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat()
                    setColor(Color.rgb(27, 43, 62))
                },
                null
            )
            isClickable = true
            isFocusable = true
            setOnClickListener { removeActionPanel() }
        }
        header.addView(close, LinearLayout.LayoutParams(dp(36), dp(36)))
        panel.addView(header)

        panel.addView(TextView(this).apply {
            text = "What should we inspect?"
            textSize = 21f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            setPadding(0, dp(17), 0, dp(4))
        })
        panel.addView(TextView(this).apply {
            text = "Choose a source. PRISM only checks the content you send."
            textSize = 12f
            setTextColor(Color.rgb(164, 184, 204))
            setLineSpacing(dp(2).toFloat(), 1f)
            setPadding(0, 0, 0, dp(10))
        })

        addAction(panel, "Inspect current screen", "Capture visible apps with your permission", MainActivity.ACTION_SCREEN, "▣", Color.rgb(103, 232, 249))
        addAction(panel, "Paste or type text", "Inspect a message or selected text", MainActivity.ACTION_TEXT, "Aa", Color.rgb(103, 232, 249))
        addAction(panel, "Choose image or screenshot", "Read visible text with on-device OCR", MainActivity.ACTION_IMAGE, "▧", Color.rgb(167, 139, 250))
        addAction(panel, "Open PRISM", "History, privacy and scan controls", MainActivity.ACTION_HOME, "⌂", Color.rgb(110, 231, 183))

        val divider = View(this).apply {
            setBackgroundColor(Color.rgb(41, 61, 82))
        }
        panel.addView(divider, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(1)
        ).apply { topMargin = dp(12) })

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, 0)
        }
        val privacyDot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(52, 211, 153))
            }
        }
        footer.addView(privacyDot, LinearLayout.LayoutParams(dp(7), dp(7)))
        footer.addView(TextView(this).apply {
            text = "ON-DEVICE CHECKS  •  YOU STAY IN CONTROL"
            textSize = 8f
            letterSpacing = 0.08f
            setTextColor(Color.rgb(128, 157, 180))
            setPadding(dp(7), 0, 0, 0)
        })
        panel.addView(footer)

        val metrics = resources.displayMetrics
        val panelWidth = min(dp(324), metrics.widthPixels - dp(24)).coerceAtLeast(dp(260))
        val maxX = max(dp(8), metrics.widthPixels - panelWidth - dp(8))
        val bubbleX = lensParams?.x ?: dp(12)
        val bubbleY = lensParams?.y ?: dp(216)
        val bubbleCenter = bubbleX + dp(33)
        val x = (bubbleCenter - panelWidth / 2).coerceIn(dp(8), maxX)
        val estimatedPanelHeight = dp(365)
        val belowY = bubbleY + dp(72)
        val maxBottom = metrics.heightPixels - dp(30)
        val y = if (belowY + estimatedPanelHeight > maxBottom) {
            max(dp(48), bubbleY - estimatedPanelHeight - dp(10))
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
            panel.translationY = dp(12).toFloat()
            panel.scaleX = 0.98f
            panel.scaleY = 0.98f
            panel.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(230)
                .setInterpolator(DecelerateInterpolator())
                .start()
        } catch (_: Exception) {
            panelView = null
        }
    }

    private fun addAction(
        parent: LinearLayout,
        title: String,
        subtitle: String,
        action: String,
        icon: String,
        accent: Int
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(10), dp(11), dp(10))
            val shape = GradientDrawable().apply {
                cornerRadius = dp(17).toFloat()
                setColor(Color.rgb(23, 41, 62))
                setStroke(dp(1), Color.rgb(43, 66, 89))
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.argb(55, 103, 232, 249)),
                shape,
                null
            )
            isClickable = true
            isFocusable = true
            contentDescription = "$title. $subtitle"
            setOnClickListener { openPrism(action) }
        }

        val iconTile = TextView(this).apply {
            text = icon
            textSize = if (icon == "Aa") 15f else 20f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accent)
            background = GradientDrawable().apply {
                cornerRadius = dp(13).toFloat()
                setColor(Color.argb(28, Color.red(accent), Color.green(accent), Color.blue(accent)))
                setStroke(dp(1), Color.argb(65, Color.red(accent), Color.green(accent), Color.blue(accent)))
            }
        }
        row.addView(iconTile, LinearLayout.LayoutParams(dp(42), dp(42)))

        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), 0, dp(5), 0)
        }
        labels.addView(TextView(this).apply {
            text = title
            textSize = 13f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
        })
        labels.addView(TextView(this).apply {
            text = subtitle
            textSize = 10f
            setTextColor(Color.rgb(151, 174, 195))
            setPadding(0, dp(3), 0, 0)
        })
        row.addView(labels, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(TextView(this).apply {
            text = "›"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(104, 143, 171))
        }, LinearLayout.LayoutParams(dp(18), dp(36)))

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
        if (action == MainActivity.ACTION_SCREEN) {
            // Do not foreground PRISM's opaque MainActivity: it would be the screen
            // captured by MediaProjection instead of the app the user is inspecting.
            hideFloatingLens()
            val consent = Intent(this, ScreenCaptureConsentActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
            }
            startActivity(consent)
            return
        }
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
        pulseAnimator?.cancel()
        pulseAnimator = null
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
