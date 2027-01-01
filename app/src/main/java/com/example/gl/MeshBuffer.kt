package com.example.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex layout for textured WORLD shader:
 *   pos (3) + normal (3) + color (4) + mat (4) + uv (2) = 16 floats (64 bytes) per vertex.
 */
class GlMesh(
    val vertexCount: Int,
    private val vboId: Int,
) {
    fun draw(
        posLoc: Int,
        normLoc: Int,
        colLoc: Int,
        matLoc: Int,
        uvLoc: Int,
        mode: Int = GLES20.GL_TRIANGLES,
    ) {
        if (vertexCount == 0 || vboId == 0) return
        val stride = MeshBuilder.FLOATS_PER_VERTEX * 4
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, stride, 0)
        GLES20.glEnableVertexAttribArray(normLoc)
        GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)
        GLES20.glEnableVertexAttribArray(colLoc)
        GLES20.glVertexAttribPointer(colLoc, 4, GLES20.GL_FLOAT, false, stride, 6 * 4)
        GLES20.glEnableVertexAttribArray(matLoc)
        GLES20.glVertexAttribPointer(matLoc, 4, GLES20.GL_FLOAT, false, stride, 10 * 4)
        GLES20.glEnableVertexAttribArray(uvLoc)
        GLES20.glVertexAttribPointer(uvLoc, 2, GLES20.GL_FLOAT, false, stride, 14 * 4)
        GLES20.glDrawArrays(mode, 0, vertexCount)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun release() {
        if (vboId != 0) {
            GLES20.glDeleteBuffers(1, intArrayOf(vboId), 0)
        }
    }
}

class GlLineMesh(
    val vertexCount: Int,
    private val vboId: Int,
) {
    fun draw(posLoc: Int, colLoc: Int) {
        if (vertexCount == 0 || vboId == 0) return
        val stride = 7 * 4
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, stride, 0)
        GLES20.glEnableVertexAttribArray(colLoc)
        GLES20.glVertexAttribPointer(colLoc, 4, GLES20.GL_FLOAT, false, stride, 3 * 4)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, vertexCount)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun release() {
        if (vboId != 0) {
            GLES20.glDeleteBuffers(1, intArrayOf(vboId), 0)
        }
    }
}

class SimplePosMesh(
    val vertexCount: Int,
    private val vboId: Int,
    val drawMode: Int = GLES20.GL_TRIANGLES,
) {
    fun draw(posLoc: Int) {
        if (vertexCount == 0 || vboId == 0) return
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 3 * 4, 0)
        GLES20.glDrawArrays(drawMode, 0, vertexCount)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun release() {
        if (vboId != 0) {
            GLES20.glDeleteBuffers(1, intArrayOf(vboId), 0)
        }
    }
}

data class MatColor(
    val r: Float,
    val g: Float,
    val b: Float,
    val a: Float = 1f,
    val roughness: Float = 0.78f,
    val emissive: Float = 0f,
    val stress: Float = 0f,
    val matType: Float = 0f, // 0=concrete, 1=rock, 2=foliage, 3=metal/asphalt/glass, 4=emissive
    val uvScale: Float = 0.055f, // world-meter texture tiling scale
)

class MeshBuilder(initialFloats: Int = 16384) {
    companion object {
        const val FLOATS_PER_VERTEX = 16
    }

    private var data = FloatArray(initialFloats)
    private var size = 0

    private var lineData: FloatArray? = null
    private var lineSize = 0

    fun enableWireframeCapture(initialFloats: Int = 4096) {
        if (lineData == null) lineData = FloatArray(initialFloats)
    }

    private fun ensureCapacity(extra: Int) {
        if (size + extra > data.size) {
            var newSize = data.size * 2
            while (newSize < size + extra) newSize *= 2
            data = data.copyOf(newSize)
        }
    }

    private fun ensureLineCapacity(extra: Int) {
        val ld = lineData ?: return
        if (lineSize + extra > ld.size) {
            var newSize = ld.size * 2
            while (newSize < lineSize + extra) newSize *= 2
            lineData = ld.copyOf(newSize)
        }
    }

