package com.gestureX.service

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.view.Display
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
import kotlin.math.abs
import kotlin.math.max

class GestureXAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var settings: SettingsRepository
    private lateinit var windowManager: WindowManager
    private var overlayView: TextView? = null
    private val actions = ActionRegistry()
    private var lastTriggerAt = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        settings = SettingsRepository(applicationContext)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        scope.launch {
            settings.settings.collect { state ->
                if (state.overlayEnabled) attachOverlay(state.overlayPosition, state.overlaySize) else removeOverlay()
            }
        }
    }

    private fun attachOverlay(position: String, size: String) {
        removeOverlay()
        val density = resources.displayMetrics.density
        val cutout = findTopCutout()
        val autoCenterX = cutout?.centerX() ?: (resources.displayMetrics.widthPixels - (18 * density).toInt())
        val autoCenterY = cutout?.centerY() ?: (28 * density).toInt()
        val widthDp = when (size) {
            "small" -> 76
            "medium" -> 104
            "large" -> 136
            else -> if (cutout != null) max(76, (cutout.width() / density).toInt() + 28) else 104
        }
        val heightDp = when (size) {
            "small" -> 38
            "medium" -> 48
            "large" -> 58
            else -> if (cutout != null) max(38, (cutout.height() / density).toInt() + 24) else 48
        }
        val width = (widthDp * density).toInt()
        val height = (heightDp * density).toInt()
        val screenWidth = resources.displayMetrics.widthPixels
        val centerX = when (position) {
            "right" -> screenWidth - width / 2 - (12 * density).toInt()
            "left" -> width / 2 + (12 * density).toInt()
            "center" -> screenWidth / 2
            else -> autoCenterX
        }.coerceIn(width / 2, screenWidth - width / 2)
        val centerY = if (position == "auto" && cutout != null) autoCenterY else (28 * density).toInt()

        val chip = TextView(this).apply {
            text = " "
            contentDescription = "GestureX camera gesture zone"
            alpha = 0.025f
            setBackgroundColor(android.graphics.Color.WHITE)
            isClickable = true
            isFocusable = false
        }
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean { dispatchConfigured("single_tap"); return true }
            override fun onDoubleTap(e: MotionEvent): Boolean { dispatchConfigured("double_tap"); return true }
            override fun onLongPress(e: MotionEvent) { dispatchConfigured("long_press") }
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                val start = e1 ?: return false
                if (max(abs(e2.x - start.x), abs(e2.y - start.y)) < 28 * density) return false
                dispatchConfigured("swipe")
                return true
            }
        })
        chip.setOnTouchListener { _, event -> detector.onTouchEvent(event); true }
        val params = WindowManager.LayoutParams(
            width, height, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = centerX - width / 2
            y = (centerY - height / 2).coerceAtLeast(0)
            windowAnimations = 0
        }
        try {
            windowManager.addView(chip, params)
            overlayView = chip
        } catch (_: Exception) { overlayView = null }
    }

    private fun findTopCutout(): Rect? {
        if (Build.VERSION.SDK_INT < 30) return null
        return try {
            val bounds = windowManager.currentWindowMetrics.windowInsets.displayCutout?.boundingRects ?: return null
            bounds.filter { it.top <= resources.displayMetrics.density * 80 }
                .maxByOrNull { it.width() * it.height() }
        } catch (_: Exception) { null }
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
                "swipe" -> current.swipeAction
                else -> "none"
            }
            val result = actions.execute(this@GestureXAccessibilityService, actionId, this@GestureXAccessibilityService)
            if (result !is ActionResult.Success) {
                Toast.makeText(this@GestureXAccessibilityService, result.toString(), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun removeOverlay() {
        overlayView?.let { view -> runCatching { windowManager.removeView(view) } }
        overlayView = null
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = removeOverlay()
    override fun onDestroy() { removeOverlay(); scope.cancel(); super.onDestroy() }
}
