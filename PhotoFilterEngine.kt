package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.example.data.model.PhotoAdjustmentValues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Lightweight offline filter processor optimized for older and lower-powered Android hardware.
 * Runs color matrix transforms first via hardware/Skia-accelerated Canvas, then only performs
 * pixel-level passes when highlights, shadows, sharpness, or grain are non-zero.
 */
object PhotoFilterEngine {

    fun buildColorMatrix(adj: PhotoAdjustmentValues): ColorMatrix {
        // Exposure acts as multiplicative EV gain; brightness adds a gentle offset.
        val exposureScale = 2f.pow(adj.exposure * 0.9f)
        val contrastScale = 1f + adj.contrast * 0.65f
        val fadeLift = adj.fade.coerceIn(0f, 1f) * 38f
        val brightnessOffset = adj.brightness * 55f
        val finalScale = exposureScale * contrastScale * (1f - adj.fade.coerceIn(0f, 1f) * 0.16f)
        val pivotShift = 128f * (1f - contrastScale) + brightnessOffset + fadeLift

        // Warmth/temperature (R vs B) and tint (G vs R/B)
        val temp = adj.temperature * 0.18f
        val tint = adj.tint * 0.14f
        val rGain = (1f + temp + tint * 0.45f).coerceIn(0.6f, 1.45f)
        val gGain = (1f - tint * 0.70f).coerceIn(0.6f, 1.45f)
        val bGain = (1f - temp + tint * 0.45f).coerceIn(0.6f, 1.45f)

        val toneMatrix = ColorMatrix(
            floatArrayOf(
                finalScale * rGain, 0f, 0f, 0f, pivotShift,
                0f, finalScale * gGain, 0f, 0f, pivotShift,
                0f, 0f, finalScale * bGain, 0f, pivotShift,
                0f, 0f, 0f, 1f, 0f
            )
        )

        val satMatrix = ColorMatrix().apply {
            setSaturation((1f + adj.saturation).coerceIn(0f, 2f))
        }
        toneMatrix.postConcat(satMatrix)
        return toneMatrix
    }

