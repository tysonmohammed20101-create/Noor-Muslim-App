package com.example.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure Compose Canvas morning sunrise background for the Next Prayer hero card and Quran cards.
 * Static geometry and brushes are cached with [drawWithCache] and isolated via [graphicsLayer]
 * so scrolling never allocates or redraws unnecessarily. Ambient motion pauses immediately
 * while scrolling ([LocalIsScrolling]), when off-screen, or under [LocalReduceMotion].
 */
@Composable
fun MorningSunriseBackground(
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

                // Physical bottom-left position (stays visually LEFT even under RTL)
                val sunX = w * 0.17f
                val sunRestY = h * 0.72f
                val sunRadius = min(w, h) * 0.14f

                val skyBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF0E3C34),
                        0.42f to Color(0xFF1A604D),
                        0.72f to Color(0xFF3E7E58),
                        0.90f to Color(0xFFB39448),
                        1.0f to Color(0xFFD6AC53)
                    )
                )

                val skyGlowBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFF6D273).copy(alpha = 0.72f),
                        0.26f to Color(0xFFE3B152).copy(alpha = 0.42f),
                        0.58f to Color(0xFF538E61).copy(alpha = 0.18f),
                        1.0f to Color.Transparent
                    ),
                    center = Offset(sunX, sunRestY),
                    radius = w * 0.75f
                )

                val sunHaloBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFEBA8).copy(alpha = 0.62f),
                        Color(0xFFF2C15A).copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(sunX, sunRestY),
                    radius = sunRadius * 2.1f
                )

                val sunDiskBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF4C7),
                        Color(0xFFF7CE68),
                        Color(0xFFDF9E3C)
                    ),
                    center = Offset(sunX - sunRadius * 0.18f, sunRestY - sunRadius * 0.20f),
                    radius = sunRadius * 1.15f
                )

                val rayAnglesDeg = listOf(-135f, -112f, -92f, -74f, -56f, -38f, -20f, -4f, 10f)
                val spreadRad = Math.toRadians(6.5)
                val innerRayR = sunRadius * 0.9f
                val outerRayR = maxOf(w, h) * 0.85f
                val rayPaths = rayAnglesDeg.mapIndexed { idx, deg ->
                    val angleRad = Math.toRadians(deg.toDouble())
                    val p = Path().apply {
                        moveTo(
                            sunX + (innerRayR * cos(angleRad - spreadRad * 0.4)).toFloat(),
                            sunRestY + (innerRayR * sin(angleRad - spreadRad * 0.4)).toFloat()
                        )
                        lineTo(
                            sunX + (outerRayR * cos(angleRad - spreadRad)).toFloat(),
                            sunRestY + (outerRayR * sin(angleRad - spreadRad)).toFloat()
                        )
                        lineTo(
                            sunX + (outerRayR * cos(angleRad + spreadRad)).toFloat(),
                            sunRestY + (outerRayR * sin(angleRad + spreadRad)).toFloat()
                        )
                        lineTo(
                            sunX + (innerRayR * cos(angleRad + spreadRad * 0.4)).toFloat(),
                            sunRestY + (innerRayR * sin(angleRad + spreadRad * 0.4)).toFloat()
                        )
                        close()
                    }
                    p to (if (idx % 2 == 0) 1.0f else 0.58f)
                }
                val rayBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFE599),
                        Color(0xFFF0C25C).copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(sunX, sunRestY),
                    radius = outerRayR * 0.78f
                )

                val farHill = Path().apply {
                    moveTo(0f, h * 0.78f)
                    cubicTo(w * 0.20f, h * 0.72f, w * 0.34f, h * 0.70f, w * 0.54f, h * 0.77f)
                    cubicTo(w * 0.74f, h * 0.83f, w * 0.88f, h * 0.78f, w, h * 0.82f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                val midHill = Path().apply {
                    moveTo(0f, h * 0.81f)
                    cubicTo(w * 0.18f, h * 0.86f, w * 0.36f, h * 0.76f, w * 0.60f, h * 0.83f)
                    cubicTo(w * 0.78f, h * 0.88f, w * 0.90f, h * 0.81f, w, h * 0.85f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                val midHillBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF185645), Color(0xFF0F3D33)),
                    startY = h * 0.75f,
                    endY = h
                )
                val frontHill = Path().apply {
                    moveTo(0f, h * 0.89f)
                    cubicTo(w * 0.24f, h * 0.83f, w * 0.48f, h * 0.95f, w * 0.74f, h * 0.87f)
                    cubicTo(w * 0.86f, h * 0.84f, w * 0.94f, h * 0.88f, w, h * 0.90f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                val frontHillBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF103F34), Color(0xFF0A2B25)),
                    startY = h * 0.83f,
                    endY = h
                )
                val scrimBrush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF0A2B25).copy(alpha = 0.20f),
                        0.34f to Color(0xFF0C342C).copy(alpha = 0.48f),
                        0.66f to Color(0xFF0A2B25).copy(alpha = 0.68f),
                        1.0f to Color(0xFF0A2B25).copy(alpha = 0.76f)
                    )
                )
                val topScrimBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF0A2B25).copy(alpha = 0.56f),
                        0.35f to Color(0xFF0A2B25).copy(alpha = 0.16f),
                        1.0f to Color.Transparent
                    )
                )

                val mosqueBaseX = w * 0.33f
                val mosqueBaseY = h * 0.755f
                val mosqueScale = min(w, h) * 0.0029f
                val mosqueColor = Color(0xFF0E3930).copy(alpha = 0.68f)
                val sunPivot = Offset(sunX, sunRestY)
                val twoPi = (2.0 * PI).toFloat()

                onDrawBehind {
                    val t = if (reduceMotion) 0f else elapsedSec.floatValue
                    val shimmer = 0.70f + 0.25f * sin(t * twoPi / 7.6f)
                    val rayDriftDeg = 4f * sin(t * twoPi / 14.4f)
                    val rayAlphaScale = 0.14f + 0.10f * shimmer

                    // 1. Morning sky gradient + dawn glow
                    drawRect(brush = skyBrush)
                    drawCircle(
                        brush = skyGlowBrush,
                        radius = w * 0.75f,
                        center = sunPivot,
                        alpha = 0.85f + 0.15f * shimmer
                    )

                    // 2. Soft diffused sun rays fanning upward/outward
                    rotate(degrees = rayDriftDeg, pivot = sunPivot) {
                        for ((path, weight) in rayPaths) {
                            drawPath(path = path, brush = rayBrush, alpha = rayAlphaScale * weight)
                        }
                    }

                    // 3. Soft inner halo + golden sun disk
                    drawCircle(
                        brush = sunHaloBrush,
                        radius = sunRadius * 2.1f,
                        center = sunPivot
                    )
                    drawCircle(
                        brush = sunDiskBrush,
                        radius = sunRadius,
                        center = sunPivot
                    )

                    // 4. Distant horizon hill + mosque silhouette
                    drawPath(path = farHill, color = Color(0xFF1D624C).copy(alpha = 0.82f))
                    drawMosqueSilhouette(
                        baseX = mosqueBaseX,
                        baseY = mosqueBaseY,
                        scale = mosqueScale,
                        color = mosqueColor
                    )

                    // 5. Layered foreground green hills
                    drawPath(path = midHill, brush = midHillBrush)
                    drawPath(path = frontHill, brush = frontHillBrush)

                    // 6. Protective translucent dark emerald scrims
                    drawRect(brush = scrimBrush)
                    drawRect(brush = topScrimBrush)
                }
            }
    )
}

