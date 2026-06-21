package com.example

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import com.example.data.GestureSettings
import kotlin.math.max
import kotlin.math.min

enum class Zone {
    NONE, LEFT, MIDDLE, RIGHT
}

class GestureOverlayManager(
    private val context: Context,
    private val gestureCallback: GestureCallback
) {
    interface GestureCallback {
        fun onHomeAction()
        fun onBackAction()
        fun onRecentsAction()
    }

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: GestureBarView? = null
    private var isAdded = false

    private var currentSettings = GestureSettings()
    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

    fun updateSettings(settings: GestureSettings) {
        currentSettings = settings
        overlayView?.applySettings(settings)
        if (settings.isActive) {
            showOverlay()
        } else {
            hideOverlay()
        }
    }

    fun showOverlay() {
        if (isAdded) {
            updateOverlayLayout()
            return
        }

        try {
            val view = GestureBarView(context)
            view.applySettings(currentSettings)
            overlayView = view

            val density = context.resources.displayMetrics.density
            val restingHeightPx = (currentSettings.barHeightDp * density).toInt()

            val layoutParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                restingHeightPx,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                },
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.BOTTOM
                x = 0
                y = 0
            }

            windowManager.addView(view, layoutParams)
            isAdded = true
            Log.d("GestureOverlayManager", "Overlay added successfully")
        } catch (e: Exception) {
            Log.e("GestureOverlayManager", "Failed to add overlay", e)
        }
    }

    fun hideOverlay() {
        if (!isAdded) return
        try {
            overlayView?.let { windowManager.removeView(it) }
            overlayView = null
            isAdded = false
            Log.d("GestureOverlayManager", "Overlay removed successfully")
        } catch (e: Exception) {
            Log.e("GestureOverlayManager", "Failed to remove overlay", e)
        }
    }

    private fun updateOverlayLayout() {
        val view = overlayView ?: return
        try {
            val density = context.resources.displayMetrics.density
            val restingHeightPx = (currentSettings.barHeightDp * density).toInt()

            val lp = view.layoutParams as? WindowManager.LayoutParams ?: return
            lp.height = restingHeightPx
            windowManager.updateViewLayout(view, lp)
        } catch (e: Exception) {
            Log.e("GestureOverlayManager", "Failed to update layout", e)
        }
    }

    private fun triggerVibration(durationMs: Int) {
        if (!currentSettings.vibrationEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs.toLong(), VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs.toLong())
            }
        } catch (e: Exception) {
            Log.e("GestureOverlayManager", "Vibrate error", e)
        }
    }

    @SuppressLint("ViewConstructor")
    inner class GestureBarView(context: Context) : View(context) {
        private var settings = GestureSettings()
        private var screenWidth = 0
        private var screenHeight = 0

        // Gesture state
        private var startX = 0f
        private var startY = 0f
        private var currentX = 0f
        private var currentY = 0f
        private var isDragging = false
        private var touchedZone = Zone.NONE
        private var dragDistanceY = 0f
        private var isHoldTriggered = false

        private val handlerRef = Handler(Looper.getMainLooper())
        private val holdRunnable = Runnable {
            if (isDragging && touchedZone == Zone.MIDDLE && !isHoldTriggered) {
                if (dragDistanceY >= settings.sensitivityPx) {
                    isHoldTriggered = true
                    triggerVibration(settings.vibrationDurationMs + 20) // Slightly longer vibrate for hold
                    invalidate()
                }
            }
        }

        private val paintIndicator = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        private val paintFeedback = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(24f, BlurMaskFilter.Blur.NORMAL)
        }

        fun applySettings(newSettings: GestureSettings) {
            settings = newSettings
            paintIndicator.color = Color.parseColor(newSettings.colorHex)
            paintFeedback.color = Color.parseColor(newSettings.colorHex)
            glowPaint.color = Color.parseColor(newSettings.colorHex)
            invalidate()
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            screenWidth = w
            // Set dynamic height bounds during size changes to prevent crashes
            if (h > (settings.barHeightDp * resources.displayMetrics.density * 2)) {
                // We are expanded, don't update resting layout bounds
            } else {
                screenHeight = h
            }
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            val action = event.actionMasked

            val density = resources.displayMetrics.density
            val restingHeightPx = (settings.barHeightDp * density).toInt()

            when (action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    currentX = startX
                    currentY = startY
                    dragDistanceY = 0f
                    isDragging = true
                    isHoldTriggered = false

                    // Determine Zone
                    val xRatio = startX / resources.displayMetrics.widthPixels
                    touchedZone = when {
                        xRatio < settings.leftRatio -> Zone.LEFT
                        xRatio > (1.0f - settings.rightRatio) -> Zone.RIGHT
                        else -> Zone.MIDDLE
                    }

                    // Schedule Hold detector for MIDDLE zone (Recents)
                    if (touchedZone == Zone.MIDDLE) {
                        handlerRef.postDelayed(holdRunnable, 320)
                    }

                    // Dynamically Expand Window Layout to 220dp height during the swipe
                    // so we have a larger clean drawing canvas for visual feedback animations
                    expandOverlayWindow(activeHeightDp = 220)
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!isDragging) return false
                    currentX = event.rawX
                    currentY = event.rawY

                    // Drag Y offset (drag up is positive)
                    dragDistanceY = max(0f, startY - currentY)

                    // Track Hold state update
                    if (touchedZone == Zone.MIDDLE && !isHoldTriggered) {
                        if (dragDistanceY < settings.sensitivityPx) {
                            // If user drags down or is below sensitivity, postpone hold trigger range
                        }
                    }

                    invalidate()
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    handlerRef.removeCallbacks(holdRunnable)

                    if (isDragging) {
                        dragDistanceY = max(0f, startY - currentY)
                        if (dragDistanceY >= settings.sensitivityPx) {
                            // Trigger gesture action based on zone
                            when (touchedZone) {
                                Zone.LEFT -> {
                                    triggerVibration(settings.vibrationDurationMs)
                                    gestureCallback.onBackAction()
                                }
                                Zone.RIGHT -> {
                                    triggerVibration(settings.vibrationDurationMs)
                                    gestureCallback.onBackAction()
                                }
                                Zone.MIDDLE -> {
                                    if (isHoldTriggered) {
                                        gestureCallback.onRecentsAction()
                                    } else {
                                        triggerVibration(settings.vibrationDurationMs)
                                        gestureCallback.onHomeAction()
                                    }
                                }
                                Zone.NONE -> {}
                            }
                        }
                    }

                    resetGestureState()
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    handlerRef.removeCallbacks(holdRunnable)
                    resetGestureState()
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        private fun resetGestureState() {
            isDragging = false
            touchedZone = Zone.NONE
            dragDistanceY = 0f
            isHoldTriggered = false
            collapseOverlayWindow()
            invalidate()
        }

        private fun expandOverlayWindow(activeHeightDp: Int) {
            try {
                val density = resources.displayMetrics.density
                val activeHeightPx = (activeHeightDp * density).toInt()

                val lp = layoutParams as? WindowManager.LayoutParams ?: return
                lp.height = activeHeightPx
                windowManager.updateViewLayout(this, lp)
            } catch (e: Exception) {
                Log.e("GestureOverlayManager", "Expand window failed", e)
            }
        }

        private fun collapseOverlayWindow() {
            try {
                val density = resources.displayMetrics.density
                val restingHeightPx = (settings.barHeightDp * density).toInt()

                val lp = layoutParams as? WindowManager.LayoutParams ?: return
                lp.height = restingHeightPx
                windowManager.updateViewLayout(this, lp)
            } catch (e: Exception) {
                Log.e("GestureOverlayManager", "Collapse window failed", e)
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()

            // 1. Draw resting indicators if showIndicators is true and not actively dragging
            if (settings.showIndicators && !isDragging) {
                drawRestingPills(canvas, w, h)
                return
            }

            // 2. Draw active dragging visual feedback
            if (isDragging && touchedZone != Zone.NONE) {
                drawActiveGestureFeedback(canvas, w, h)
            }
        }

        private fun drawRestingPills(canvas: Canvas, w: Float, h: Float) {
            val pillHeight = 4f * resources.displayMetrics.density
            val pillMargin = 8f * resources.displayMetrics.density

            // Determine zone division widths
            val leftBoundary = w * settings.leftRatio
            val rightBoundary = w * (1.0f - settings.rightRatio)

            // Make the indicator look gorgeous: thin capsules centered in each zone
            paintIndicator.alpha = 140 // Semi-transparent at rest

            // Left Pill (Back)
            val leftPillWidth = w * 0.15f
            val leftPillCenter = leftBoundary / 2f
            canvas.drawRoundRect(
                leftPillCenter - leftPillWidth / 2f,
                h - pillHeight - pillMargin,
                leftPillCenter + leftPillWidth / 2f,
                h - pillMargin,
                pillHeight / 2f,
                pillHeight / 2f,
                paintIndicator
            )

            // Right Pill (Back)
            val rightPillWidth = w * 0.15f
            val rightPillCenter = rightBoundary + (w - rightBoundary) / 2f
            canvas.drawRoundRect(
                rightPillCenter - rightPillWidth / 2f,
                h - pillHeight - pillMargin,
                rightPillCenter + rightPillWidth / 2f,
                h - pillMargin,
                pillHeight / 2f,
                pillHeight / 2f,
                paintIndicator
            )

            // Middle Pill (Home/Recents)
            val midPillWidth = w * 0.25f
            val midPillCenter = leftBoundary + (rightBoundary - leftBoundary) / 2f
            canvas.drawRoundRect(
                midPillCenter - midPillWidth / 2f,
                h - pillHeight - pillMargin,
                midPillCenter + midPillWidth / 2f,
                h - pillMargin,
                pillHeight / 2f,
                pillHeight / 2f,
                paintIndicator
            )
        }

        private fun drawActiveGestureFeedback(canvas: Canvas, w: Float, h: Float) {
            // Calculate starting coordinate within the current view
            // Since the system window coordinates starts from top-left, but onTouchEvent coordinates are raw.
            // We map startX into local coordinate
            val localX = min(max(startX, 0f), w)

            val baseColor = Color.parseColor(settings.colorHex)

            // We calculate a normalized interpolation value for animation [0.0 - 1.0]
            val maxDragRange = 140f * resources.displayMetrics.density
            val rawProgress = dragDistanceY / maxDragRange
            val progress = min(max(rawProgress, 0f), 1.0f) // Clamped

            // Draw a beautiful soft ambient neon glow around the active dragging zone
            glowPaint.alpha = (progress * 60).toInt()
            canvas.drawCircle(localX, h, (40f * resources.displayMetrics.density) + (dragDistanceY * 0.3f), glowPaint)

            // Draw interactive shape depending on zone selection
            when (touchedZone) {
                Zone.LEFT, Zone.RIGHT -> {
                    // Back gesture action progress: Draw an elegant neon side fluid arc or bubble rising up
                    paintFeedback.color = baseColor
                    paintFeedback.alpha = (100 + progress * 155).toInt() // Becomes more opaque as user swipes

                    val radius = (15f * resources.displayMetrics.density) + (dragDistanceY * 0.25f)
                    val bubbleY = h - dragDistanceY

                    // Draw dragging bubble line representing feedback
                    canvas.drawCircle(localX, bubbleY, radius, paintFeedback)

                    // Draw connecting track from the bottom edge to the bubble
                    val path = Path().apply {
                        moveTo(localX - radius * 0.8f, h)
                        quadTo(localX, bubbleY + radius, localX + radius * 0.8f, h)
                        close()
                    }
                    canvas.drawPath(path, paintFeedback)

                    // Draw an inner back symbol on the bubble if custom indicator is complete
                    if (progress > 0.4f) {
                        val symbolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.BLACK
                            style = Paint.Style.STROKE
                            strokeWidth = 3f * resources.displayMetrics.density
                            strokeCap = Paint.Cap.ROUND
                            strokeJoin = Paint.Join.ROUND
                        }
                        val arrowX = localX + (if (touchedZone == Zone.LEFT) 2f else -2f) * resources.displayMetrics.density
                        val arrowPath = Path().apply {
                            moveTo(arrowX + 4f * resources.displayMetrics.density, bubbleY - 5f * resources.displayMetrics.density)
                            lineTo(arrowX - 2f * resources.displayMetrics.density, bubbleY)
                            lineTo(arrowX + 4f * resources.displayMetrics.density, bubbleY + 5f * resources.displayMetrics.density)
                        }
                        canvas.drawPath(arrowPath, symbolPaint)
                    }
                }
                Zone.MIDDLE -> {
                    // Home/Recents gesture dynamics:
                    // If hold is triggered, we shift color to a beautiful glowing yellow/golden tone to represent Recents action!
                    if (isHoldTriggered) {
                        // Recents visual cue: Neon golden/amber
                        paintFeedback.color = Color.parseColor("#FFD700")
                        glowPaint.color = Color.parseColor("#FFD700")
                    } else {
                        paintFeedback.color = baseColor
                    }

                    val progressScale = if (isHoldTriggered) 1.2f else 1.0f
                    val bubbleWidth = ((30f + dragDistanceY * 0.2f) * resources.displayMetrics.density) * progressScale
                    val bubbleHeight = (12f * resources.displayMetrics.density) * progressScale
                    val bubbleY = h - dragDistanceY

                    paintFeedback.alpha = (120 + progress * 135).toInt()

                    // Draw a gorgeous oval capsule representing the status bar home gesture rising up under finger
                    val rect = RectF(
                        localX - bubbleWidth / 2f,
                        bubbleY - bubbleHeight / 2f,
                        localX + bubbleWidth / 2f,
                        bubbleY + bubbleHeight / 2f
                    )
                    canvas.drawRoundRect(rect, bubbleHeight / 2f, bubbleHeight / 2f, paintFeedback)

                    // Draw a subtle connecting guide string
                    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = paintFeedback.color
                        strokeWidth = 2f * resources.displayMetrics.density
                        style = Paint.Style.STROKE
                        alpha = (progress * 80).toInt()
                    }
                    canvas.drawLine(localX, h, localX, bubbleY, linePaint)
                }
                Zone.NONE -> {}
            }
        }
    }
}
