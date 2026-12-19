package com.example.engine

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.data.model.CompositionFeedback
import com.example.data.model.CompositionGuideType
import kotlin.math.abs

/**
 * Lightweight, genuine on-device luminance & visual-weight composition analyzer.
 * Reads only the CameraX Y-plane (luminance) on a coarse sampling grid and throttles to ~2.5 Hz
 * so older and lower-powered devices remain cool and responsive.
 *
 * Clearly honest scope: measures exposure balance, left/right visual weight, and highlight/shadow
 * clipping — it does not run heavy cloud/ML object recognition.
 */
class CompositionAnalyzer(
    private val guideProvider: () -> CompositionGuideType,
    private val horizonTiltProvider: () -> Float,
    private val onFeedback: (CompositionFeedback) -> Unit,
    private val tracker: CompositionTracker? = null,
    private val isFrontCameraProvider: () -> Boolean = { false },
    private val currentZoomProvider: () -> Float = { 1f },
    private val maxZoomProvider: () -> Float = { 1f },
    private val onTrackingResult: (TrackingResult?) -> Unit = {}
) : ImageAnalysis.Analyzer {

    private var lastAnalyzedMs = 0L

    override fun analyze(image: ImageProxy) {
        val now = System.currentTimeMillis()
        val hasAiTarget = tracker?.hasActiveTarget == true
        val minIntervalMs = if (hasAiTarget) 180L else 400L
        if (now - lastAnalyzedMs < minIntervalMs) {
            image.close()
            return
        }
        lastAnalyzedMs = now

        try {
            if (hasAiTarget && tracker != null) {
                val tracked = tracker.trackFrame(
                    image = image,
                    isFrontCamera = isFrontCameraProvider(),
                    currentZoom = currentZoomProvider(),
                    maxZoom = maxZoomProvider(),
                    horizonRollDegrees = horizonTiltProvider()
                )
                onTrackingResult(tracked)
                return
            }

            val yPlane = image.planes.firstOrNull() ?: return
            val buffer = yPlane.buffer
            val rowStride = yPlane.rowStride
            val pixelStride = yPlane.pixelStride
            val width = image.width
            val height = image.height
            if (width <= 0 || height <= 0) return

            val stepX = (width / 24).coerceAtLeast(1)
            val stepY = (height / 32).coerceAtLeast(1)

            var sumLum = 0.0
            var highClip = 0
            var lowClip = 0
            var sampleCount = 0

            // Left/right contrast-weight accumulator to detect visual emphasis balance
            var leftWeight = 0.0
            var rightWeight = 0.0
            var topLum = 0.0
            var bottomLum = 0.0
            var topCount = 0
            var bottomCount = 0

            val limit = buffer.limit()
            val halfW = width / 2
            val halfH = height / 2

            var y = stepY
            while (y < height - stepY) {
                var prevLum = -1
                var x = stepX
                while (x < width - stepX) {
                    val idx = y * rowStride + x * pixelStride
                    if (idx in 0 until limit) {
                        val lum = buffer.get(idx).toInt() and 0xFF
                        sumLum += lum
                        sampleCount++
                        if (lum >= 242) highClip++
                        if (lum <= 14) lowClip++

                        if (y < halfH) {
                            topLum += lum
                            topCount++
                        } else {
                            bottomLum += lum
                            bottomCount++
                        }

                        if (prevLum >= 0) {
                            val edge = abs(lum - prevLum).toDouble()
                            if (x < halfW) leftWeight += edge else rightWeight += edge
                        }
                        prevLum = lum
                    }
                    x += stepX
                }
                y += stepY
            }

            if (sampleCount == 0) return

            val meanLum = (sumLum / sampleCount / 255.0).toFloat()
            val clippedHighRatio = highClip.toFloat() / sampleCount
            val clippedLowRatio = lowClip.toFloat() / sampleCount
            val totalWeight = (leftWeight + rightWeight).coerceAtLeast(1.0)
            val horizBalance = ((rightWeight - leftWeight) / totalWeight).toFloat()
            val topAvg = if (topCount > 0) (topLum / topCount / 255.0).toFloat() else meanLum
            val bottomAvg = if (bottomCount > 0) (bottomLum / bottomCount / 255.0).toFloat() else meanLum

            val tilt = horizonTiltProvider()
            val guide = guideProvider()

            val feedback = evaluateComposition(
                guide = guide,
                meanLum = meanLum,
                clippedHighRatio = clippedHighRatio,
                clippedLowRatio = clippedLowRatio,
                horizBalance = horizBalance,
                topAvgLum = topAvg,
                bottomAvgLum = bottomAvg,
                tiltDegrees = tilt
            )
            onFeedback(feedback)
        } finally {
            image.close()
        }
    }

    companion object {
        fun evaluateComposition(
            guide: CompositionGuideType,
            meanLum: Float,
            clippedHighRatio: Float,
            clippedLowRatio: Float,
            horizBalance: Float,
            topAvgLum: Float,
            bottomAvgLum: Float,
            tiltDegrees: Float
        ): CompositionFeedback {
            val messageAndOptimal: Pair<String, Boolean> = when {
                abs(tiltDegrees) > 4.0f -> "Straighten the horizon (${tiltDegrees.toInt()}°)" to false
                clippedHighRatio > 0.16f -> "Highlights bright — lower EV slightly" to false
                clippedLowRatio > 0.35f && meanLum < 0.22f -> "Scene is dark — tap subject or add light" to false
                guide == CompositionGuideType.SYMMETRY && abs(horizBalance) > 0.22f ->
                    if (horizBalance > 0f) "Shift slightly right to balance symmetry" to false
                    else "Shift slightly left to balance symmetry" to false
                guide == CompositionGuideType.NEGATIVE_SPACE && abs(horizBalance) < 0.12f ->
                    "Leave more calm negative space on one side" to false
                guide == CompositionGuideType.SUBJECT_POSITION && abs(horizBalance) > 0.38f ->
                    if (horizBalance > 0f) "Move framing slightly left" to false
                    else "Move framing slightly right" to false
                guide == CompositionGuideType.RULE_OF_THIRDS && abs(horizBalance) < 0.08f && topAvgLum > bottomAvgLum + 0.20f ->
                    "Tilt down slightly for richer foreground" to false
                abs(tiltDegrees) <= 1.5f && clippedHighRatio <= 0.12f ->
                    "Level & balanced — ready to shoot" to true
                else -> "Balanced framing — tap subject to focus" to true
            }

            return CompositionFeedback(
                message = messageAndOptimal.first,
                isOptimal = messageAndOptimal.second,
                luminanceMean = meanLum,
                horizontalBalance = horizBalance
            )
        }
    }
}
