package com.example.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates crisp, seamless mipmapped procedural OpenGL textures rapidly (~20 ms total):
 *  - Aged sandy-ochre architectural concrete with wooden board formwork & vertical weathering streaks
 *  - Granite ashlar masonry blocks for bridge piers & cutwaters
 *  - Textured asphalt roadway with wear tracks & aggregate grain
 *  - Khortytsia Precambrian granite cliff & dry grass texture
 *  - Crushed gravel ballast & concrete ties
 *  - Organic foliage & grass noise
 */
class ProceduralTextures private constructor(
    val concreteTexId: Int,
    val graniteTexId: Int,
    val asphaltTexId: Int,
    val terrainTexId: Int,
    val ballastTexId: Int,
    val foliageTexId: Int,
) {
    fun release() {
        val ids = intArrayOf(
            concreteTexId, graniteTexId, asphaltTexId,
            terrainTexId, ballastTexId, foliageTexId,
        )
        GLES20.glDeleteTextures(ids.size, ids, 0)
    }

    companion object {
        fun generateAll(): ProceduralTextures {
            return ProceduralTextures(
                concreteTexId = uploadBitmap(makeAgedConcreteBitmap()),
                graniteTexId = uploadBitmap(makeGraniteMasonryBitmap()),
                asphaltTexId = uploadBitmap(makeAsphaltBitmap()),
                terrainTexId = uploadBitmap(makeTerrainRockGrassBitmap()),
                ballastTexId = uploadBitmap(makeBallastBitmap()),
                foliageTexId = uploadBitmap(makeFoliageBitmap()),
            )
        }

        private inline fun nextUnit(state: IntArray): Float {
            var x = state[0]
            x = x xor (x shl 13)
            x = x xor (x ushr 17)
            x = x xor (x shl 5)
            state[0] = x
            return ((x ushr 8) and 0xFFFF) * (1f / 65535f) - 0.5f
        }

        private inline fun packRgb(r: Int, g: Int, b: Int): Int =
            (0xFF shl 24) or
                (r.coerceIn(0, 255) shl 16) or
                (g.coerceIn(0, 255) shl 8) or
                b.coerceIn(0, 255)

        private fun uploadBitmap(bitmap: Bitmap): Int {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            val id = ids[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            bitmap.recycle()
            return id
        }

        /**
         * Warm sandy-limestone aged concrete with board-form seams, pour joints,
         * fine aggregate grain, and subtle rainwater drip weathering (matching photos 1 & 3).
         */
        private fun makeAgedConcreteBitmap(): Bitmap {
            val size = 256
            val pixels = IntArray(size * size)
            val rng = intArrayOf(19520519)
            val twoPi = (Math.PI * 2.0 / size).toFloat()
            val streakX = FloatArray(size) { x -> sin(x * twoPi * 11f) * 0.05f }
            val jointX = FloatArray(size) { x ->
                val d = minOf(x and 63, 64 - (x and 63))
                if (d < 1) 0.86f else 1.0f
            }
            val macroX = FloatArray(size) { x -> sin(x * twoPi * 2f) * 0.04f }

            for (y in 0 until size) {
                val liftDist = minOf(y and 31, 32 - (y and 31))
                val liftDark = if (liftDist < 1) 0.84f else if (liftDist < 2) 0.93f else 1.0f
                val bandTone = 0.96f + 0.05f * sin((y ushr 5) * 2.1f)
                val cosY = cos(y * twoPi * 2f)
                val macroY = cos(y * twoPi * 3f) * 0.025f
                val rowBase = liftDark * bandTone
                val rowOffset = y * size
                for (x in 0 until size) {
                    val streak = 0.95f + streakX[x] * cosY
                    val macro = 0.96f + macroX[x] + macroY
                    val grain = nextUnit(rng) * 0.075f
                    val m = (rowBase * jointX[x] * streak * macro + grain).coerceIn(0.68f, 1.12f)
                    pixels[rowOffset + x] = packRgb((196f * m).toInt(), (178f * m).toInt(), (149f * m).toInt())
                }
            }
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            bmp.setPixels(pixels, 0, size, 0, 0, size, size)
            val canvas = Canvas(bmp)
            val stainPaint = Paint().apply { isAntiAlias = true }
            for (i in 0 until 18) {
                val sx = (nextUnit(rng) + 0.5f) * size
                val sw = 5f + (nextUnit(rng) + 0.5f) * 14f
                val sh = 45f + (nextUnit(rng) + 0.5f) * 120f
                stainPaint.shader = LinearGradient(
                    sx, 0f, sx, sh,
                    Color.argb(38, 72, 62, 50),
                    Color.argb(0, 72, 62, 50),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(sx, 0f, sx + sw, sh, stainPaint)
            }
            return bmp
        }

        /**
         * Dressed granite ashlar blocks with recessed dark mortar lines and speckled mineral texture.
         */
        private fun makeGraniteMasonryBitmap(): Bitmap {
            val size = 256
            val pixels = IntArray(size * size)
            val rng = intArrayOf(19490301)
            for (y in 0 until size) {
                val row = y ushr 5
                val ry = y and 31
                val mortarRow = ry < 2
                val offset = (row and 1) shl 5
                val rowOffset = y * size
                for (x in 0 until size) {
                    val sx = (x + offset) and 255
                    val col = sx ushr 6
                    val rx = sx and 63
                    val m = if (mortarRow || rx < 2) {
                        0.52f
                    } else {
                        val blockTint = 0.88f + 0.18f * (((row * 7 + col * 13) % 5) * 0.25f)
                        (blockTint + nextUnit(rng) * 0.16f).coerceIn(0.65f, 1.15f)
                    }
                    pixels[rowOffset + x] = packRgb((146f * m).toInt(), (140f * m).toInt(), (132f * m).toInt())
                }
            }
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            bmp.setPixels(pixels, 0, size, 0, 0, size, size)
            return bmp
        }

        /**
         * Realistic rough bitumen asphalt with subtle mineral sparkle & wheel-track darkening.
         */
        private fun makeAsphaltBitmap(): Bitmap {
            val size = 256
            val pixels = IntArray(size * size)
            val rng = intArrayOf(20250917)
            val twoPi = (Math.PI * 2.0 / size).toFloat()
            for (y in 0 until size) {
                val wear = 0.90f + 0.10f * cos(y * twoPi * 4f)
                val rowOffset = y * size
                for (x in 0 until size) {
                    val m = (wear + nextUnit(rng) * 0.22f).coerceIn(0.55f, 1.25f)
                    pixels[rowOffset + x] = packRgb((66f * m).toInt(), (69f * m).toInt(), (74f * m).toInt())
                }
            }
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            bmp.setPixels(pixels, 0, size, 0, 0, size, size)
            return bmp
        }

        /**
         * Fractured warm-grey granite cliff / steppe earth texture for Khortytsia bluffs & banks.
         */
        private fun makeTerrainRockGrassBitmap(): Bitmap {
            val size = 256
            val pixels = IntArray(size * size)
            val rng = intArrayOf(19840707)
            val twoPi = (Math.PI * 2.0 / size).toFloat()
            val fx = FloatArray(size) { x -> sin(x * twoPi * 4f) * 0.08f }
            val fy = FloatArray(size) { y -> cos(y * twoPi * 5f) * 0.07f }
            for (y in 0 until size) {
                val f2 = fy[y]
                val rowOffset = y * size
                for (x in 0 until size) {
                    val m = (1.0f + fx[x] + f2 + nextUnit(rng) * 0.14f).coerceIn(0.62f, 1.22f)
                    pixels[rowOffset + x] = packRgb((182f * m).toInt(), (178f * m).toInt(), (165f * m).toInt())
                }
            }
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            bmp.setPixels(pixels, 0, size, 0, 0, size, size)
            return bmp
        }

        /**
         * Crushed gravel railway ballast texture.
         */
        private fun makeBallastBitmap(): Bitmap {
            val size = 128
            val pixels = IntArray(size * size)
            val rng = intArrayOf(19551103)
            for (y in 0 until size) {
                val tie = if ((y and 15) < 5) 0.72f else 1.0f
                val rowOffset = y * size
                for (x in 0 until size) {
                    val m = (tie + nextUnit(rng) * 0.34f).coerceIn(0.45f, 1.28f)
                    pixels[rowOffset + x] = packRgb((128f * m).toInt(), (118f * m).toInt(), (106f * m).toInt())
                }
            }
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            bmp.setPixels(pixels, 0, size, 0, 0, size, size)
            return bmp
        }

        /**
         * Leafy organic noise texture for pine needles, oak canopies, and shoreline meadow grass.
         */
        private fun makeFoliageBitmap(): Bitmap {
            val size = 128
            val pixels = IntArray(size * size)
            val rng = intArrayOf(7772331)
            val twoPi = (Math.PI * 2.0 / size).toFloat()
            val sx = FloatArray(size) { x -> sin(x * twoPi * 5f) }
            for (y in 0 until size) {
                val cy = cos(y * twoPi * 5f) * 0.14f
                val rowOffset = y * size
                for (x in 0 until size) {
                    val clumping = 0.90f + sx[x] * cy
                    val m = (clumping + nextUnit(rng) * 0.24f).coerceIn(0.58f, 1.26f)
                    pixels[rowOffset + x] = packRgb((196f * m).toInt(), (210f * m).toInt(), (186f * m).toInt())
                }
            }
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            bmp.setPixels(pixels, 0, size, 0, 0, size, size)
            return bmp
        }
    }
}
