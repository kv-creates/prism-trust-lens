package com.prism.quicklens.ui

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.*
import com.prism.quicklens.R

class FloatingLensService : Service() {

    private lateinit var windowManager: WindowManager
    private var floatingLens: View? = null
    private var lensParams: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent): IBinder? = null

    override fun onStartCommand(intent: Intent, flags: Int, startId: Int): Int {
        val action = intent.action
        when (action) {
            "com.prism.quicklens.action.SHOW_LENS" -> showFloatingLens()
            "com.prism.quicklens.action.HIDE_LENS" -> hideFloatingLens()
        }
        return START_NOT_STICKY
    }

    private fun showFloatingLens() {
        if (floatingLens != null) return
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        floatingLens = View(this)
        floatingLens!!.setBackgroundColor(0xFF111827.toInt())
        floatingLens!!.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        lensParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        )
        lensParams!!.gravity = Gravity.TOP or Gravity.START
        lensParams!!.x = 100
        lensParams!!.y = 200

        floatingLens!!.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> true
                MotionEvent.ACTION_MOVE -> {
                    lensParams!!.x = (event.rawX - lensParams!!.width / 2).toInt()
                    lensParams!!.y = (event.rawY - lensParams!!.height / 2).toInt()
                    windowManager.updateViewLayout(floatingLens, lensParams)
                    true
                }
                else -> false
            }
        }

        floatingLens!!.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            startActivity(intent)
        }

        windowManager.addView(floatingLens, lensParams)
    }

    private fun hideFloatingLens() {
        floatingLens?.let {
            windowManager.removeView(it)
            floatingLens = null
        }
    }

    override fun onDestroy() {
        hideFloatingLens()
        super.onDestroy()
    }
}
