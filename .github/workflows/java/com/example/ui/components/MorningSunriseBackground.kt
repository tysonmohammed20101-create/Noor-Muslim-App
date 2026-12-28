package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure Compose Canvas morning sunrise background for the Next Prayer hero card.
 * Positioned with the golden sun rising from behind layered emerald hills on the
 * physical bottom-left side so RTL Arabic prayer text on the right remains unobstructed.
 * Respects [LocalReduceMotion] strictly.
 */
@Composable
fun MorningSunriseBackground(
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val shouldAnimate = !reduceMotion && lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    // One-shot calm sunrise lift from slightly behind the hills
    val riseAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            riseAnim.snapTo(1f)
        } else {
            riseAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1600, easing = FastOutSlowInEasing)
            )
        }
    }

    val breathe: Float
    val shimmer: Float
    val rayDriftDeg: Float
    if (!shouldAnimate) {
        breathe = 0.5f
        shimmer = 0.7f
        rayDriftDeg = 0f
    } else {
        val infinite = rememberInfiniteTransition(label = "sunriseAmbient")
        val b by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sunBreathe"
        )
        val s by infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "rayShimmer"
        )
        val r by infinite.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "rayDrift"
        )
        breathe = b
        shimmer = s
        rayDriftDeg = r
    }

    val riseProgress = riseAnim.value

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Physical bottom-left position (stays visually LEFT even under RTL)
        val sunX = w * 0.17f
        val sunStartY = h * 0.90f
        val sunRestY = h * 0.72f
        val gentleLift = (breathe - 0.5f) * (h * 0.025f)
        val sunY = sunStartY + (sunRestY - sunStartY) * riseProgress + gentleLift
        val sunRadius = min(w, h) * 0.14f

        // 1. Morning sky gradient (warm golden dawn transitioning into rich emerald green)
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF0E3C34),
                    0.42f to Color(0xFF1A604D),
                    0.72f to Color(0xFF3E7E58),
                    0.90f to Color(0xFFB39448),
                    1.0f to Color(0xFFD6AC53)
                )
            )
        )

        // Warm radial dawn glow emanating from the bottom-left sun
        val skyGlowRadius = w * (0.72f + 0.06f * shimmer)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFF6D273).copy(alpha = 0.62f + 0.14f * shimmer),
                    0.26f to Color(0xFFE3B152).copy(alpha = 0.36f + 0.08f * shimmer),
                    0.58f to Color(0xFF538E61).copy(alpha = 0.18f),
                    1.0f to Color.Transparent
                ),
                center = Offset(sunX, sunY),
                radius = skyGlowRadius
            ),
            radius = skyGlowRadius,
            center = Offset(sunX, sunY)
        )

        // 2. Soft diffused sun rays fanning upward/outward
        rotate(degrees = rayDriftDeg, pivot = Offset(sunX, sunY)) {
            drawSoftSunRays(
                center = Offset(sunX, sunY),
                innerRadius = sunRadius * 0.9f,
                outerRadius = maxOf(w, h) * 0.85f,
                alphaScale = 0.14f + 0.10f * shimmer
            )
        }

        // 3. Soft inner halo + golden sun disk
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFEBA8).copy(alpha = 0.62f),
                    Color(0xFFF2C15A).copy(alpha = 0.25f),
                    Color.Transparent
                ),
                center = Offset(sunX, sunY),
                radius = sunRadius * 2.1f
            ),
            radius = sunRadius * 2.1f,
            center = Offset(sunX, sunY)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF4C7),
                    Color(0xFFF7CE68),
                    Color(0xFFDF9E3C)
                ),
                center = Offset(sunX - sunRadius * 0.18f, sunY - sunRadius * 0.20f),
                radius = sunRadius * 1.15f
            ),
            radius = sunRadius,
            center = Offset(sunX, sunY)
        )

        // 4. Subtle distant horizon hill + mosque & minaret silhouette
        val farHill = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(
                w * 0.20f, h * 0.72f,
                w * 0.34f, h * 0.70f,
                w * 0.54f, h * 0.77f
            )
            cubicTo(
                w * 0.74f, h * 0.83f,
                w * 0.88f, h * 0.78f,
                w, h * 0.82f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = farHill,
            color = Color(0xFF1D624C).copy(alpha = 0.82f)
        )

        // Delicate mosque & minaret silhouette anchored along the left-center horizon
        drawMosqueSilhouette(
            baseX = w * 0.33f,
            baseY = h * 0.755f,
            scale = min(w, h) * 0.0029f,
            color = Color(0xFF0E3930).copy(alpha = 0.68f)
        )

        // 5. Layered foreground green hills curving softly across the bottom
        val midHill = Path().apply {
            moveTo(0f, h * 0.81f)
            cubicTo(
                w * 0.18f, h * 0.86f,
                w * 0.36f, h * 0.76f,
                w * 0.60f, h * 0.83f
            )
            cubicTo(
                w * 0.78f, h * 0.88f,
                w * 0.90f, h * 0.81f,
                w, h * 0.85f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = midHill,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF185645), Color(0xFF0F3D33)),
                startY = h * 0.75f,
                endY = h
            )
        )

        val frontHill = Path().apply {
            moveTo(0f, h * 0.89f)
            cubicTo(
                w * 0.24f, h * 0.83f,
                w * 0.48f, h * 0.95f,
                w * 0.74f, h * 0.87f
            )
            cubicTo(
                w * 0.86f, h * 0.84f,
                w * 0.94f, h * 0.88f,
                w, h * 0.90f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = frontHill,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF103F34), Color(0xFF0A2B25)),
                startY = h * 0.83f,
                endY = h
            )
        )

        // 6. Translucent dark emerald overlay behind the white Arabic texts (heavier on center/right)
        drawRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF0A2B25).copy(alpha = 0.20f),
                    0.34f to Color(0xFF0C342C).copy(alpha = 0.48f),
                    0.66f to Color(0xFF0A2B25).copy(alpha = 0.68f),
                    1.0f to Color(0xFF0A2B25).copy(alpha = 0.76f)
                )
            )
        )
        // Subtle top scrim so the location chip stays razor-sharp too
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF0A2B25).copy(alpha = 0.56f),
                    0.35f to Color(0xFF0A2B25).copy(alpha = 0.16f),
                    1.0f to Color.Transparent
                )
            )
        )
    }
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
