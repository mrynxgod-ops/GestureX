package com.gestureX.service

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import android.widget.Toast
import com.gestureX.actions.ActionRegistry
import com.gestureX.actions.ActionResult
import com.gestureX.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class GestureXAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var settings: SettingsRepository
    private lateinit var windowManager: WindowManager
    private var overlayView: TextView? = null
    private val actions = ActionRegistry()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastTriggerAt = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        settings = SettingsRepository(applicationContext)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        scope.launch {
            settings.settings.collect { state ->
                if (state.overlayEnabled) attachOverlay() else removeOverlay()
            }
        }
    }

    private fun attachOverlay() {
        if (overlayView != null) return
        val density = resources.displayMetrics.density
        val chip = TextView(this).apply {
            text = " "
            contentDescription = "GestureX shortcut zone"
            alpha = 0.025f
            setBackgroundColor(android.graphics.Color.WHITE)
            isClickable = true
            isFocusable = false
        }
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                dispatchConfigured("single_tap")
                return true
            }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                dispatchConfigured("double_tap")
                return true
            }
            override fun onLongPress(e: MotionEvent) {
                dispatchConfigured("long_press")
            }
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                val start = e1 ?: return false
                val dx = e2.x - start.x
                val dy = e2.y - start.y
                if (kotlin.math.max(kotlin.math.abs(dx), kotlin.math.abs(dy)) < 28 * density) return false
                val direction = if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                    if (dx > 0) "right" else "left"
                } else if (dy > 0) "down" else "up"
                Toast.makeText(this@GestureXAccessibilityService, "Swipe $direction detected", Toast.LENGTH_SHORT).show()
                return true
            }
        })
        chip.setOnTouchListener { _, event -> detector.onTouchEvent(event); true }
        val params = WindowManager.LayoutParams(
            (112 * density).toInt(), (42 * density).toInt(),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (4 * density).toInt()
            windowAnimations = 0
        }
        try {
            windowManager.addView(chip, params)
            overlayView = chip
        } catch (_: Exception) {
            overlayView = null
        }
    }

    private fun dispatchConfigured(gesture: String) {
        val now = System.currentTimeMillis()
        if (now - lastTriggerAt < ViewConfiguration.getDoubleTapTimeout().toLong()) return
        lastTriggerAt = now
        scope.launch {
            val current = settings.settings.first()
            val actionId = when (gesture) {
                "single_tap" -> current.singleTapAction
                "double_tap" -> current.doubleTapAction
                "long_press" -> current.longPressAction
                else -> "show_palette"
            }
            val result = actions.execute(this@GestureXAccessibilityService, actionId)
            if (result !is ActionResult.Success) {
                Toast.makeText(this@GestureXAccessibilityService, result.toString(), Toast.LENGTH_SHORT).show()
            } else if (actionId == "show_palette") {
                Toast.makeText(this@GestureXAccessibilityService, "GestureX action palette", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun removeOverlay() {
        overlayView?.let { view -> runCatching { windowManager.removeView(view) } }
        overlayView = null
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = removeOverlay()
    override fun onDestroy() {
        removeOverlay()
        scope.cancel()
        super.onDestroy()
    }
}
