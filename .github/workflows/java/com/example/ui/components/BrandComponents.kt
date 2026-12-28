package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CardSurfaceBrush
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.EmeraldDiagonalBrush
import com.example.ui.theme.IconCircleGreen
import com.example.ui.theme.RamadanGoldBorder
import com.example.ui.theme.TextPrimaryWhite
import kotlin.random.Random

/**
 * Pure white (#FFFFFF) icon for use over emerald-green surfaces or inside [EmeraldCircleIcon].
 */
@Composable
fun PureWhiteIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    alpha: Float = 1f
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = TextPrimaryWhite.copy(alpha = alpha),
        modifier = modifier
    )
}

/**
 * Renders a pure white (#FFFFFF) Material icon centered inside a lighter emerald green
 * circular badge (#2E8B68) with subtle border harmony.
 */
@Composable
fun EmeraldCircleIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    circleSize: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    iconAlpha: Float = 1f,
    circleAlpha: Float = 1f
) {
    Box(
        modifier = modifier
            .size(circleSize)
            .clip(CircleShape)
            .background(color = IconCircleGreen.copy(alpha = circleAlpha)),
        contentAlignment = Alignment.Center
    ) {
        PureWhiteIcon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            alpha = iconAlpha,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Alias kept for compatibility; renders crisp white (#FFFFFF).
 */
@Composable
fun GoldGradientIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    PureWhiteIcon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = modifier
    )
}

/**
 * Reusable rounded gradient card (#1E6B55 -> #165044) with soft #6AB07A border.
 */
@Composable
fun EmeraldGradientCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderColor: Color = RamadanGoldBorder,
    borderWidth: Dp = 1.dp,
    brush: Brush = CardSurfaceBrush,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(brush = brush)
            .border(width = borderWidth, color = borderColor, shape = shape)
    ) {
        CompositionLocalProvider(LocalContentColor provides TextPrimaryWhite) {
            content()
        }
    }
}

/**
 * Primary action button styled with the emerald gradient (#238260 -> #155046),
 * soft #6AB07A border, bright white text (#FFFFFF), and tactile press feedback.
 */
@Composable
fun EmeraldGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(50)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .pressScale(interactionSource)
            .clip(shape)
            .background(
                brush = EmeraldDiagonalBrush,
                alpha = if (enabled) 1f else 0.45f
            )
            .border(1.dp, RamadanGoldBorder, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            LocalContentColor provides TextPrimaryWhite
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

/**
 * Very soft translucent decorative geometric weave for the deep emerald Mushaf background.
 */
@Composable
fun MushafPaperTexture(
    modifier: Modifier = Modifier,
    tint: Color = EmeraldBorderBase
) {
    val specks = remember {
        val rng = Random(4207)
        List(70) {
            Triple(rng.nextFloat(), rng.nextFloat(), 0.8f + rng.nextFloat() * 1.4f)
        }
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val lineColor = tint.copy(alpha = 0.04f)
        var y = 0f
        while (y < h) {
            drawLine(
                color = lineColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
            y += 32f
        }
        val dotColor = tint.copy(alpha = 0.06f)
        for ((rx, ry, r) in specks) {
            drawCircle(
                color = dotColor,
                radius = r,
                center = Offset(rx * w, ry * h)
            )
        }
    }
}
