package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedText

/**
 * Minimalist geometric FRAMEORA optical viewfinder monogram mark.
 * Interlocking precision frame brackets forming an abstract F with a single amber focal dot.
 */
@Composable
fun FrameoraMark(
    size: Dp = 28.dp,
    strokeColor: Color = IvoryText,
    dotColor: Color = AmberAccent,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.105f

        // Left & bottom-left bracket forming outer frame + top bar
        drawLine(strokeColor, Offset(w * 0.16f, h * 0.18f), Offset(w * 0.62f, h * 0.18f), stroke, StrokeCap.Square)
        drawLine(strokeColor, Offset(w * 0.16f, h * 0.18f), Offset(w * 0.16f, h * 0.78f), stroke, StrokeCap.Square)
        drawLine(strokeColor, Offset(w * 0.16f, h * 0.78f), Offset(w * 0.28f, h * 0.78f), stroke, StrokeCap.Square)

        // Inner vertical F stem extending below frame
        drawLine(strokeColor, Offset(w * 0.37f, h * 0.42f), Offset(w * 0.37f, h * 0.90f), stroke, StrokeCap.Square)
        // F crossbar
        drawLine(strokeColor, Offset(w * 0.37f, h * 0.56f), Offset(w * 0.60f, h * 0.56f), stroke, StrokeCap.Square)
        // F top bar
        drawLine(strokeColor, Offset(w * 0.46f, h * 0.31f), Offset(w * 0.66f, h * 0.31f), stroke, StrokeCap.Square)

        // Right closing bracket completing the camera frame
        drawLine(strokeColor, Offset(w * 0.73f, h * 0.31f), Offset(w * 0.86f, h * 0.31f), stroke, StrokeCap.Square)
        drawLine(strokeColor, Offset(w * 0.86f, h * 0.31f), Offset(w * 0.86f, h * 0.78f), stroke, StrokeCap.Square)
        drawLine(strokeColor, Offset(w * 0.46f, h * 0.78f), Offset(w * 0.86f, h * 0.78f), stroke, StrokeCap.Square)

        // Single precision amber focal dot at F vertex
        drawCircle(
            color = dotColor,
            radius = w * 0.08f,
            center = Offset(w * 0.37f, h * 0.31f)
        )
    }
}

@Composable
fun FrameoraWordmark(
    showTagline: Boolean = false,
    centered: Boolean = false,
    markSize: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    Column(
        horizontalAlignment = alignment,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start
        ) {
            FrameoraMark(size = markSize)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "FRAMEORA",
                style = MaterialTheme.typography.titleLarge.copy(
                    letterSpacing = 3.2.sp
                ),
                color = IvoryText
            )
        }
        if (showTagline) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Find the frame. Capture the moment.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedText
            )
        }
    }
}
