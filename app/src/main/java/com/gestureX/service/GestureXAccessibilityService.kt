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
            // OPPO A78 commonly uses a top-left punch hole; generic fallback is a centered notch.
            val isOppoA78 = Build.MANUFACTURER.equals("OPPO", true) &&
                (Build.MODEL.contains("A78", true) || Build.MODEL.contains("CPH2565", true))
            val diameter = (if (isOppoA78) 28 else 38).let { (it * density).toInt() }
            val centerX = if (isOppoA78) (28 * density).toInt() else screenWidth / 2
            val top = (8 * density).toInt()
            Rect(centerX - diameter / 2, top, centerX + diameter / 2, top + diameter)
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
            "small" -> 6
            "large" -> 12
            else -> 8
        }
        val gap = (2 * density).toInt()       // minimal gap from the camera edge
        val thickness = (ringDp * density).toInt()
        val isRoundPunchHole = target.width().toFloat() / target.height().coerceAtLeast(1) in 0.72f..1.38f
        addCameraGestureOverlay(target, isRoundPunchHole, gap, thickness, screenWidth, density)

        if (overlayViews.isEmpty()) {
            Toast.makeText(this, "GestureX could not place the camera touch zone.", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * One continuous transparent overlay handles the whole halo. This avoids missed taps and
     * broken swipes caused by separate tiny touch windows around the camera.
     */
    private fun addCameraGestureOverlay(
        target: Rect,
        round: Boolean,
        gap: Int,
        thickness: Int,
        screenWidth: Int,
        density: Float
    ) {
        val screenHeight = resources.displayMetrics.heightPixels
        val left = (target.left - gap - thickness).coerceAtLeast(0)
        val top = (target.top - gap - thickness).coerceAtLeast(0)
        val right = (target.right + gap + thickness).coerceAtMost(screenWidth)
        val bottom = (target.bottom + gap + thickness).coerceAtMost(screenHeight)
        val width = right - left
        val height = bottom - top
        if (width <= 0 || height <= 0) return

        val inner = Rect(
            target.left - gap - left,
            target.top - gap - top,
            target.right + gap - left,
            target.bottom + gap - top
        )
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
                if (max(abs(e2.x - start.x), abs(e2.y - start.y)) < 18 * density) return false
                dispatchConfigured("swipe")
                return true
            }
        })
        val overlay = View(this).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            contentDescription = "GestureX camera halo touch area"
            var tracking = false
            setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    val x = event.x
                    val y = event.y
                    val insideOuter = x >= 0 && x <= width && y >= 0 && y <= height
                    val inInner = inner.contains(x.toInt(), y.toInt())
                    val inRing = if (round) {
                        val cx = inner.exactCenterX()
                        val cy = inner.exactCenterY()
                        val innerRx = inner.width() / 2f
                        val innerRy = inner.height() / 2f
                        val outerRx = innerRx + thickness
                        val outerRy = innerRy + thickness
                        val dx = (x - cx) / outerRx
                        val dy = (y - cy) / outerRy
                        val inOuterEllipse = dx * dx + dy * dy <= 1f
                        val ix = (x - cx) / innerRx.coerceAtLeast(1f)
                        val iy = (y - cy) / innerRy.coerceAtLeast(1f)
                        val inInnerEllipse = ix * ix + iy * iy <= 1f
                        inOuterEllipse && !inInnerEllipse
                    } else {
                        val inOuterRect = x >= inner.left - thickness && x <= inner.right + thickness &&
                            y >= inner.top - thickness && y <= inner.bottom + thickness
                        inOuterRect && !inInner && insideOuter
                    }
                    tracking = inRing
                    if (!tracking) return@setOnTouchListener false
                }
                if (!tracking) return@setOnTouchListener false
                detector.onTouchEvent(event)
                if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                    tracking = false
                }
                true
            }
        }
        val params = WindowManager.LayoutParams(
            width, height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = left
            y = top
            windowAnimations = 0
        }
        try {
            windowManager.addView(overlay, params)
            overlayViews.add(overlay)
        } catch (_: Exception) {
            // The app remains usable if Android rejects the overlay.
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