    fun applyFilterSync(
        source: Bitmap,
        adjustments: PhotoAdjustmentValues,
        applyExpensivePixelEffects: Boolean = true
    ): Bitmap {
        val w = source.width
        val h = source.height
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildColorMatrix(adjustments))
        }
        canvas.drawBitmap(source, 0f, 0f, paint)

        val needsToneCurve = abs(adjustments.highlights) > 0.01f || abs(adjustments.shadows) > 0.01f
        val needsSharpness = applyExpensivePixelEffects && adjustments.sharpness > 0.01f
        val needsGrain = applyExpensivePixelEffects && adjustments.grain > 0.01f

        if (needsToneCurve || needsSharpness || needsGrain) {
            applyPixelPasses(
                bitmap = result,
                highlights = adjustments.highlights,
                shadows = adjustments.shadows,
                sharpness = if (applyExpensivePixelEffects) adjustments.sharpness else 0f,
                grain = if (applyExpensivePixelEffects) adjustments.grain else 0f
            )
        }

        if (adjustments.vignette > 0.01f) {
            drawVignette(canvas, w, h, adjustments.vignette.coerceIn(0f, 1f))
        }

        return result
    }

    suspend fun applyFilter(
        source: Bitmap,
        adjustments: PhotoAdjustmentValues,
        applyExpensivePixelEffects: Boolean = true
    ): Bitmap = withContext(Dispatchers.Default) {
        if (adjustments.isNeutral()) {
            return@withContext source.copy(Bitmap.Config.ARGB_8888, false)
        }
        applyFilterSync(source, adjustments, applyExpensivePixelEffects)
    }

    private fun drawVignette(canvas: Canvas, width: Int, height: Int, strength: Float) {
        val cx = width * 0.5f
        val cy = height * 0.5f
        val radius = max(width, height) * 0.72f
        val edgeAlpha = (strength * 185f).roundToInt().coerceIn(0, 220)
        val midAlpha = (edgeAlpha * 0.22f).roundToInt()
        val shader = RadialGradient(
            cx,
            cy,
            radius,
            intArrayOf(
                Color.argb(0, 0, 0, 0),
                Color.argb(midAlpha, 0, 0, 0),
                Color.argb(edgeAlpha, 0, 0, 0)
            ),
            floatArrayOf(0.45f, 0.75f, 1.0f),
            Shader.TileMode.CLAMP
        )
        val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vPaint)
    }

    /**
     * Memory-conscious row/chunk pixel processor avoiding full-frame float arrays.
     */
    private fun applyPixelPasses(
        bitmap: Bitmap,
        highlights: Float,
        shadows: Float,
        sharpness: Float,
        grain: Float
    ) {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 2 || h <= 2) return

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val needCurve = abs(highlights) > 0.01f || abs(shadows) > 0.01f
        val lut = if (needCurve) buildToneCurveLut(highlights, shadows) else null

        if (sharpness > 0.01f) {
            val amount = sharpness.coerceIn(0f, 1f) * 0.65f
            val copy = pixels.copyOf()
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    val c = copy[idx]
                    val cr = (c shr 16) and 0xFF
                    val cg = (c shr 8) and 0xFF
                    val cb = c and 0xFF

                    val n1 = copy[idx - 1]
                    val n2 = copy[idx + 1]
                    val n3 = copy[idx - w]
                    val n4 = copy[idx + w]

                    val avgR = (((n1 shr 16) and 0xFF) + ((n2 shr 16) and 0xFF) +
                        ((n3 shr 16) and 0xFF) + ((n4 shr 16) and 0xFF)) shr 2
                    val avgG = (((n1 shr 8) and 0xFF) + ((n2 shr 8) and 0xFF) +
                        ((n3 shr 8) and 0xFF) + ((n4 shr 8) and 0xFF)) shr 2
                    val avgB = ((n1 and 0xFF) + (n2 and 0xFF) + (n3 and 0xFF) + (n4 and 0xFF)) shr 2

                    val nr = (cr + (cr - avgR) * amount).roundToInt().coerceIn(0, 255)
                    val ng = (cg + (cg - avgG) * amount).roundToInt().coerceIn(0, 255)
                    val nb = (cb + (cb - avgB) * amount).roundToInt().coerceIn(0, 255)
                    pixels[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        }

        if (lut != null || grain > 0.01f) {
            val grainStrength = (grain.coerceIn(0f, 1f) * 34f).roundToInt()
            var seed = 0x5A17C3B1
            for (i in pixels.indices) {
                val c = pixels[i]
                var r = (c shr 16) and 0xFF
                var g = (c shr 8) and 0xFF
                var b = c and 0xFF

                if (lut != null) {
                    r = lut[r]
                    g = lut[g]
                    b = lut[b]
                }

                if (grainStrength > 0) {
                    // Fast xorshift32 luminance film grain (deterministic, zero allocation)
                    seed = seed xor (seed shl 13)
                    seed = seed xor (seed ushr 17)
                    seed = seed xor (seed shl 5)
                    val n = ((seed and 0xFF) - 128) * grainStrength / 128
                    r = (r + n).coerceIn(0, 255)
                    g = (g + n).coerceIn(0, 255)
                    b = (b + n).coerceIn(0, 255)
                }

                pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    /**
     * Builds a smooth 256-entry lookup table lifting/lowering shadows and highlights softly
     * without harsh clipping.
     */
    fun buildToneCurveLut(highlights: Float, shadows: Float): IntArray {
        val lut = IntArray(256)
        for (i in 0..255) {
            val x = i / 255f
            val shadowWeight = (1f - x) * (1f - x) * x * 4f
            val highlightWeight = x * x * (1f - x) * 4f
            val delta = shadows * 0.28f * shadowWeight + highlights * 0.28f * highlightWeight
            val out = ((x + delta) * 255f).roundToInt().coerceIn(0, 255)
            lut[i] = out
        }
        return lut
    }
}
