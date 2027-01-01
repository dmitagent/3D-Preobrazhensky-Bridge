package com.example.gl

import android.opengl.Matrix
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
}

object GlMath {
    const val DEG_TO_RAD = (PI / 180.0).toFloat()

    fun clamp(v: Float, min: Float, max: Float): Float = v.coerceIn(min, max)

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = clamp((x - edge0) / (edge1 - edge0), 0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun easeInOutCubic(t: Float): Float {
        val c = clamp(t, 0f, 1f)
        return if (c < 0.5f) 4f * c * c * c else 1f - ((-2f * c + 2f).let { it * it * it }) / 2f
    }

    fun normalizeAngleDeg(angle: Float): Float {
        var a = angle % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    fun lerpAngleDeg(from: Float, to: Float, t: Float): Float {
        val delta = normalizeAngleDeg(to - from)
        return from + delta * t
    }

    fun sphericalToCartesian(target: Vec3, distance: Float, azimuthDeg: Float, elevationDeg: Float): Vec3 {
        val az = azimuthDeg * DEG_TO_RAD
        val el = elevationDeg * DEG_TO_RAD
        val cosEl = cos(el)
        val x = target.x + distance * cosEl * sin(az)
        val y = target.y + distance * sin(el)
        val z = target.z + distance * cosEl * cos(az)
        return Vec3(x, y, z)
    }

    /**
     * Projects a 3D world point to 2D normalized viewport pixel coordinates.
     * Returns null if behind camera.
     */
    fun projectToScreen(
        world: Vec3,
        vpMatrix: FloatArray,
        viewportWidth: Int,
        viewportHeight: Int,
        outVec: FloatArray,
    ): Boolean {
        val x = vpMatrix[0] * world.x + vpMatrix[4] * world.y + vpMatrix[8] * world.z + vpMatrix[12]
        val y = vpMatrix[1] * world.x + vpMatrix[5] * world.y + vpMatrix[9] * world.z + vpMatrix[13]
        val z = vpMatrix[2] * world.x + vpMatrix[6] * world.y + vpMatrix[10] * world.z + vpMatrix[14]
        val w = vpMatrix[3] * world.x + vpMatrix[7] * world.y + vpMatrix[11] * world.z + vpMatrix[15]
        if (w <= 0.1f) return false
        val invW = 1f / w
        val ndcX = x * invW
        val ndcY = y * invW
        val ndcZ = z * invW
        if (ndcZ < -1f || ndcZ > 1f) return false
        outVec[0] = (ndcX * 0.5f + 0.5f) * viewportWidth
        outVec[1] = (1f - (ndcY * 0.5f + 0.5f)) * viewportHeight
        outVec[2] = ndcZ
        return ndcX in -1.15f..1.15f && ndcY in -1.15f..1.15f
    }

    fun buildLookAt(out: FloatArray, eye: Vec3, target: Vec3, up: Vec3 = Vec3(0f, 1f, 0f)) {
        Matrix.setLookAtM(out, 0, eye.x, eye.y, eye.z, target.x, target.y, target.z, up.x, up.y, up.z)
    }

    fun colorLerp(a: FloatArray, b: FloatArray, t: Float, out: FloatArray) {
        val c = clamp(t, 0f, 1f)
        out[0] = a[0] + (b[0] - a[0]) * c
        out[1] = a[1] + (b[1] - a[1]) * c
        out[2] = a[2] + (b[2] - a[2]) * c
    }
}
