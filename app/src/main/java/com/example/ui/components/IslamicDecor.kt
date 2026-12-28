package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.example.ui.theme.RamadanGold
import kotlinx.coroutines.isActive
import kotlin.math.PI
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
    Canvas(modifier = modifier.fillMaxSize().graphicsLayer { }) {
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

/**
 * Subtle golden stars and crescent peeking softly in the gaps behind the Home sections grid.
 * Non-interactive and respects [LocalReduceMotion] and lifecycle state.
 */
@Composable
fun SectionsBackgroundStarsAndCrescent(
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val isScrolling = LocalIsScrolling.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val shouldAnimate = !reduceMotion && !isScrolling && lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    val elapsedSec = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(shouldAnimate) {
        if (!shouldAnimate) return@LaunchedEffect
        var lastNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec.floatValue += dt
                }
                lastNanos = frameNanos
            }
        }
    }

    val gapStars = remember {
        listOf(
            Triple(0.335f, 0.25f, 7f),
            Triple(0.665f, 0.25f, 6f),
            Triple(0.335f, 0.50f, 6.5f),
            Triple(0.665f, 0.50f, 7.5f),
            Triple(0.335f, 0.75f, 6f),
            Triple(0.665f, 0.75f, 7f)
        )
    }

    Canvas(modifier = modifier.graphicsLayer { }) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val glowPulse = if (reduceMotion) 0.72f
            else 0.825f + 0.175f * sin(elapsedSec.floatValue * (2.0 * PI).toFloat() / 7.2f)

        gapStars.forEachIndexed { idx, (xf, yf, rDp) ->
            val twinkle = if (idx % 2 == 0) glowPulse else (1.4f - glowPulse).coerceIn(0.45f, 1f)
            drawFourPointStarBg(
                center = Offset(w * xf, h * yf),
                radius = rDp.dp.toPx() * (0.9f + 0.12f * twinkle),
                color = RamadanGold.copy(alpha = (0.26f + 0.12f * twinkle).coerceAtMost(0.38f))
            )
        }

        drawCrescentMoonBg(
            center = Offset(w * 0.50f, h * 0.24f),
            radius = 22.dp.toPx(),
            color = RamadanGold.copy(alpha = 0.26f + 0.08f * glowPulse)
        )
    }
}

private fun DrawScope.drawCrescentMoonBg(
    center: Offset,
    radius: Float,
    color: Color
) {
    val outer = Path().apply {
        addOval(
            Rect(
                left = center.x - radius,
                top = center.y - radius,
                right = center.x + radius,
                bottom = center.y + radius
            )
        )
    }
    val inner = Path().apply {
        addOval(
            Rect(
                left = center.x - radius * 0.45f,
                top = center.y - radius * 1.05f,
                right = center.x + radius * 1.15f,
                bottom = center.y + radius * 0.85f
            )
        )
    }
    val crescent = Path.combine(PathOperation.Difference, outer, inner)
    drawPath(path = crescent, color = color)
}

private fun DrawScope.drawFourPointStarBg(
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.30f
    val path = Path().apply {
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45.0) - 90.0)
            val r = if (i % 2 == 0) radius else inner
            val x = center.x + (r * cos(angle)).toFloat()
            val y = center.y + (r * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(path = path, color = color)
}
