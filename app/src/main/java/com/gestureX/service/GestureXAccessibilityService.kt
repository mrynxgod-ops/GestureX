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
import kotlin.math.sqrt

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
    @Volatile private var cachedCustomGesturePath: String = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        settings = SettingsRepository(applicationContext)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        scope.launch {
            settings.settings.collect { state ->
                cachedCustomGesturePath = state.customGesturePath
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

        // Keep the real camera cutout completely clear. Place a transparent
        // touch target of the SAME dimensions immediately beside it.
        val gap = (2 * density).toInt().coerceAtLeast(1)
        val targetWidth = base.width().coerceAtLeast((24 * density).toInt())
        val targetHeight = base.height().coerceAtLeast((24 * density).toInt())
        val belowLeft = base.left.coerceIn(0, (screenWidth - targetWidth).coerceAtLeast(0))
        val belowTop = base.bottom + gap
        val targetLeft = when (position) {
            "right" -> (base.right + gap).coerceAtMost(screenWidth - targetWidth)
            "left" -> (base.left - gap - targetWidth).coerceAtLeast(0)
            "center" -> belowLeft
            else -> {
                when {
                    base.width() > base.height() * 1.5f -> belowLeft
                    base.centerX() < screenWidth / 2 && base.right + gap + targetWidth <= screenWidth -> base.right + gap
                    base.centerX() >= screenWidth / 2 && base.left - gap - targetWidth >= 0 -> base.left - gap - targetWidth
                    else -> belowLeft
                }
            }
        }
        val targetTop = if (position == "center" || (position == "auto" && (base.width() > base.height() * 1.5f ||
            (base.centerX() < screenWidth / 2 && base.right + gap + targetWidth > screenWidth) ||
            (base.centerX() >= screenWidth / 2 && base.left - gap - targetWidth < 0)))) belowTop else base.top
        val target = Rect(targetLeft.coerceIn(0, (screenWidth - targetWidth).coerceAtLeast(0)), targetTop,
            targetLeft.coerceIn(0, (screenWidth - targetWidth).coerceAtLeast(0)) + targetWidth, targetTop + targetHeight)
        addCameraGestureOverlay(target, target.width() == target.height(), 0, 0, screenWidth, density)

        if (overlayViews.isEmpty()) {
            Toast.makeText(this, "GestureX could not place the camera touch zone.", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * One continuous transparent overlay handles the whole halo. This avoids missed taps and
     * broken swipes caused by separate tiny touch windows around the camera.
     */
    /** Transparent hit target matching camera dimensions, placed just beside (never over) the lens. */
    private fun addCameraGestureOverlay(target: Rect, round: Boolean, gap: Int, thickness: Int, screenWidth: Int, density: Float) {
        val width = target.width()
        val height = target.height()
        if (width <= 0 || height <= 0) return
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean { dispatchConfigured("single_tap"); return true }
            override fun onDoubleTap(e: MotionEvent): Boolean { dispatchConfigured("double_tap"); return true }
            override fun onDoubleTapEvent(e: MotionEvent): Boolean {
                if (e.actionMasked == MotionEvent.ACTION_UP && e.eventTime - e.downTime >= 450L) dispatchConfigured("double_tap_hold")
                return true
            }
            override fun onLongPress(e: MotionEvent) { dispatchConfigured("long_press") }
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                val start = e1 ?: return false
                val dx = e2.x - start.x
                val dy = e2.y - start.y
                if (max(abs(dx), abs(dy)) < 18 * density) return false
                dispatchConfigured("swipe")
                return true
                /* val direction = when {
                    abs(dx) > abs(dy) * 0.55f && abs(dy) > abs(dx) * 0.55f && dx < 0 && dy < 0 -> "swipe_up_left"
                    abs(dx) > abs(dy) * 0.55f && abs(dy) > abs(dx) * 0.55f && dx > 0 && dy < 0 -> "swipe_up_right"
                    abs(dx) > abs(dy) * 0.55f && abs(dy) > abs(dx) * 0.55f && dx < 0 && dy > 0 -> "swipe_down_left"
                    abs(dx) > abs(dy) * 0.55f && abs(dy) > abs(dx) * 0.55f && dx > 0 && dy > 0 -> "swipe_down_right"
                    abs(dx) > abs(dy) && dx < 0 -> "swipe_left"
                    abs(dx) > abs(dy) -> "swipe_right"
                    dy < 0 -> "swipe_up"
                    else -> "swipe_down"
                }
                dispatchConfigured(direction)
                return true */
            }
        })
        val touchTarget = View(this).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            contentDescription = "GestureX transparent touch target beside camera"
            isClickable = true
            isFocusable = false
            val customPoints = mutableListOf<Pair<Float, Float>>()
            setOnTouchListener { _, event ->
                if (event.pointerCount != 1 || event.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
                    val cancel = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
                    detector.onTouchEvent(cancel)
                    cancel.recycle()
                    customPoints.clear()
                } else {
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> { customPoints.clear(); customPoints.add(event.x to event.y); detector.onTouchEvent(event) }
                        MotionEvent.ACTION_MOVE -> { customPoints.add(event.x to event.y); detector.onTouchEvent(event) }
                        MotionEvent.ACTION_UP -> {
                            customPoints.add(event.x to event.y)
                            if (matchesCustomGesture(customPoints)) {
                                val cancel = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
                                detector.onTouchEvent(cancel)
                                cancel.recycle()
                                dispatchConfigured("custom_gesture")
                            } else detector.onTouchEvent(event)
                            customPoints.clear()
                        }
                        else -> detector.onTouchEvent(event)
                    }
                }
                true
            }
        }
        val params = WindowManager.LayoutParams(width, height, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = target.left
            y = target.top
            windowAnimations = 0
            if (Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        try {
            windowManager.addView(touchTarget, params)
            overlayViews.add(touchTarget)
        } catch (_: Exception) {
            Toast.makeText(this@GestureXAccessibilityService, "Camera touch target could not be attached.", Toast.LENGTH_SHORT).show()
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

    private fun matchesCustomGesture(points: List<Pair<Float, Float>>): Boolean {
        if (points.size < 8) return false
        val saved = cachedCustomGesturePath
        if (saved.isBlank()) return false
        val target = saved.split(";").mapNotNull {
            val parts = it.split(",")
            if (parts.size != 2) null else runCatching { parts[0].toFloat() to parts[1].toFloat() }.getOrNull()
        }
        if (target.size < 4) return false
        fun normalize(input: List<Pair<Float, Float>>): List<Pair<Float, Float>> {
            val minX = input.minOf { it.first }; val maxX = input.maxOf { it.first }
            val minY = input.minOf { it.second }; val maxY = input.maxOf { it.second }
            val w = (maxX - minX).coerceAtLeast(1f); val h = (maxY - minY).coerceAtLeast(1f)
            return input.map { ((it.first-minX)/w) to ((it.second-minY)/h) }
        }
        fun resample(input: List<Pair<Float, Float>>, count: Int): List<Pair<Float, Float>> {
            val path = normalize(input)
            val lengths = mutableListOf(0f)
            for (i in 1 until path.size) {
                val dx = path[i].first-path[i-1].first; val dy = path[i].second-path[i-1].second
                lengths.add(lengths.last() + sqrt(dx*dx+dy*dy))
            }
            val total = lengths.last()
            if (total < 0.12f) return emptyList()
            return (0 until count).map { n ->
                val wanted = total * n / (count - 1)
                val idx = (1 until lengths.size).firstOrNull { lengths[it] >= wanted } ?: (lengths.size-1)
                val before = (idx-1).coerceAtLeast(0)
                val span = (lengths[idx]-lengths[before]).coerceAtLeast(0.0001f)
                val t = ((wanted-lengths[before])/span).coerceIn(0f,1f)
                (path[before].first+(path[idx].first-path[before].first)*t) to
                    (path[before].second+(path[idx].second-path[before].second)*t)
            }
        }
        val a = resample(points, 16); val b = resample(target, 16)
        if (a.isEmpty() || b.isEmpty()) return false
        val error = a.indices.map { i ->
            val dx = a[i].first-b[i].first; val dy = a[i].second-b[i].second
            sqrt(dx*dx+dy*dy)
        }.average()
        return error < 0.28
    }

    private fun dispatchConfigured(gesture: String) {
        scope.launch {
            val current = settings.settings.first()
            val actionId = when (gesture) {
                "single_tap" -> current.singleTapAction
                "double_tap" -> current.doubleTapAction
                "long_press" -> current.longPressAction
                "swipe" -> current.swipeAction
                "custom_gesture" -> current.customGestureAction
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
