package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.data.model.CompositionGuideType
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.GuideWhite
import com.example.ui.theme.GuideWhiteSubtle
import com.example.ui.theme.LevelGreen

@Composable
fun CompositionOverlayCanvas(
    guideType: CompositionGuideType,
    showHorizon: Boolean,
    horizonRollDegrees: Float,
    isHorizonLevel: Boolean,
    isHorizonSensorAvailable: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val strokeThin = 1.dp.toPx()
        val strokeAccent = 1.6.dp.toPx()

        when (guideType) {
            CompositionGuideType.NONE -> Unit
            CompositionGuideType.RULE_OF_THIRDS -> drawRuleOfThirds(strokeThin)
            CompositionGuideType.CENTER -> drawCenterAlignment(strokeThin, strokeAccent)
            CompositionGuideType.SYMMETRY -> drawSymmetryGuide(strokeThin, strokeAccent)
            CompositionGuideType.LEADING_LINES -> drawLeadingLines(strokeThin, strokeAccent)
            CompositionGuideType.SUBJECT_POSITION -> drawSubjectGuide(strokeThin, strokeAccent)
            CompositionGuideType.NEGATIVE_SPACE -> drawNegativeSpaceGuide(strokeThin, strokeAccent)
        }

        if (showHorizon && isHorizonSensorAvailable) {
            drawHorizonLevel(
                rollDegrees = horizonRollDegrees,
                isLevel = isHorizonLevel,
                strokePx = strokeAccent
            )
        }
    }
}

private fun DrawScope.drawRuleOfThirds(strokeWidth: Float) {
    val thirdW = size.width / 3f
    val thirdH = size.height / 3f
    val color = GuideWhiteSubtle
    // Vertical lines
    drawLine(color, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth)
    drawLine(color, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), strokeWidth)
    // Horizontal lines
    drawLine(color, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth)
    drawLine(color, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), strokeWidth)

    // Subtle amber power points at the 4 intersections
    val r = 3.dp.toPx()
    listOf(
        Offset(thirdW, thirdH),
        Offset(thirdW * 2f, thirdH),
        Offset(thirdW, thirdH * 2f),
        Offset(thirdW * 2f, thirdH * 2f)
    ).forEach { pt ->
        drawCircle(AmberAccent.copy(alpha = 0.72f), radius = r, center = pt)
    }
}

private fun DrawScope.drawCenterAlignment(strokeWidth: Float, accentWidth: Float) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
    drawLine(GuideWhiteSubtle, Offset(cx, 0f), Offset(cx, size.height), strokeWidth, pathEffect = dash)
    drawLine(GuideWhiteSubtle, Offset(0f, cy), Offset(size.width, cy), strokeWidth, pathEffect = dash)

    // Clean central crosshair
    val arm = 18.dp.toPx()
    drawLine(AmberAccent, Offset(cx - arm, cy), Offset(cx + arm, cy), accentWidth, cap = StrokeCap.Round)
    drawLine(AmberAccent, Offset(cx, cy - arm), Offset(cx, cy + arm), accentWidth, cap = StrokeCap.Round)
    drawCircle(GuideWhite, radius = 34.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = strokeWidth))
}

private fun DrawScope.drawSymmetryGuide(strokeWidth: Float, accentWidth: Float) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    // Strong vertical axis
    drawLine(AmberAccent.copy(alpha = 0.9f), Offset(cx, 0f), Offset(cx, size.height), accentWidth)
    // Secondary balance ticks at 20% and 35% from center
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
    listOf(0.20f, 0.35f).forEach { fraction ->
        val dx = size.width * fraction
        drawLine(GuideWhiteSubtle, Offset(cx - dx, 0f), Offset(cx - dx, size.height), strokeWidth, pathEffect = dash)
        drawLine(GuideWhiteSubtle, Offset(cx + dx, 0f), Offset(cx + dx, size.height), strokeWidth, pathEffect = dash)
    }
    // Horizontal midpoint
    drawLine(GuideWhiteSubtle, Offset(0f, cy), Offset(size.width, cy), strokeWidth, pathEffect = dash)
}

private fun DrawScope.drawLeadingLines(strokeWidth: Float, accentWidth: Float) {
    val vx = size.width * 0.5f
    val vy = size.height * 0.38f
    val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)

    // Converging diagonals from bottom corners and mid edges
    listOf(
        Offset(0f, size.height),
        Offset(size.width, size.height),
        Offset(0f, size.height * 0.72f),
        Offset(size.width, size.height * 0.72f),
        Offset(0f, size.height * 0.14f),
        Offset(size.width, size.height * 0.14f)
    ).forEach { start ->
        drawLine(
            color = GuideWhiteSubtle,
            start = start,
            end = Offset(vx, vy),
            strokeWidth = strokeWidth,
            pathEffect = dash
        )
    }

    // Target vanishing point ring
    drawCircle(
        color = AmberAccent.copy(alpha = 0.9f),
        radius = 12.dp.toPx(),
        center = Offset(vx, vy),
        style = Stroke(width = accentWidth)
    )
    drawCircle(
        color = AmberAccent,
        radius = 2.5.dp.toPx(),
        center = Offset(vx, vy)
    )
}