private fun DrawScope.drawSoftSunRays(
    center: Offset,
    innerRadius: Float,
    outerRadius: Float,
    alphaScale: Float
) {
    // Spread rays across the upper & right fan (-145° to +10°)
    val rayAnglesDeg = listOf(-135f, -112f, -92f, -74f, -56f, -38f, -20f, -4f, 10f)
    val spreadRad = Math.toRadians(6.5)

    rayAnglesDeg.forEachIndexed { idx, deg ->
        val angleRad = Math.toRadians(deg.toDouble())
        val rayAlpha = alphaScale * if (idx % 2 == 0) 1.0f else 0.58f
        val p1 = Offset(
            center.x + (innerRadius * cos(angleRad - spreadRad * 0.4)).toFloat(),
            center.y + (innerRadius * sin(angleRad - spreadRad * 0.4)).toFloat()
        )
        val p2 = Offset(
            center.x + (outerRadius * cos(angleRad - spreadRad)).toFloat(),
            center.y + (outerRadius * sin(angleRad - spreadRad)).toFloat()
        )
        val p3 = Offset(
            center.x + (outerRadius * cos(angleRad + spreadRad)).toFloat(),
            center.y + (outerRadius * sin(angleRad + spreadRad)).toFloat()
        )
        val p4 = Offset(
            center.x + (innerRadius * cos(angleRad + spreadRad * 0.4)).toFloat(),
            center.y + (innerRadius * sin(angleRad + spreadRad * 0.4)).toFloat()
        )
        val rayPath = Path().apply {
            moveTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            lineTo(p3.x, p3.y)
            lineTo(p4.x, p4.y)
            close()
        }
        drawPath(
            path = rayPath,
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFE599).copy(alpha = rayAlpha),
                    Color(0xFFF0C25C).copy(alpha = rayAlpha * 0.35f),
                    Color.Transparent
                ),
                center = center,
                radius = outerRadius * 0.78f
            )
        )
    }
}

