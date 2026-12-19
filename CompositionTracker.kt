package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import androidx.camera.core.ImageProxy
import com.example.ai.AiSceneRecommendation
import com.example.ai.NormalizedRect
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Dual-channel compact visual map: normalized luminance + Sobel edge magnitude.
 * Far more reliable than pure grayscale across mountains, foliage, architecture, and exposure shifts.
 */
class VisualGrid(
    val width: Int,
    val height: Int,
    val luma: FloatArray,
    val edges: FloatArray
)

/**
 * Visual template extracted from both the detected subject box AND the recommended target crop.
 */
class SubjectTemplate(
    val width: Int,
    val height: Int,
    val lumaPatch: FloatArray,
    val edgePatch: FloatArray,
    val initialBox: NormalizedRect,
    val primarySubject: String
)

data class TrackingResult(
    val trackedBox: NormalizedRect,
    val targetFrame: NormalizedRect,
    val matchPercent: Int,
    val confidence: Float,
    val visualSimilarity: Float,
    val guidance: String,
    val isPerfectFraming: Boolean,
    val deltaX: Float,
    val deltaY: Float
)

/**
 * Genuine lightweight on-device computer vision tracker & composition matcher.
 * Combines:
 *  - Multi-scale dual-channel (Luminance + Sobel Edge Structure) NCC subject tracking
 *  - Direct visual similarity comparison inside the recommended target frame
 *  - Relative scale check (zoom / distance coaching)
 *  - Real hardware accelerometer horizon alignment
 */
class CompositionTracker {

    private var subjectTemplate: SubjectTemplate? = null
    private var targetCropTemplate: SubjectTemplate? = null
    private var activeRecommendation: AiSceneRecommendation? = null
    private var lastTrackedCenter: Pair<Float, Float>? = null
    private var smoothedMatch = 0f
    private var smoothedBox: NormalizedRect? = null

    val hasActiveTarget: Boolean get() = activeRecommendation != null

    fun setTarget(referenceBitmap: Bitmap, recommendation: AiSceneRecommendation) {
        val grid = buildGridFromBitmap(referenceBitmap, GRID_W, GRID_H)
        subjectTemplate = extractTemplateFromGrid(
            grid = grid,
            box = recommendation.detectedSubjectBox,
            subjectLabel = recommendation.primarySubject
        )
        targetCropTemplate = extractTemplateFromGrid(
            grid = grid,
            box = recommendation.targetFrame,
            subjectLabel = "Target"
        )
        activeRecommendation = recommendation
        lastTrackedCenter = recommendation.detectedSubjectBox.centerX to recommendation.detectedSubjectBox.centerY
        smoothedBox = recommendation.detectedSubjectBox
        smoothedMatch = 0f
    }

    fun clearTarget() {
        subjectTemplate = null
        targetCropTemplate = null
        activeRecommendation = null
        lastTrackedCenter = null
        smoothedBox = null
        smoothedMatch = 0f
    }

