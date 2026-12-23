package com.prism.quicklens.ui

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.prism.quicklens.R

class FloatingLensService : Service() {

    private lateinit var windowManager: WindowManager
    private var floatingLens: View? = null
    private var lensParams: WindowManager.LayoutParams? = null

    private var lastTouchX: Float = 0f
    private var lastTouchY: Float = 0f
    private var isDragging = false

    private companion object {
        const val CHANNEL_ID = "prism_lens_channel"
        const val NOTIFICATION_ID = 1001
    }

    override fun onBind(intent: android.content.Intent): IBinder? = null

    override fun onStartCommand(intent: Intent, flags: Int, startId: Int): Int {
        val action = intent.action
        when (action) {
            "com.prism.quicklens.action.SHOW_LENS" -> showFloatingLens()
            "com.prism.quicklens.action.HIDE_LENS" -> hideFloatingLens()
        }
        return START_NOT_STICKY
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PRISM Lens",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "PRISM floating lens is active"
                enableLights(false)
                enableVibration(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("PRISM QuickLens")
            .setContentText("Floating lens is active")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun showFloatingLens() {
        if (floatingLens != null) return

        // Check overlay permission
        if (!android.provider.Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        // Create the bubble layout
        val bubble = LinearLayout(this)
        bubble.orientation = LinearLayout.VERTICAL
        bubble.setBackgroundResource(R.drawable.lens_bubble_bg)
        bubble.setPadding(12, 8, 12, 8)

        // Icon
        val icon = ImageView(this)
        icon.setImageResource(R.drawable.ic_prism_mark)
        icon.setColorFilter(android.graphics.Color.parseColor("#06B6D4"))
        val iconParams = LinearLayout.LayoutParams(32, 32)
        iconParams.gravity = Gravity.CENTER_HORIZONTAL
        icon.layoutParams = iconParams

        // Label
        val label = TextView(this)
        label.text = "PRISM"
        label.textSize = 10f
        label.setTextColor(android.graphics.Color.WHITE)
        label.gravity = Gravity.CENTER
        val labelParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        labelParams.gravity = Gravity.CENTER_HORIZONTAL
        label.layoutParams = labelParams

        bubble.addView(icon)
        bubble.addView(label)

        floatingLens = bubble

        lensParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        )
        lensParams!!.gravity = Gravity.TOP or Gravity.START
        lensParams!!.x = 100
        lensParams!!.y = 200

        // Touch handling: distinguish tap from drag
        bubble.setOnTouchListener { _, event ->
            when (event.action and MotionEvent.ACTION_MASK) {
                MotionEvent.ACTION_DOWN -> {
                    lastTouchX = event.rawX
                    lastTouchY = event.rawY
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = Math.abs(event.rawX - lastTouchX)
                    val dy = Math.abs(event.rawY - lastTouchY)
                    if (dx > 5f || dy > 5f) {
                        isDragging = true
                        lensParams!!.x = (event.rawX - lensParams!!.width / 2).toInt()
                        lensParams!!.y = (event.rawY - lensParams!!.height / 2).toInt()
                        windowManager.updateViewLayout(bubble, lensParams)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                        // Tap - open the app
                        val appIntent = Intent(this, MainActivity::class.java)
                        appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        startActivity(appIntent)
                    }
                    isDragging = false
                    true
                }
                else -> false
            }
        }

        windowManager.addView(bubble, lensParams)
    }

    private fun hideFloatingLens() {
        floatingLens?.let {
            windowManager.removeView(it)
            floatingLens = null
        }
    }

    override fun onDestroy() {
        hideFloatingLens()
        stopForeground(true)
        super.onDestroy()
    }
}
