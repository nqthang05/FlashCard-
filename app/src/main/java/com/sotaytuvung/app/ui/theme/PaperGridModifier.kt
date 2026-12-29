package com.sotaytuvung.app.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws the signature Soft Paper Grid notebook background (20.dp squares, 0.75.dp strokes).
 */
fun Modifier.paperGridBackground(
    backgroundColor: Color? = null,
    gridLineColor: Color? = null,
    gridSize: Dp = 20.dp,
    strokeWidth: Dp = 0.75.dp
): Modifier = composed {
    val palette = NotebookTheme.palette
    val bg = backgroundColor ?: palette.paperBackground
    val line = gridLineColor ?: palette.gridLine

    drawBehind {
        drawRect(color = bg)
        val stepPx = gridSize.toPx()
        val strokePx = strokeWidth.toPx()
        if (stepPx <= 0f) return@drawBehind

        var x = 0f
        while (x <= size.width) {
            drawLine(
                color = line,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = strokePx
            )
            x += stepPx
        }

        var y = 0f
        while (y <= size.height) {
            drawLine(
                color = line,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = strokePx
            )
            y += stepPx
        }
    }
}
