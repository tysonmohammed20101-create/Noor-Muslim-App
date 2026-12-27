package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin

/**
 * Subtle geometric Islamic eight-pointed star (Rub el Hizb) watermark overlay.
 */
@Composable
fun IslamicGeometricWatermark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val step = size.minDimension * 0.42f
        val radius = step * 0.24f
        val cols = (size.width / step).toInt() + 2
        val rows = (size.height / step).toInt() + 2
        val stroke = Stroke(width = 1.4f)

        for (r in 0..rows) {
            for (c in 0..cols) {
                val cx = c * step + if (r % 2 == 0) 0f else step / 2f
                val cy = r * step
                drawRubElHizb(Offset(cx, cy), radius, color, stroke)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRubElHizb(
    center: Offset,
    radius: Float,
    color: Color,
    stroke: Stroke
) {
    val squarePath = Path().apply {
        val half = radius * 0.72f
        moveTo(center.x - half, center.y - half)
        lineTo(center.x + half, center.y - half)
        lineTo(center.x + half, center.y + half)
        lineTo(center.x - half, center.y + half)
        close()
    }
    drawPath(squarePath, color = color, style = stroke)
    rotate(degrees = 45f, pivot = center) {
        drawPath(squarePath, color = color, style = stroke)
    }
}

/**
 * Draws a decorative 8-point gold medallion used for Surah/Ayah numbering.
 */
@Composable
fun AyahNumberMedallion(
    modifier: Modifier = Modifier,
    strokeColor: Color = MaterialTheme.colorScheme.primary
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.44f
        val path = Path()
        val points = 8
        for (i in 0 until points * 2) {
            val angle = Math.toRadians((i * 180.0 / points) - 90.0)
            val rad = if (i % 2 == 0) r else r * 0.74f
            val x = center.x + (cos(angle) * rad).toFloat()
            val y = center.y + (sin(angle) * rad).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = strokeColor.copy(alpha = 0.12f))
        drawPath(path, color = strokeColor, style = Stroke(width = 2.2f))
    }
}