    fun vertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        c: MatColor,
        stressOverride: Float = -1f,
        u: Float? = null,
        v: Float? = null,
    ) {
        ensureCapacity(FLOATS_PER_VERTEX)
        // Automatic tri-planar world-space UV projection so concrete blocks & stone never stretch!
        val uu: Float
        val vv: Float
        if (u != null && v != null) {
            uu = u; vv = v
        } else {
            val ax = abs(nx); val ay = abs(ny); val az = abs(nz)
            val s = c.uvScale
            when {
                ay >= ax && ay >= az -> { uu = x * s; vv = z * s }
                ax >= az -> { uu = z * s; vv = y * s }
                else -> { uu = x * s; vv = y * s }
            }
        }
        val i = size
        data[i] = x; data[i + 1] = y; data[i + 2] = z
        data[i + 3] = nx; data[i + 4] = ny; data[i + 5] = nz
        data[i + 6] = c.r; data[i + 7] = c.g; data[i + 8] = c.b; data[i + 9] = c.a
        data[i + 10] = c.roughness
        data[i + 11] = c.emissive
        data[i + 12] = if (stressOverride >= 0f) stressOverride else c.stress
        data[i + 13] = c.matType
        data[i + 14] = uu
        data[i + 15] = vv
        size += FLOATS_PER_VERTEX
    }

    fun addLineSegment(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        r: Float, g: Float, b: Float, a: Float = 0.85f,
    ) {
        if (lineData == null) return
        ensureLineCapacity(14)
        val ld = lineData!!
        val i = lineSize
        ld[i] = x1; ld[i + 1] = y1; ld[i + 2] = z1
        ld[i + 3] = r; ld[i + 4] = g; ld[i + 5] = b; ld[i + 6] = a
        ld[i + 7] = x2; ld[i + 8] = y2; ld[i + 9] = z2
        ld[i + 10] = r; ld[i + 11] = g; ld[i + 12] = b; ld[i + 13] = a
        lineSize += 14
    }

    fun addTri(a: Vec3, b: Vec3, c: Vec3, col: MatColor, stressA: Float = -1f, stressB: Float = -1f, stressC: Float = -1f) {
        val ux = b.x - a.x; val uy = b.y - a.y; val uz = b.z - a.z
        val vx = c.x - a.x; val vy = c.y - a.y; val vz = c.z - a.z
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        if (len < 1e-6f) return
        nx /= len; ny /= len; nz /= len
        vertex(a.x, a.y, a.z, nx, ny, nz, col, stressA)
        vertex(b.x, b.y, b.z, nx, ny, nz, col, stressB)
        vertex(c.x, c.y, c.z, nx, ny, nz, col, stressC)
    }

    fun addQuad(
        p0: Vec3, p1: Vec3, p2: Vec3, p3: Vec3,
        col: MatColor,
        s0: Float = -1f, s1: Float = -1f, s2: Float = -1f, s3: Float = -1f,
        captureEdges: Boolean = false,
    ) {
        addTri(p0, p1, p2, col, s0, s1, s2)
        addTri(p0, p2, p3, col, s0, s2, s3)
        if (captureEdges && lineData != null) {
            val lr = 0.35f; val lg = 0.80f; val lb = 1.0f; val la = 0.65f
            addLineSegment(p0.x, p0.y, p0.z, p1.x, p1.y, p1.z, lr, lg, lb, la)
            addLineSegment(p1.x, p1.y, p1.z, p2.x, p2.y, p2.z, lr, lg, lb, la)
            addLineSegment(p2.x, p2.y, p2.z, p3.x, p3.y, p3.z, lr, lg, lb, la)
            addLineSegment(p3.x, p3.y, p3.z, p0.x, p0.y, p0.z, lr, lg, lb, la)
        }
    }

    fun addBox(
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
        col: MatColor,
        wireframe: Boolean = false,
        stressOverride: Float = -1f,
    ) {
        val p000 = Vec3(minX, minY, minZ)
        val p100 = Vec3(maxX, minY, minZ)
        val p110 = Vec3(maxX, maxY, minZ)
        val p010 = Vec3(minX, maxY, minZ)
        val p001 = Vec3(minX, minY, maxZ)
        val p101 = Vec3(maxX, minY, maxZ)
        val p111 = Vec3(maxX, maxY, maxZ)
        val p011 = Vec3(minX, maxY, maxZ)
        addQuad(p001, p101, p111, p011, col, stressOverride, stressOverride, stressOverride, stressOverride, wireframe)
        addQuad(p100, p000, p010, p110, col, stressOverride, stressOverride, stressOverride, stressOverride, wireframe)
        addQuad(p101, p100, p110, p111, col, stressOverride, stressOverride, stressOverride, stressOverride, wireframe)
        addQuad(p000, p001, p011, p010, col, stressOverride, stressOverride, stressOverride, stressOverride, wireframe)
        addQuad(p011, p111, p110, p010, col, stressOverride, stressOverride, stressOverride, stressOverride, wireframe)
        addQuad(p000, p100, p101, p001, col, stressOverride, stressOverride, stressOverride, stressOverride, wireframe)
    }

    fun addBoxCentered(cx: Float, cy: Float, cz: Float, wx: Float, wy: Float, wz: Float, col: MatColor, wireframe: Boolean = false, stressOverride: Float = -1f) {
        addBox(cx - wx * 0.5f, cy - wy * 0.5f, cz - wz * 0.5f, cx + wx * 0.5f, cy + wy * 0.5f, cz + wz * 0.5f, col, wireframe, stressOverride)
    }

    /**
     * Smooth loft between two rings of 3D points (ideal for the streamlined Soviet Meteor hydrofoil!).
     */
    fun addLoftRing(ringA: List<Vec3>, ringB: List<Vec3>, col: MatColor) {
        val n = ringA.size
        for (i in 0 until n) {
            val next = (i + 1) % n
            addQuad(ringA[i], ringA[next], ringB[next], ringB[i], col)
        }
    }

    fun addCylinderY(
        cx: Float, cz: Float,
        yBottom: Float, yTop: Float,
        rBottom: Float, rTop: Float,
        segments: Int,
        col: MatColor,
        capBottom: Boolean = false,
        capTop: Boolean = true,
    ) {
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val p0 = Vec3(cx + c0 * rBottom, yBottom, cz + s0 * rBottom)
            val p1 = Vec3(cx + c1 * rBottom, yBottom, cz + s1 * rBottom)
            val p2 = Vec3(cx + c1 * rTop, yTop, cz + s1 * rTop)
            val p3 = Vec3(cx + c0 * rTop, yTop, cz + s0 * rTop)
            addQuad(p0, p1, p2, p3, col)
            if (capTop) addTri(Vec3(cx, yTop, cz), p3, p2, col)
            if (capBottom) addTri(Vec3(cx, yBottom, cz), p1, p0, col)
        }
    }

    fun addCone(cx: Float, yBottom: Float, cz: Float, height: Float, radius: Float, segments: Int, col: MatColor) {
        val apex = Vec3(cx, yBottom + height, cz)
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val p0 = Vec3(cx + cos(a0) * radius, yBottom, cz + sin(a0) * radius)
            val p1 = Vec3(cx + cos(a1) * radius, yBottom, cz + sin(a1) * radius)
            addTri(p0, p1, apex, col)
        }
    }

    fun addIcoSphereApprox(cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float, col: MatColor, latSteps: Int = 5, lonSteps: Int = 7) {
        for (i in 0 until latSteps) {
            val t0 = -Math.PI.toFloat() * 0.5f + Math.PI.toFloat() * i / latSteps
            val t1 = -Math.PI.toFloat() * 0.5f + Math.PI.toFloat() * (i + 1) / latSteps
            for (j in 0 until lonSteps) {
                val p0 = Math.PI.toFloat() * 2f * j / lonSteps
                val p1 = Math.PI.toFloat() * 2f * (j + 1) / lonSteps
                val v00 = Vec3(cx + rx * cos(t0) * cos(p0), cy + ry * sin(t0), cz + rz * cos(t0) * sin(p0))
                val v01 = Vec3(cx + rx * cos(t0) * cos(p1), cy + ry * sin(t0), cz + rz * cos(t0) * sin(p1))
                val v11 = Vec3(cx + rx * cos(t1) * cos(p1), cy + ry * sin(t1), cz + rz * cos(t1) * sin(p1))
                val v10 = Vec3(cx + rx * cos(t1) * cos(p0), cy + ry * sin(t1), cz + rz * cos(t1) * sin(p0))
                addQuad(v00, v01, v11, v10, col)
            }
        }
    }

    fun addBeam(a: Vec3, b: Vec3, halfWidth: Float, halfHeight: Float, col: MatColor, wireframe: Boolean = false) {
        val dir = (b - a).normalized()
        val refUp = if (abs(dir.y) < 0.92f) Vec3(0f, 1f, 0f) else Vec3(0f, 0f, 1f)
        val side = dir.cross(refUp).normalized() * halfWidth
        val up = side.cross(dir).normalized() * halfHeight

        val a0 = a - side - up; val a1 = a + side - up; val a2 = a + side + up; val a3 = a - side + up
        val b0 = b - side - up; val b1 = b + side - up; val b2 = b + side + up; val b3 = b - side + up

        addQuad(a0, b0, b1, a1, col, captureEdges = wireframe)
        addQuad(a1, b1, b2, a2, col, captureEdges = wireframe)
        addQuad(a2, b2, b3, a3, col, captureEdges = wireframe)
        addQuad(a3, b3, b0, a0, col, captureEdges = wireframe)
        addQuad(a0, a1, a2, a3, col)
        addQuad(b3, b2, b1, b0, col)
    }

    fun uploadToGpu(): GlMesh {
        val count = size / FLOATS_PER_VERTEX
        if (count == 0) return GlMesh(0, 0)
        val buf: FloatBuffer = ByteBuffer.allocateDirect(size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(data, 0, size)
        buf.position(0)
        val vbo = IntArray(1)
        GLES20.glGenBuffers(1, vbo, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo[0])
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, size * 4, buf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        return GlMesh(count, vbo[0])
    }

    fun uploadWireframeToGpu(): GlLineMesh {
        val ld = lineData ?: return GlLineMesh(0, 0)
        val count = lineSize / 7
        if (count == 0) return GlLineMesh(0, 0)
        val buf = ByteBuffer.allocateDirect(lineSize * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(ld, 0, lineSize)
        buf.position(0)
        val vbo = IntArray(1)
        GLES20.glGenBuffers(1, vbo, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo[0])
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, lineSize * 4, buf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        return GlLineMesh(count, vbo[0])
    }
}
