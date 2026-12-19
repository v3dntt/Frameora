package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ai.NormalizedRect
import com.example.engine.TrackingResult
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LevelGreen
import com.example.ui.theme.PureBlack
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Renders the Shoot Framed-inspired AI recommended target rectangle over the real live preview,
 * plus the subtle darkened outer crop mask, real-time tracked subject dot, and directional arrow.
 */
@Composable
fun AiCompositionOverlay(
    targetFrame: NormalizedRect,
    trackingResult: TrackingResult?,
    modifier: Modifier = Modifier
) {
    val isPerfect = trackingResult?.isPerfectFraming == true
    val matchPct = trackingResult?.matchPercent ?: 0

    val frameColor by animateColorAsState(
        targetValue = when {
            isPerfect -> LevelGreen
            matchPct >= 62 -> AmberAccent
            else -> IvoryText
        },
        label = "ai_frame_color"
    )

    val animLeft by animateFloatAsState(targetFrame.left, spring(stiffness = 220f), label = "l")
    val animTop by animateFloatAsState(targetFrame.top, spring(stiffness = 220f), label = "t")
    val animRight by animateFloatAsState(targetFrame.right, spring(stiffness = 220f), label = "r")
    val animBottom by animateFloatAsState(targetFrame.bottom, spring(stiffness = 220f), label = "b")

    Canvas(modifier = modifier.fillMaxSize()) {
        val rect = Rect(
            left = animLeft * size.width,
            top = animTop * size.height,
            right = animRight * size.width,
            bottom = animBottom * size.height
        )

        // Subtle dark scrim outside the recommended target composition rectangle
        val scrim = PureBlack.copy(alpha = 0.34f)
        drawRect(scrim, Offset.Zero, Size(size.width, rect.top))
        drawRect(scrim, Offset(0f, rect.bottom), Size(size.width, size.height - rect.bottom))
        drawRect(scrim, Offset(0f, rect.top), Size(rect.left, rect.height))
        drawRect(scrim, Offset(rect.right, rect.top), Size(size.width - rect.right, rect.height))

        // Crisp subtle dashed inner border + subtle thirds lines inside target rectangle
        val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
        drawRoundRect(
            color = frameColor.copy(alpha = 0.45f),
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx(), pathEffect = dash)
        )

        val innerThirdW = rect.width / 3f
        val innerThirdH = rect.height / 3f
        val subtleLine = frameColor.copy(alpha = 0.18f)
        val thin = 0.9.dp.toPx()
        drawLine(subtleLine, Offset(rect.left + innerThirdW, rect.top), Offset(rect.left + innerThirdW, rect.bottom), thin)
        drawLine(subtleLine, Offset(rect.left + innerThirdW * 2f, rect.top), Offset(rect.left + innerThirdW * 2f, rect.bottom), thin)
        drawLine(subtleLine, Offset(rect.left, rect.top + innerThirdH), Offset(rect.right, rect.top + innerThirdH), thin)
        drawLine(subtleLine, Offset(rect.left, rect.top + innerThirdH * 2f), Offset(rect.right, rect.top + innerThirdH * 2f), thin)

        // Bold crisp corner brackets making the target rectangle unmistakably visible
        val bracketLen = 28.dp.toPx().coerceAtMost(rect.minDimension * 0.35f)
        val strokeW = if (isPerfect) 3.4.dp.toPx() else 2.8.dp.toPx()
        drawCornerBrackets(rect, bracketLen, frameColor, strokeW)

        // Target center crosshair dot
        val targetCenter = rect.center
        drawCircle(
            color = frameColor.copy(alpha = 0.8f),
            radius = 5.dp.toPx(),
            center = targetCenter,
            style = Stroke(width = 1.6.dp.toPx())
        )

        // Live tracked subject indicator & directional vector arrow
        trackingResult?.let { result ->
            if (result.confidence >= 0.24f) {
                val subjCenter = Offset(
                    result.trackedBox.centerX * size.width,
                    result.trackedBox.centerY * size.height
                )
                val dist = hypot(targetCenter.x - subjCenter.x, targetCenter.y - subjCenter.y)
                drawCircle(
                    color = frameColor.copy(alpha = 0.25f),
                    radius = 12.dp.toPx(),
                    center = subjCenter
                )
                drawCircle(
                    color = if (isPerfect) LevelGreen else AmberAccent,
                    radius = 4.5.dp.toPx(),
                    center = subjCenter
                )

                if (dist > 22.dp.toPx() && !isPerfect) {
                    val angle = atan2(targetCenter.y - subjCenter.y, targetCenter.x - subjCenter.x)
                    val endX = targetCenter.x - cos(angle) * 14.dp.toPx()
                    val endY = targetCenter.y - sin(angle) * 14.dp.toPx()
                    val startX = subjCenter.x + cos(angle) * 10.dp.toPx()
                    val startY = subjCenter.y + sin(angle) * 10.dp.toPx()
                    drawLine(
                        color = frameColor.copy(alpha = 0.88f),
                        start = Offset(startX, startY),
                        end = Offset(endX, endY),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    // Arrowhead
                    val headLen = 9.dp.toPx()
                    val path = Path().apply {
                        moveTo(endX, endY)
                        lineTo(endX - headLen * cos(angle - 0.55f), endY - headLen * sin(angle - 0.55f))
                        moveTo(endX, endY)
                        lineTo(endX - headLen * cos(angle + 0.55f), endY - headLen * sin(angle + 0.55f))
                    }
                    drawPath(path, frameColor.copy(alpha = 0.92f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }
    }
}

private fun DrawScope.drawCornerBrackets(
    rect: Rect,
    len: Float,
    color: Color,
    strokeW: Float
) {
    // Top-left
    drawLine(color, rect.topLeft, rect.topLeft + Offset(len, 0f), strokeW, cap = StrokeCap.Round)
    drawLine(color, rect.topLeft, rect.topLeft + Offset(0f, len), strokeW, cap = StrokeCap.Round)
    // Top-right
    drawLine(color, rect.topRight, rect.topRight + Offset(-len, 0f), strokeW, cap = StrokeCap.Round)
    drawLine(color, rect.topRight, rect.topRight + Offset(0f, len), strokeW, cap = StrokeCap.Round)
    // Bottom-left
    drawLine(color, rect.bottomLeft, rect.bottomLeft + Offset(len, 0f), strokeW, cap = StrokeCap.Round)
    drawLine(color, rect.bottomLeft, rect.bottomLeft + Offset(0f, -len), strokeW, cap = StrokeCap.Round)
    // Bottom-right
    drawLine(color, rect.bottomRight, rect.bottomRight + Offset(-len, 0f), strokeW, cap = StrokeCap.Round)
    drawLine(color, rect.bottomRight, rect.bottomRight + Offset(0f, -len), strokeW, cap = StrokeCap.Round)
}