private fun DrawScope.drawMosqueSilhouette(
    baseX: Float,
    baseY: Float,
    scale: Float,
    color: Color
) {
    // Low main courtyard body
    drawRect(
        color = color,
        topLeft = Offset(baseX - 38f * scale, baseY - 14f * scale),
        size = Size(width = 76f * scale, height = 28f * scale)
    )

    // Central grand dome
    val domePath = Path().apply {
        val r = 22f * scale
        arcTo(
            rect = Rect(
                left = baseX - r,
                top = baseY - 14f * scale - r * 1.15f,
                right = baseX + r,
                bottom = baseY - 14f * scale + r * 0.75f
            ),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false
        )
        close()
    }
    drawPath(path = domePath, color = color)

    // Central dome spire & tiny finial
    drawLine(
        color = color,
        start = Offset(baseX, baseY - 39f * scale),
        end = Offset(baseX, baseY - 48f * scale),
        strokeWidth = (2.2f * scale).coerceAtLeast(1.2f),
        cap = StrokeCap.Round
    )
    drawCircle(
        color = color,
        radius = (2.2f * scale).coerceAtLeast(1.2f),
        center = Offset(baseX, baseY - 48f * scale)
    )

    // Right side smaller dome
    val sideR = 11f * scale
    val sideDome = Path().apply {
        arcTo(
            rect = Rect(
                left = baseX + 22f * scale - sideR,
                top = baseY - 14f * scale - sideR * 1.1f,
                right = baseX + 22f * scale + sideR,
                bottom = baseY - 14f * scale + sideR * 0.65f
            ),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false
        )
        close()
    }
    drawPath(path = sideDome, color = color)

    // Slender left minaret with balcony ring & tapered spire
    val minX = baseX - 31f * scale
    // Shaft
    drawRect(
        color = color,
        topLeft = Offset(minX - 4.2f * scale, baseY - 62f * scale),
        size = Size(width = 8.4f * scale, height = 56f * scale)
    )
    // Balcony collar
    drawRect(
        color = color,
        topLeft = Offset(minX - 6.8f * scale, baseY - 52f * scale),
        size = Size(width = 13.6f * scale, height = 3.5f * scale)
    )
    // Tapered dome cap
    val capPath = Path().apply {
        moveTo(minX - 4.5f * scale, baseY - 62f * scale)
        quadraticTo(minX, baseY - 76f * scale, minX + 4.5f * scale, baseY - 62f * scale)
        close()
    }
    drawPath(path = capPath, color = color)
    // Minaret finial
    drawLine(
        color = color,
        start = Offset(minX, baseY - 71f * scale),
        end = Offset(minX, baseY - 79f * scale),
        strokeWidth = (1.8f * scale).coerceAtLeast(1f),
        cap = StrokeCap.Round
    )
}