    fun trackFrame(
        image: ImageProxy,
        isFrontCamera: Boolean,
        currentZoom: Float,
        maxZoom: Float,
        horizonRollDegrees: Float
    ): TrackingResult? {
        val subjTmpl = subjectTemplate ?: return null
        val targetTmpl = targetCropTemplate
        val rec = activeRecommendation ?: return null

        val grid = buildUprightGridFromImageProxy(image, isFrontCamera, GRID_W, GRID_H) ?: return null
        val match = matchTemplateInGrid(
            grid = grid,
            template = subjTmpl,
            priorCenter = lastTrackedCenter
        )

        lastTrackedCenter = match.box.centerX to match.box.centerY

        // Measure genuine visual similarity between live target region & original recommended crop
        val liveTargetSimilarity = if (targetTmpl != null) {
            val tx = (rec.targetFrame.left * grid.width).roundToInt().coerceIn(0, grid.width - targetTmpl.width)
            val ty = (rec.targetFrame.top * grid.height).roundToInt().coerceIn(0, grid.height - targetTmpl.height)
            val tw = (rec.targetFrame.width * grid.width).roundToInt().coerceIn(5, grid.width - tx)
            val th = (rec.targetFrame.height * grid.height).roundToInt().coerceIn(5, grid.height - ty)
            val rawSim = computeDualNcc(grid, targetTmpl, tx, ty, tw, th)
            ((rawSim + 0.15f) / 0.95f).coerceIn(0f, 1f)
        } else {
            match.confidence
        }

        val prev = smoothedBox ?: match.box
        val alpha = if (match.confidence > 0.32f) 0.36f else 0.16f
        val smoothBox = NormalizedRect(
            left = prev.left + (match.box.left - prev.left) * alpha,
            top = prev.top + (match.box.top - prev.top) * alpha,
            right = prev.right + (match.box.right - prev.right) * alpha,
            bottom = prev.bottom + (match.box.bottom - prev.bottom) * alpha
        ).clamped(minSize = 0.08f)
        smoothedBox = smoothBox

        val evaluated = evaluateTrackingMatch(
            trackedBox = smoothBox,
            targetFrame = rec.targetFrame,
            confidence = match.confidence,
            visualSimilarity = liveTargetSimilarity,
            currentZoom = currentZoom,
            recommendedZoom = rec.recommendedZoom.coerceAtMost(maxZoom.coerceAtLeast(1f)),
            horizonRollDegrees = horizonRollDegrees,
            subjectLabel = rec.primarySubject
        )

        smoothedMatch = if (smoothedMatch == 0f) {
            evaluated.matchPercent.toFloat()
        } else {
            smoothedMatch * 0.70f + evaluated.matchPercent * 0.30f
        }
        val finalPct = smoothedMatch.roundToInt().coerceIn(0, 100)
        val perfect = finalPct >= 82 && evaluated.confidence >= 0.36f
        return evaluated.copy(
            matchPercent = finalPct,
            isPerfectFraming = perfect,
            guidance = if (perfect) "PERFECT FRAME. READY TO CAPTURE." else evaluated.guidance
        )
    }

    data class TemplateMatch(
        val box: NormalizedRect,
        val confidence: Float
    )

