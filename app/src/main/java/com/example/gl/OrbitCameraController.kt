package com.example.gl

import com.example.ui.CameraPreset
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ultra-smooth damped spherical orbit camera with:
 *  - Inertia fling on drag release
 *  - Safe elevation & water collision clamping
 *  - Cubic ease-in-out preset / hotspot fly-to transitions
 *  - Continuous cinematic drone tour mode
 *  - Subtle optional accelerometer/gyroscope parallax offset
 */
class OrbitCameraController {

    private var target = CameraPreset.PANORAMA.target
    private var distance = CameraPreset.PANORAMA.distance
    private var azimuthDeg = CameraPreset.PANORAMA.azimuthDeg
    private var elevationDeg = CameraPreset.PANORAMA.elevationDeg

    // Damped velocity for touch inertia
    private var velAzimuth = 0f
    private var velElevation = 0f
    private var velZoom = 0f

    // Fly-to transition state
    private var animating = false
    private var animElapsed = 0f
    private var animDuration = 1.05f
    private var startTarget = target
    private var endTarget = target
    private var startDist = distance
    private var endDist = distance
    private var startAz = azimuthDeg
    private var endAz = azimuthDeg
    private var startEl = elevationDeg
    private var endEl = elevationDeg

    var droneTourActive = false
    private var droneTime = 0f

    // Subtle real-time device tilt parallax (radians scaled to degrees)
    @Volatile var gyroAzOffset = 0f
    @Volatile var gyroElOffset = 0f

    // Latest resolved camera eye & target for renderer
    var eyePos: Vec3 = Vec3()
        private set
    var lookTarget: Vec3 = target
        private set

    init {
        recomputeEye()
    }

    fun flyTo(
        newTarget: Vec3,
        newDistance: Float,
        newAzimuthDeg: Float,
        newElevationDeg: Float,
        durationSec: Float = 1.0f,
        startDroneTour: Boolean = false,
    ) {
        droneTourActive = startDroneTour
        animating = true
        animElapsed = 0f
        animDuration = durationSec.coerceAtLeast(0.25f)
        startTarget = target
        endTarget = newTarget
        startDist = distance
        endDist = newDistance.coerceIn(38f, 920f)
        startAz = azimuthDeg
        endAz = newAzimuthDeg
        startEl = elevationDeg
        endEl = newElevationDeg.coerceIn(-4f, 82f)
        velAzimuth = 0f
        velElevation = 0f
        velZoom = 0f
    }

    fun flyToPreset(preset: CameraPreset) {
        flyTo(
            newTarget = preset.target,
            newDistance = preset.distance,
            newAzimuthDeg = preset.azimuthDeg,
            newElevationDeg = preset.elevationDeg,
            durationSec = if (preset == CameraPreset.DRONE_TOUR) 1.2f else 0.95f,
            startDroneTour = preset == CameraPreset.DRONE_TOUR,
        )
    }

    fun onUserDrag(dxPx: Float, dyPx: Float) {
        cancelAutoMotion()
        val sens = 0.22f
        val dAz = -dxPx * sens
        val dEl = dyPx * sens
        azimuthDeg = GlMath.normalizeAngleDeg(azimuthDeg + dAz)
        elevationDeg = (elevationDeg + dEl).coerceIn(-4f, 82f)
        velAzimuth = dAz * 24f
        velElevation = dEl * 24f
    }

    fun onUserPan(dxPx: Float, dyPx: Float) {
        cancelAutoMotion()
        val panScale = distance * 0.00145f
        val azRad = azimuthDeg * GlMath.DEG_TO_RAD
        val right = Vec3(cos(azRad), 0f, -sin(azRad))
        val up = Vec3(0f, 1f, 0f)
        val delta = right * (-dxPx * panScale) + up * (dyPx * panScale)
        target = Vec3(
            x = (target.x + delta.x).coerceIn(-360f, 360f),
            y = (target.y + delta.y).coerceIn(4f, 85f),
            z = (target.z + delta.z).coerceIn(-220f, 220f),
        )
    }

    fun onUserPinch(scaleFactor: Float) {
        if (scaleFactor <= 0f) return
        cancelAutoMotion()
        distance = (distance / scaleFactor).coerceIn(38f, 920f)
    }

    fun cancelAutoMotion() {
        animating = false
        droneTourActive = false
    }

    fun update(dt: Float) {
        val safeDt = dt.coerceIn(0.001f, 0.05f)
        if (animating) {
            animElapsed += safeDt
            val rawT = (animElapsed / animDuration).coerceIn(0f, 1f)
            val t = GlMath.easeInOutCubic(rawT)
            target = Vec3(
                GlMath.lerp(startTarget.x, endTarget.x, t),
                GlMath.lerp(startTarget.y, endTarget.y, t),
                GlMath.lerp(startTarget.z, endTarget.z, t),
            )
            distance = GlMath.lerp(startDist, endDist, t)
            azimuthDeg = GlMath.lerpAngleDeg(startAz, endAz, t)
            elevationDeg = GlMath.lerp(startEl, endEl, t)
            if (rawT >= 1f) animating = false
        } else if (droneTourActive) {
            droneTime += safeDt
            azimuthDeg = GlMath.normalizeAngleDeg(azimuthDeg + safeDt * 9.5f)
            elevationDeg = 14f + sin(droneTime * 0.42f) * 9.5f
            distance = 320f + sin(droneTime * 0.27f) * 115f
            target = Vec3(
                sin(droneTime * 0.19f) * 85f,
                26f + cos(droneTime * 0.31f) * 6f,
                0f,
            )
        } else {
            // Smooth inertia decay
            if (kotlin.math.abs(velAzimuth) > 0.05f || kotlin.math.abs(velElevation) > 0.05f) {
                azimuthDeg = GlMath.normalizeAngleDeg(azimuthDeg + velAzimuth * safeDt)
                elevationDeg = (elevationDeg + velElevation * safeDt).coerceIn(-4f, 82f)
                val damping = kotlin.math.exp(-safeDt * 5.2f)
                velAzimuth *= damping
                velElevation *= damping
            }
            if (kotlin.math.abs(velZoom) > 0.05f) {
                distance = (distance + velZoom * safeDt).coerceIn(38f, 920f)
                velZoom *= kotlin.math.exp(-safeDt * 6.0f)
            }
        }
        recomputeEye()
    }

    private fun recomputeEye() {
        val effAz = azimuthDeg + gyroAzOffset
        val effEl = (elevationDeg + gyroElOffset).coerceIn(-4f, 82f)
        var eye = GlMath.sphericalToCartesian(target, distance, effAz, effEl)
        // Prevent dipping underwater!
        if (eye.y < 3.6f) {
            eye = Vec3(eye.x, 3.6f, eye.z)
        }
        eyePos = eye
        lookTarget = target
    }
}
