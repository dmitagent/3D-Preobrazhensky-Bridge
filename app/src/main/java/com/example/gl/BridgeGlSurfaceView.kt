package com.example.gl

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import kotlin.math.abs

/**
 * Interactive multi-touch GLSurfaceView wrapper with:
 *  - 1-finger drag: damped orbital rotation
 *  - 2-finger pinch: smooth zoom
 *  - 2-finger drag: free target panning
 *  - Double-tap: reset to panoramic hero view
 */
@SuppressLint("ViewConstructor")
class BridgeGlSurfaceView(
    context: Context,
    val renderer: BridgeGlRenderer,
    private val onDoubleTapReset: () -> Unit,
    private val onUserCameraInteract: () -> Unit,
) : GLSurfaceView(context) {

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var lastMidX = 0f
    private var lastMidY = 0f
    private var isDragging = false
    private var isMultiTouch = false

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                renderer.camera.onUserPinch(detector.scaleFactor)
                onUserCameraInteract()
                return true
            }
        },
    )

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                onDoubleTapReset()
                return true
            }
        },
    )

    init {
        setEGLContextClientVersion(2)
        // Prefer crisp RGB888 + 24-bit depth buffer; fall back gracefully on emulators
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                isDragging = true
                isMultiTouch = false
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                isMultiTouch = true
                if (event.pointerCount >= 2) {
                    lastMidX = (event.getX(0) + event.getX(1)) * 0.5f
                    lastMidY = (event.getY(0) + event.getY(1)) * 0.5f
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount >= 2) {
                    val midX = (event.getX(0) + event.getX(1)) * 0.5f
                    val midY = (event.getY(0) + event.getY(1)) * 0.5f
                    val dx = midX - lastMidX
                    val dy = midY - lastMidY
                    if (abs(dx) < 120f && abs(dy) < 120f) {
                        renderer.camera.onUserPan(dx, dy)
                        onUserCameraInteract()
                    }
                    lastMidX = midX
                    lastMidY = midY
                } else if (isDragging && !isMultiTouch && !scaleDetector.isInProgress) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    if (abs(dx) > 0.5f || abs(dy) > 0.5f) {
                        renderer.camera.onUserDrag(dx, dy)
                        onUserCameraInteract()
                    }
                    lastTouchX = event.x
                    lastTouchY = event.y
                }
            }

            MotionEvent.ACTION_POINTER_UP -> {
                if (event.pointerCount <= 2) {
                    val remaining = if (event.actionIndex == 0) 1 else 0
                    lastTouchX = event.getX(remaining)
                    lastTouchY = event.getY(remaining)
                    isMultiTouch = false
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                isMultiTouch = false
            }
        }
        return true
    }

    override fun onDetachedFromWindow() {
        queueEvent { renderer.release() }
        super.onDetachedFromWindow()
    }
}
