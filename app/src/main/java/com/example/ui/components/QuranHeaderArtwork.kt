package com.example.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.example.ui.theme.RamadanGold
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure Compose Canvas illustration for the enlarged Quran header card (~160dp):
 * an open Mushaf resting on a wooden stand (Rehal / رَحْل) with warm rays of light
 * and calm Islamic geometric ornaments on the physical left side.
 * Cached via [drawWithCache], isolated via [graphicsLayer], and pauses animation while scrolling.
 */
@Composable
fun QuranHeaderArtwork(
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

    Spacer(
        modifier = modifier
            .graphicsLayer { }
            .drawWithCache {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) {
                    return@drawWithCache onDrawBehind { }
                }

                val bgBrush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0E3C34),
                        Color(0xFF1A604D),
                        Color(0xFF12463B)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )

                val cx = w * 0.23f
                val cy = h * 0.56f
                val unit = min(w, h) * 0.0085f
                val haloCenter = Offset(cx, cy - 10f * unit)
                val haloRadius = 90f * unit
                val haloBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFFFEBA8).copy(alpha = 0.50f),
                        0.42f to RamadanGold.copy(alpha = 0.25f),
                        1.0f to Color.Transparent
                    ),
                    center = haloCenter,
                    radius = haloRadius
                )

                val rayCenter = Offset(cx, cy - 6f * unit)
                val innerR = 18f * unit
                val outerR = 105f * unit
                val angles = listOf(-145f, -120f, -95f, -72f, -50f, -26f)
                val halfSpread = Math.toRadians(5.8)
                val rayPaths = angles.mapIndexed { idx, deg ->
                    val a = Math.toRadians(deg.toDouble())
                    val p = Path().apply {
                        moveTo(
                            rayCenter.x + (innerR * cos(a - halfSpread * 0.4)).toFloat(),
                            rayCenter.y + (innerR * sin(a - halfSpread * 0.4)).toFloat()
                        )
                        lineTo(
                            rayCenter.x + (outerR * cos(a - halfSpread)).toFloat(),
                            rayCenter.y + (outerR * sin(a - halfSpread)).toFloat()
                        )
                        lineTo(
                            rayCenter.x + (outerR * cos(a + halfSpread)).toFloat(),
                            rayCenter.y + (outerR * sin(a + halfSpread)).toFloat()
                        )
                        lineTo(
                            rayCenter.x + (innerR * cos(a + halfSpread * 0.4)).toFloat(),
                            rayCenter.y + (innerR * sin(a + halfSpread * 0.4)).toFloat()
                        )
                        close()
                    }
                    p to (if (idx % 2 == 0) 1.0f else 0.58f)
                }
                val rayBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF0BD),
                        RamadanGold.copy(alpha = 0.3f),
                        Color.Transparent
                    ),
                    center = rayCenter,
                    radius = outerR
                )

                val archW = 54f * unit
                val archPath = Path().apply {
                    moveTo(cx - archW, h)
                    lineTo(cx - archW, cy - 6f * unit)
                    quadraticTo(cx - archW, cy - 42f * unit, cx, cy - 52f * unit)
                    quadraticTo(cx + archW, cy - 42f * unit, cx + archW, cy - 6f * unit)
                    lineTo(cx + archW, h)
                }

                val scrimBrush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.38f to Color(0xFF0A2B25).copy(alpha = 0.34f),
                        0.68f to Color(0xFF0A2B25).copy(alpha = 0.66f),
                        1.0f to Color(0xFF0A2B25).copy(alpha = 0.78f)
                    )
                )

                val twoPi = (2.0 * PI).toFloat()

                onDrawBehind {
                    val glowPulse = if (reduceMotion) 0.72f
                        else 0.71f + 0.21f * sin(elapsedSec.floatValue * twoPi / 8.4f)

                    drawRect(brush = bgBrush)

                    drawIslamicStarMedallion(
                        center = Offset(w * 0.88f, h * 0.24f),
                        radius = min(w, h) * 0.34f,
                        color = RamadanGold.copy(alpha = 0.08f)
                    )
                    drawIslamicStarMedallion(
                        center = Offset(w * 0.52f, h * 0.95f),
                        radius = min(w, h) * 0.26f,
                        color = RamadanGold.copy(alpha = 0.06f)
                    )

                    drawCircle(
                        brush = haloBrush,
                        radius = haloRadius,
                        center = haloCenter,
                        alpha = 0.72f + 0.28f * glowPulse
                    )

                    val rayAlphaScale = 0.09f + 0.06f * glowPulse
                    for ((path, weight) in rayPaths) {
                        drawPath(path = path, brush = rayBrush, alpha = rayAlphaScale * weight)
                    }

                    drawPath(
                        path = archPath,
                        color = RamadanGold.copy(alpha = 0.24f),
                        style = Stroke(width = 1.6f)
                    )

                    drawWoodenRehal(cx = cx, cy = cy, u = unit)
                    drawOpenMushaf(cx = cx, cy = cy, u = unit)
                    drawRect(brush = scrimBrush)
                }
            }
    )
}