private fun DrawScope.drawSubjectGuide(strokeWidth: Float, accentWidth: Float) {
    // Frame-safe golden intersection target on lower-left and upper-right balance points
    val targetX = size.width * 0.36f
    val targetY = size.height * 0.52f
    val boxW = size.width * 0.28f
    val boxH = size.height * 0.32f
    val rect = Rect(
        offset = Offset(targetX - boxW / 2f, targetY - boxH / 2f),
        size = Size(boxW, boxH)
    )
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    drawLine(GuideWhiteSubtle, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), strokeWidth, pathEffect = dash)
    drawLine(GuideWhiteSubtle, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), strokeWidth, pathEffect = dash)

    // Rounded bracket corners around ideal subject zone
    val corner = 16.dp.toPx()
    val c = AmberAccent.copy(alpha = 0.9f)
    drawLine(c, rect.topLeft, rect.topLeft + Offset(corner, 0f), accentWidth, cap = StrokeCap.Round)
    drawLine(c, rect.topLeft, rect.topLeft + Offset(0f, corner), accentWidth, cap = StrokeCap.Round)
    drawLine(c, rect.topRight, rect.topRight + Offset(-corner, 0f), accentWidth, cap = StrokeCap.Round)
    drawLine(c, rect.topRight, rect.topRight + Offset(0f, corner), accentWidth, cap = StrokeCap.Round)
    drawLine(c, rect.bottomLeft, rect.bottomLeft + Offset(corner, 0f), accentWidth, cap = StrokeCap.Round)
    drawLine(c, rect.bottomLeft, rect.bottomLeft + Offset(0f, -corner), accentWidth, cap = StrokeCap.Round)
    drawLine(c, rect.bottomRight, rect.bottomRight + Offset(-corner, 0f), accentWidth, cap = StrokeCap.Round)
    drawLine(c, rect.bottomRight, rect.bottomRight + Offset(0f, -corner), accentWidth, cap = StrokeCap.Round)
}

private fun DrawScope.drawNegativeSpaceGuide(strokeWidth: Float, accentWidth: Float) {
    val splitY = size.height * 0.65f
    // Upper 65% calm negative space tint wash
    drawRect(
        color = Color.Black.copy(alpha = 0.08f),
        topLeft = Offset.Zero,
        size = Size(size.width, splitY)
    )
    val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
    drawLine(
        color = AmberAccent.copy(alpha = 0.85f),
        start = Offset(0f, splitY),
        end = Offset(size.width, splitY),
        strokeWidth = accentWidth,
        pathEffect = dash
    )
    // Subject anchor zone in lower third
    val anchorX = size.width * 0.34f
    val anchorY = size.height * 0.77f
    drawCircle(
        color = GuideWhite,
        radius = 18.dp.toPx(),
        center = Offset(anchorX, anchorY),
        style = Stroke(width = strokeWidth)
    )
    drawCircle(
        color = AmberAccent,
        radius = 3.dp.toPx(),
        center = Offset(anchorX, anchorY)
    )
}

private fun DrawScope.drawHorizonLevel(
    rollDegrees: Float,
    isLevel: Boolean,
    strokePx: Float
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val refHalfLen = 58.dp.toPx()
    val gap = 14.dp.toPx()
    val color = if (isLevel) LevelGreen else GuideWhite

    // Fixed reference ticks
    drawLine(color.copy(alpha = 0.6f), Offset(cx - refHalfLen, cy), Offset(cx - refHalfLen + 10.dp.toPx(), cy), strokePx)
    drawLine(color.copy(alpha = 0.6f), Offset(cx + refHalfLen - 10.dp.toPx(), cy), Offset(cx + refHalfLen, cy), strokePx)

    // Rotating live horizon indicator
    rotate(degrees = -rollDegrees.coerceIn(-45f, 45f), pivot = Offset(cx, cy)) {
        drawLine(
            color = color,
            start = Offset(cx - refHalfLen + 14.dp.toPx(), cy),
            end = Offset(cx - gap, cy),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(cx + gap, cy),
            end = Offset(cx + refHalfLen - 14.dp.toPx(), cy),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = color,
            radius = 3.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}
