package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext

/**
 * Provides whether the user enabled "Reduce motion" / disabled animations at the OS level
 * (ANIMATOR_DURATION_SCALE == 0). All custom transitions honor this flag.
 */
val LocalReduceMotion = compositionLocalOf { false }

/**
 * Tracks whether the enclosing scrollable container is actively scrolling or flinging,
 * allowing decorative canvas backgrounds to pause animations during scroll for maximum smoothness.
 */
val LocalIsScrolling = compositionLocalOf { false }

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Renders content immediately with no fade/slide/stagger entrance animation so scrolling
 * stays instant and uninterrupted.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    content()
}

/**
 * Soft tactile press-scale feedback (200ms) for buttons and bottom navigation items.
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!reduceMotion && isPressed) pressedScale else 1f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 200, easing = FastOutSlowInEasing),
        label = "pressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
