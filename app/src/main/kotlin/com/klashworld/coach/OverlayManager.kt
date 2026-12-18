package com.klashworld.coach

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var rootView: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var expanded = false

    @SuppressLint("ClickableViewAccessibility")
    fun show(ctx: Context = context) {
        if (rootView != null) return

        val view = LayoutInflater.from(ctx).inflate(R.layout.overlay_klash_mini, null)
        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 180
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    layoutParams.x = initialX + (event.rawX - touchX).toInt()
                    layoutParams.y = initialY + (event.rawY - touchY).toInt()
                    windowManager.updateViewLayout(view, layoutParams)
                    true
                }
                else -> false
            }
        }

        val panelExpanded = view.findViewById<LinearLayout>(R.id.panelExpanded)
        view.findViewById<Button>(R.id.btnMiniExpand).setOnClickListener {
            expanded = !expanded
            panelExpanded.visibility = if (expanded) View.VISIBLE else View.GONE
        }
        view.findViewById<Button>(R.id.btnMiniPause).setOnClickListener {
            if (CoachController.status.value == CoachStatus.PAUSED) CoachController.resume()
            else CoachController.pause()
        }
        view.findViewById<Button>(R.id.btnMiniStop).setOnClickListener {
            CoachController.stop("Stopped from overlay.")
            hide()
        }

        windowManager.addView(view, layoutParams)
        rootView = view
        params = layoutParams
    }

    fun render(message: CoachMessage, status: CoachStatus) {
        val view = rootView ?: return
        view.findViewById<TextView>(R.id.tvMiniStatus).text = status.name
        view.findViewById<TextView>(R.id.tvMiniMessage).text = "${message.title}: ${message.body}"
        view.findViewById<TextView>(R.id.tvMiniMeta).text = "Source: ${message.source.name}"
    }

    fun hide() {
        rootView?.let { windowManager.removeView(it) }
        rootView = null
        params = null
    }
}