private fun DrawScope.drawMushafLightRays(
    center: Offset,
    innerRadius: Float,
    outerRadius: Float,
    alphaScale: Float
) {
    val angles = listOf(-145f, -120f, -95f, -72f, -50f, -26f)
    val halfSpread = Math.toRadians(5.8)
    angles.forEachIndexed { idx, deg ->
        val a = Math.toRadians(deg.toDouble())
        val rayAlpha = alphaScale * if (idx % 2 == 0) 1.0f else 0.58f
        val path = Path().apply {
            moveTo(
                center.x + (innerRadius * cos(a - halfSpread * 0.4)).toFloat(),
                center.y + (innerRadius * sin(a - halfSpread * 0.4)).toFloat()
            )
            lineTo(
                center.x + (outerRadius * cos(a - halfSpread)).toFloat(),
                center.y + (outerRadius * sin(a - halfSpread)).toFloat()
            )
            lineTo(
                center.x + (outerRadius * cos(a + halfSpread)).toFloat(),
                center.y + (outerRadius * sin(a + halfSpread)).toFloat()
            )
            lineTo(
                center.x + (innerRadius * cos(a + halfSpread * 0.4)).toFloat(),
                center.y + (innerRadius * sin(a + halfSpread * 0.4)).toFloat()
            )
            close()
        }
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF0BD).copy(alpha = rayAlpha),
                    RamadanGold.copy(alpha = rayAlpha * 0.3f),
                    Color.Transparent
                ),
                center = center,
                radius = outerRadius
            )
        )
    }
}

private fun DrawScope.drawWoodenRehal(cx: Float, cy: Float, u: Float) {
    val woodLight = Color(0xFF9C6635)
    val woodDark = Color(0xFF5D3718)
    val woodRim = Color(0xFFE0B261).copy(alpha = 0.55f)

    // Left-to-right descending wooden leg (behind)
    val legBack = Path().apply {
        moveTo(cx - 42f * u, cy + 4f * u)
        lineTo(cx - 36f * u, cy + 1f * u)
        lineTo(cx + 30f * u, cy + 44f * u)
        lineTo(cx + 21f * u, cy + 44f * u)
        close()
    }
    drawPath(
        path = legBack,
        brush = Brush.linearGradient(
            colors = listOf(woodDark, Color(0xFF704521)),
            start = Offset(cx - 40f * u, cy),
            end = Offset(cx + 28f * u, cy + 44f * u)
        )
    )

    // Right-to-left descending wooden leg (front)
    val legFront = Path().apply {
        moveTo(cx + 42f * u, cy + 4f * u)
        lineTo(cx + 36f * u, cy + 1f * u)
        lineTo(cx - 30f * u, cy + 44f * u)
        lineTo(cx - 21f * u, cy + 44f * u)
        close()
    }
    drawPath(
        path = legFront,
        brush = Brush.linearGradient(
            colors = listOf(woodLight, woodDark),
            start = Offset(cx + 42f * u, cy + 2f * u),
            end = Offset(cx - 28f * u, cy + 44f * u)
        )
    )
    // Subtle gold inlay line across the front wooden arm
    drawLine(
        color = woodRim,
        start = Offset(cx + 34f * u, cy + 6f * u),
        end = Offset(cx - 24f * u, cy + 41f * u),
        strokeWidth = 1.4f,
        cap = StrokeCap.Round
    )
    // Central carved hinge pin
    drawCircle(
        color = RamadanGold.copy(alpha = 0.85f),
        radius = 2.6f * u,
        center = Offset(cx, cy + 24f * u)
    )
    drawCircle(
        color = woodDark,
        radius = 1.1f * u,
        center = Offset(cx, cy + 24f * u)
    )
}