    companion object {
        const val GRID_W = 48
        const val GRID_H = 64

        fun buildGridFromBitmap(bitmap: Bitmap, targetW: Int, targetH: Int): VisualGrid {
            val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
            val pixels = IntArray(targetW * targetH)
            scaled.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
            if (scaled !== bitmap) scaled.recycle()

            val luma = FloatArray(targetW * targetH) { i ->
                val c = pixels[i]
                (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f
            }
            return VisualGrid(targetW, targetH, luma, computeSobelEdges(luma, targetW, targetH))
        }

        private fun buildUprightGridFromImageProxy(
            image: ImageProxy,
            isFrontCamera: Boolean,
            targetW: Int,
            targetH: Int
        ): VisualGrid? {
            val yPlane = image.planes.firstOrNull() ?: return null
            val buffer = yPlane.buffer
            val limit = buffer.limit()
            val rowStride = yPlane.rowStride
            val pixelStride = yPlane.pixelStride
            val srcW = image.width
            val srcH = image.height
            if (srcW <= 0 || srcH <= 0) return null

            val rotation = image.imageInfo.rotationDegrees
            val luma = FloatArray(targetW * targetH)

            for (gy in 0 until targetH) {
                val ny = (gy + 0.5f) / targetH
                for (gx in 0 until targetW) {
                    var nx = (gx + 0.5f) / targetW
                    if (isFrontCamera) nx = 1f - nx

                    val (sxNorm, syNorm) = when (rotation) {
                        90 -> ny to (1f - nx)
                        180 -> (1f - nx) to (1f - ny)
                        270 -> (1f - ny) to nx
                        else -> nx to ny
                    }
                    val sx = (sxNorm * (srcW - 1)).roundToInt().coerceIn(0, srcW - 1)
                    val sy = (syNorm * (srcH - 1)).roundToInt().coerceIn(0, srcH - 1)
                    val idx = sy * rowStride + sx * pixelStride
                    luma[gy * targetW + gx] = if (idx in 0 until limit) {
                        (buffer.get(idx).toInt() and 0xFF) / 255f
                    } else 0f
                }
            }
            return VisualGrid(targetW, targetH, luma, computeSobelEdges(luma, targetW, targetH))
        }

        private fun computeSobelEdges(luma: FloatArray, w: Int, h: Int): FloatArray {
            val raw = FloatArray(w * h)
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val gx = -luma[row - w + x - 1] + luma[row - w + x + 1] -
                        2f * luma[row + x - 1] + 2f * luma[row + x + 1] -
                        luma[row + w + x - 1] + luma[row + w + x + 1]
                    val gy = -luma[row - w + x - 1] - 2f * luma[row - w + x] - luma[row - w + x + 1] +
                        luma[row + w + x - 1] + 2f * luma[row + w + x] + luma[row + w + x + 1]
                    raw[row + x] = hypot(gx, gy).coerceIn(0f, 4f) / 4f
                }
            }
            // Light 3x3 box blur widens crisp 1px edges so sub-pixel camera jitter & 2px coarse steps correlate reliably
            val smoothed = FloatArray(w * h)
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    var sum = 0f
                    sum += raw[row - w + x - 1] + raw[row - w + x] + raw[row - w + x + 1]
                    sum += raw[row + x - 1] + 2f * raw[row + x] + raw[row + x + 1]
                    sum += raw[row + w + x - 1] + raw[row + w + x] + raw[row + w + x + 1]
                    smoothed[row + x] = sum / 10f
                }
            }
            return smoothed
        }

        fun extractTemplateFromGrid(
            grid: VisualGrid,
            box: NormalizedRect,
            subjectLabel: String
        ): SubjectTemplate {
            val x0 = (box.left * grid.width).roundToInt().coerceIn(0, grid.width - 6)
            val y0 = (box.top * grid.height).roundToInt().coerceIn(0, grid.height - 6)
            val x1 = (box.right * grid.width).roundToInt().coerceIn(x0 + 5, grid.width)
            val y1 = (box.bottom * grid.height).roundToInt().coerceIn(y0 + 5, grid.height)

            val tw = (x1 - x0).coerceIn(6, 18)
            val th = (y1 - y0).coerceIn(6, 22)
            val lumaPatch = FloatArray(tw * th)
            val edgePatch = FloatArray(tw * th)

            for (py in 0 until th) {
                val sy = y0 + (py * (y1 - y0 - 1)) / max(1, th - 1)
                for (px in 0 until tw) {
                    val sx = x0 + (px * (x1 - x0 - 1)) / max(1, tw - 1)
                    val idx = sy * grid.width + sx
                    lumaPatch[py * tw + px] = grid.luma[idx]
                    edgePatch[py * tw + px] = grid.edges[idx]
                }
            }

            normalizeInPlace(lumaPatch)
            normalizeInPlace(edgePatch)

            return SubjectTemplate(
                width = tw,
                height = th,
                lumaPatch = lumaPatch,
                edgePatch = edgePatch,
                initialBox = box,
                primarySubject = subjectLabel
            )
        }

        private fun normalizeInPlace(arr: FloatArray) {
            var sum = 0f
            for (v in arr) sum += v
            val mean = sum / arr.size
            var variance = 0f
            for (i in arr.indices) {
                val d = arr[i] - mean
                arr[i] = d
                variance += d * d
            }
            val std = sqrt(variance / arr.size).coerceAtLeast(0.04f)
            for (i in arr.indices) arr[i] /= std
        }

        fun matchTemplateInGrid(
            grid: VisualGrid,
            template: SubjectTemplate,
            priorCenter: Pair<Float, Float>? = null
        ): TemplateMatch {
            val scales = floatArrayOf(0.84f, 1.0f, 1.18f)
            var bestScore = -1f
            var bestX = 0
            var bestY = 0
            var bestWinW = template.width
            var bestWinH = template.height
            var bestBox = template.initialBox

            fun evalCandidate(x: Int, y: Int, winW: Int, winH: Int): Float {
                val ncc = computeDualNcc(grid, template, x, y, winW, winH)
                val cx = (x + winW * 0.5f) / grid.width
                val cy = (y + winH * 0.5f) / grid.height
                val continuityBonus = if (priorCenter != null) {
                    val d = hypot(cx - priorCenter.first, cy - priorCenter.second)
                    (0.07f - d * 0.11f).coerceAtLeast(0f)
                } else 0f
                return ncc + continuityBonus
            }

            // Coarse 2px stride scan across scales
            for (scale in scales) {
                val winW = (template.width * scale).roundToInt().coerceIn(5, grid.width - 2)
                val winH = (template.height * scale).roundToInt().coerceIn(5, grid.height - 2)
                val maxX = grid.width - winW
                val maxY = grid.height - winH

                var y = 0
                while (y <= maxY) {
                    var x = 0
                    while (x <= maxX) {
                        val score = evalCandidate(x, y, winW, winH)
                        if (score > bestScore) {
                            bestScore = score
                            bestX = x
                            bestY = y
                            bestWinW = winW
                            bestWinH = winH
                        }
                        x += 2
                    }
                    y += 2
                }
            }

            // Fine 1px refinement around the coarse peak so edges lock accurately
            val maxFineX = grid.width - bestWinW
            val maxFineY = grid.height - bestWinH
            for (y in max(0, bestY - 2)..min(maxFineY, bestY + 2)) {
                for (x in max(0, bestX - 2)..min(maxFineX, bestX + 2)) {
                    val score = evalCandidate(x, y, bestWinW, bestWinH)
                    if (score > bestScore) {
                        bestScore = score
                        bestX = x
                        bestY = y
                    }
                }
            }

            bestBox = NormalizedRect(
                left = bestX.toFloat() / grid.width,
                top = bestY.toFloat() / grid.height,
                right = (bestX + bestWinW).toFloat() / grid.width,
                bottom = (bestY + bestWinH).toFloat() / grid.height
            )

            val confidence = ((bestScore + 0.10f) / 1.0f).coerceIn(0f, 1f)
            return TemplateMatch(bestBox, confidence)
        }

        private fun computeDualNcc(
            grid: VisualGrid,
            template: SubjectTemplate,
            ox: Int,
            oy: Int,
            winW: Int,
            winH: Int
        ): Float {
            val tw = template.width
            val th = template.height
            var lSum = 0f
            var lSq = 0f
            var lDot = 0f
            var eSum = 0f
            var eSq = 0f
            var eDot = 0f
            var n = 0f

            var py = 0
            while (py < th) {
                val gy = oy + (py * (winH - 1)) / max(1, th - 1)
                val gRow = gy * grid.width
                val tRow = py * tw
                var px = 0
                while (px < tw) {
                    val gx = ox + (px * (winW - 1)) / max(1, tw - 1)
                    val gv = grid.luma[gRow + gx]
                    val ev = grid.edges[gRow + gx]
                    lSum += gv
                    lSq += gv * gv
                    lDot += gv * template.lumaPatch[tRow + px]
                    eSum += ev
                    eSq += ev * ev
                    eDot += ev * template.edgePatch[tRow + px]
                    n += 1f
                    px += 2
                }
                py += 2
            }

            if (n < 4f) return -1f
            val lMean = lSum / n
            val lStd = sqrt((lSq / n - lMean * lMean).coerceAtLeast(0f))
            val lNcc = if (lStd < 0.02f) -0.4f else (lDot / (n * lStd)).coerceIn(-1f, 1f)

            val eMean = eSum / n
            val eStd = sqrt((eSq / n - eMean * eMean).coerceAtLeast(0f))
            val eNcc = if (eStd < 0.015f) lNcc else (eDot / (n * eStd)).coerceIn(-1f, 1f)

            // 60% structural edge matching + 40% luminance tone matching
            return eNcc * 0.60f + lNcc * 0.40f
        }

        fun evaluateTrackingMatch(
            trackedBox: NormalizedRect,
            targetFrame: NormalizedRect,
            confidence: Float,
            visualSimilarity: Float,
            currentZoom: Float,
            recommendedZoom: Float,
            horizonRollDegrees: Float,
            subjectLabel: String
        ): TrackingResult {
            val dx = targetFrame.centerX - trackedBox.centerX
            val dy = targetFrame.centerY - trackedBox.centerY
            val centerDist = hypot(dx, dy)

            val centerScore = (1f - centerDist / 0.45f).coerceIn(0f, 1f)

            val interL = max(trackedBox.left, targetFrame.left)
            val interT = max(trackedBox.top, targetFrame.top)
            val interR = min(trackedBox.right, targetFrame.right)
            val interB = min(trackedBox.bottom, targetFrame.bottom)
            val interArea = (interR - interL).coerceAtLeast(0f) * (interB - interT).coerceAtLeast(0f)
            val subjArea = (trackedBox.width * trackedBox.height).coerceAtLeast(0.01f)
            val containmentScore = (interArea / subjArea).coerceIn(0f, 1f)

            // Area ratio detects whether the subject appears too close or too distant relative to target frame
            val targetArea = (targetFrame.width * targetFrame.height).coerceAtLeast(0.05f)
            val fillRatio = subjArea / targetArea

            val zoomDelta = recommendedZoom - currentZoom
            val zoomScore = (1f - abs(zoomDelta) / 1.1f).coerceIn(0f, 1f)
            val horizonScore = (1f - abs(horizonRollDegrees) / 9f).coerceIn(0f, 1f)

            val visualScore = (containmentScore * 0.55f + visualSimilarity * 0.45f).coerceIn(0f, 1f)
            val overflowPenalty = ((fillRatio - 1.15f) / 1.5f).coerceIn(0f, 0.45f)
            val combined = (centerScore * 0.34f + visualScore * 0.28f + zoomScore * 0.22f + horizonScore * 0.16f - overflowPenalty).coerceAtLeast(0f)
            val confidenceGate = (confidence / 0.52f).coerceIn(0.22f, 1f)
            val pct = (combined * confidenceGate * 100f).roundToInt().coerceIn(0, 100)

            val isTooClose = fillRatio > 1.25f
            val isPerfect = pct >= 82 && confidence >= 0.36f && !isTooClose
            val guidance = when {
                isPerfect -> "PERFECT FRAME. READY TO CAPTURE."
                confidence < 0.25f -> "Point back toward $subjectLabel."
                abs(horizonRollDegrees) > 4.0f -> "Straighten the horizon."
                zoomDelta > 0.28f -> "Zoom in."
                zoomDelta < -0.32f -> "Zoom out."
                isTooClose -> "Move farther from the subject."
                abs(dx) > 0.08f -> if (dx > 0f) "Move slightly to the left." else "Move slightly to the right."
                abs(dy) > 0.08f -> if (dy > 0f) "Tilt upward." else "Tilt downward."
                pct >= 66 -> "Adjust your framing slightly."
                else -> "Align $subjectLabel inside the frame."
            }

            return TrackingResult(
                trackedBox = trackedBox,
                targetFrame = targetFrame,
                matchPercent = pct,
                confidence = confidence,
                visualSimilarity = visualSimilarity,
                guidance = guidance,
                isPerfectFraming = isPerfect,
                deltaX = dx,
                deltaY = dy
            )
        }
    }
}
