package com.gestureX.service

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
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

/**
 * Creates four small touch strips around (never over) the Android-reported camera cutout.
 * The middle of the ring is deliberately left uncovered so the camera and its pixels remain clear.
 */
class GestureXAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var settings: SettingsRepository
    private lateinit var windowManager: WindowManager
    private val overlayViews = mutableListOf<View>()
    private val actions = ActionRegistry()

    override fun onServiceConnected() {
        super.onServiceConnected()
        settings = SettingsRepository(applicationContext)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        scope.launch {
            settings.settings.collect { state ->
                if (state.overlayEnabled) attachOverlay(state.overlayPosition, state.overlaySize)
                else removeOverlay()
            }
        }
    }

    private fun attachOverlay(position: String, size: String) {
        removeOverlay()
        val density = resources.displayMetrics.density
        val screenWidth = if (Build.VERSION.SDK_INT >= 30) {
            windowManager.currentWindowMetrics.bounds.width()
        } else resources.displayMetrics.widthPixels
        val reportedCutout = findTopCutout()
        val base = reportedCutout ?: run {
            val diameter = (44 * density).toInt()
            val centerX = screenWidth - (34 * density).toInt()
            Rect(centerX - diameter / 2, (8 * density).toInt(), centerX + diameter / 2, (8 * density).toInt() + diameter)
        }

        // Manual positioning only moves the camera-shaped guide; Auto uses the real cutout coordinates.
        val targetCenterX = when (position) {
            "right" -> screenWidth - (34 * density).toInt()
            "left" -> (34 * density).toInt()
            "center" -> screenWidth / 2
            else -> base.centerX()
        }
        val targetTop = if (position == "auto" && reportedCutout != null) base.top else (8 * density).toInt()
        val target = Rect(base).apply {
            val dx = targetCenterX - centerX()
            val dy = targetTop - top
            offset(dx, dy)
        }

        // Size controls only the safe touch-ring thickness, not the camera-shaped opening.
        val ringDp = when (size) {
            "small" -> 16
            "large" -> 28
            else -> 22
        }
        val gap = (5 * density).toInt()       // clear gap between camera cutout and touch strip
        val thickness = (ringDp * density).toInt()
        val outerLeft = (target.left - gap - thickness).coerceAtLeast(0)
        val outerRight = (target.right + gap + thickness).coerceAtMost(screenWidth)
        val innerTop = target.top.coerceAtLeast(0)
        val innerBottom = target.bottom.coerceAtLeast(innerTop + 1)

        val aspect = target.width().toFloat() / target.height().coerceAtLeast(1)
        if (aspect in 0.78f..1.28f) {
            // Round punch-hole: eight short touch pads form a circular/octagonal halo.
            // Every pad's inner edge remains outside the reported camera bounds.
            val cx = target.centerX()
            val cy = target.centerY()
            val pad = (thickness * 0.72f).toInt().coerceAtLeast(1)
            val horizontalSpan = (target.width() * 0.72f).toInt().coerceAtLeast(pad)
            val verticalSpan = (target.height() * 0.72f).toInt().coerceAtLeast(pad)
            addGestureStrip(cx - horizontalSpan / 2, target.top - gap - thickness,
                cx + horizontalSpan / 2, target.top - gap, density)
            addGestureStrip(cx - horizontalSpan / 2, target.bottom + gap,
                cx + horizontalSpan / 2, target.bottom + gap + thickness, density)
            addGestureStrip(target.left - gap - thickness, cy - verticalSpan / 2,
                target.left - gap, cy + verticalSpan / 2, density)
            addGestureStrip(target.right + gap, cy - verticalSpan / 2,
                target.right + gap + thickness, cy + verticalSpan / 2, density)

            val diagonalRadius = (max(target.width(), target.height()) / 2f) + gap + thickness / 2f
            val diagonalOffset = (diagonalRadius * 0.7071f).toInt()
            listOf(-1, 1).forEach { sx ->
                listOf(-1, 1).forEach { sy ->
                    val x = cx + sx * diagonalOffset
                    val y = cy + sy * diagonalOffset
                    addGestureStrip(x - pad / 2, y - pad / 2, x + pad / 2, y + pad / 2, density)
                }
            }
        } else {
            // Teardrop/pill notch: follow its rectangular outline with four safe outer strips.
            addGestureStrip(outerLeft, (target.top - gap - thickness).coerceAtLeast(0),
                outerRight, (target.top - gap).coerceAtLeast(0), density)
            addGestureStrip(outerLeft, target.bottom + gap,
                outerRight, target.bottom + gap + thickness, density)
            addGestureStrip((target.left - gap - thickness).coerceAtLeast(0), innerTop,
                (target.left - gap).coerceAtLeast(0), innerBottom, density)
            addGestureStrip(target.right + gap, innerTop,
                (target.right + gap + thickness).coerceAtMost(screenWidth), innerBottom, density)
        }

        if (overlayViews.isEmpty()) {
            Toast.makeText(this, "GestureX could not place the camera touch zone.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun addGestureStrip(left: Int, top: Int, right: Int, bottom: Int, density: Float) {
        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels
        val safeLeft = left.coerceIn(0, screenWidth)
        val safeTop = top.coerceIn(0, screenHeight)
        val safeRight = right.coerceIn(0, screenWidth)
        val safeBottom = bottom.coerceIn(0, screenHeight)
        val width = safeRight - safeLeft
        val height = safeBottom - safeTop
        if (width <= 0 || height <= 0) return
        val strip = View(this).apply {
            // Transparent touch-only strip. It is outside the cutout, never on top of the lens.
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            contentDescription = "GestureX touch strip around camera"
            isClickable = true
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
                if (max(abs(e2.x - start.x), abs(e2.y - start.y)) < 24 * density) return false
                dispatchConfigured("swipe")
                return true
            }
        })
        strip.setOnTouchListener { _, event -> detector.onTouchEvent(event); true }
        val params = WindowManager.LayoutParams(
            width, height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = safeLeft
            y = safeTop
            windowAnimations = 0
        }
        try {
            windowManager.addView(strip, params)
            overlayViews.add(strip)
        } catch (_: Exception) {
            // A failed strip is skipped; the remaining strips still stay outside the camera area.
        }
    }

    private fun findTopCutout(): Rect? {
        if (Build.VERSION.SDK_INT < 30) return null
        return try {
            val bounds = windowManager.currentWindowMetrics.windowInsets.displayCutout?.boundingRects ?: return null
            bounds.filter { it.top <= resources.displayMetrics.density * 100 }
                .maxByOrNull { it.width() * it.height() }
                ?.let { Rect(it) }
        } catch (_: Exception) {
            null
        }
    }

    private fun dispatchConfigured(gesture: String) {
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
        overlayViews.toList().forEach { view -> runCatching { windowManager.removeView(view) } }
        overlayViews.clear()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = removeOverlay()
    override fun onDestroy() {
        removeOverlay()
        scope.cancel()
        super.onDestroy()
    }
}