private fun DrawScope.drawOpenMushaf(cx: Float, cy: Float, u: Float) {
    val coverDark = Color(0xFF144B3C)
    val coverGold = RamadanGold.copy(alpha = 0.88f)
    val pageTop = Color(0xFFFDF5DF)
    val pageEdge = Color(0xFFE7D3A2)

    // Dark emerald hardcover backing beneath both pages
    val leftCover = Path().apply {
        moveTo(cx, cy + 12f * u)
        lineTo(cx - 46f * u, cy + 3f * u)
        lineTo(cx - 43f * u, cy - 19f * u)
        lineTo(cx, cy - 11f * u)
        close()
    }
    val rightCover = Path().apply {
        moveTo(cx, cy + 12f * u)
        lineTo(cx + 46f * u, cy + 3f * u)
        lineTo(cx + 43f * u, cy - 19f * u)
        lineTo(cx, cy - 11f * u)
        close()
    }
    drawPath(leftCover, coverDark)
    drawPath(rightCover, coverDark)
    drawPath(leftCover, coverGold, style = Stroke(width = 1.5f, join = StrokeJoin.Round))
    drawPath(rightCover, coverGold, style = Stroke(width = 1.5f, join = StrokeJoin.Round))

    // Left thick page stack edge
    val leftPage = Path().apply {
        moveTo(cx, cy + 8f * u)
        quadraticTo(cx - 18f * u, cy + 1f * u, cx - 42f * u, cy - 1f * u)
        lineTo(cx - 39f * u, cy - 22f * u)
        quadraticTo(cx - 17f * u, cy - 21f * u, cx, cy - 13f * u)
        close()
    }
    drawPath(
        path = leftPage,
        brush = Brush.linearGradient(
            colors = listOf(pageTop, pageEdge),
            start = Offset(cx - 38f * u, cy - 22f * u),
            end = Offset(cx, cy + 8f * u)
        )
    )

    // Right open page curving gently up from the spine
    val rightPage = Path().apply {
        moveTo(cx, cy + 8f * u)
        quadraticTo(cx + 18f * u, cy + 1f * u, cx + 42f * u, cy - 1f * u)
        lineTo(cx + 39f * u, cy - 22f * u)
        quadraticTo(cx + 17f * u, cy - 21f * u, cx, cy - 13f * u)
        close()
    }
    drawPath(
        path = rightPage,
        brush = Brush.linearGradient(
            colors = listOf(pageEdge, pageTop),
            start = Offset(cx, cy + 8f * u),
            end = Offset(cx + 38f * u, cy - 22f * u)
        )
    )

    // Subtle delicate golden text-rule lines on both open pages
    val inkLine = Color(0xFF9E7B3B).copy(alpha = 0.55f)
    for (row in 0..3) {
        val dy = -16f * u + row * 5.2f * u
        // Left page ruled lines
        drawLine(
            color = inkLine,
            start = Offset(cx - 33f * u, cy + dy + 0.5f * u),
            end = Offset(cx - 6f * u, cy + dy + 3.2f * u),
            strokeWidth = 1.2f,
            cap = StrokeCap.Round
        )
        // Right page ruled lines
        drawLine(
            color = inkLine,
            start = Offset(cx + 6f * u, cy + dy + 3.2f * u),
            end = Offset(cx + 33f * u, cy + dy + 0.5f * u),
            strokeWidth = 1.2f,
            cap = StrokeCap.Round
        )
    }

    // Fine gold spine crease & page frame border
    drawLine(
        color = Color(0xFF8C6226).copy(alpha = 0.7f),
        start = Offset(cx, cy - 13f * u),
        end = Offset(cx, cy + 8f * u),
        strokeWidth = 2f,
        cap = StrokeCap.Round
    )
    drawPath(leftPage, Color(0xFFD5A94E).copy(alpha = 0.65f), style = Stroke(width = 1.1f))
    drawPath(rightPage, Color(0xFFD5A94E).copy(alpha = 0.65f), style = Stroke(width = 1.1f))
}

private fun DrawScope.drawIslamicStarMedallion(
    center: Offset,
    radius: Float,
    color: Color
) {
    val square = Path().apply {
        val r = radius * 0.72f
        moveTo(center.x - r, center.y - r)
        lineTo(center.x + r, center.y - r)
        lineTo(center.x + r, center.y + r)
        lineTo(center.x - r, center.y + r)
        close()
    }
    drawPath(square, color = color, style = Stroke(width = 1.4f))
    rotate(degrees = 45f, pivot = center) {
        drawPath(square, color = color, style = Stroke(width = 1.4f))
    }
    drawCircle(color = color, radius = radius * 0.34f, center = center, style = Stroke(width = 1.2f))
}
