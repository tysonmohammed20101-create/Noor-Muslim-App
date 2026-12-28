package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val NoorEmeraldColorScheme = darkColorScheme(
    primary = TextPrimaryWhite,
    onPrimary = DeepestEmerald,
    primaryContainer = EmeraldSelected,
    onPrimaryContainer = TextPrimaryWhite,
    secondary = EmeraldBorderBase,
    onSecondary = DeepestEmerald,
    secondaryContainer = CardGradientStart,
    onSecondaryContainer = TextPrimaryWhite,
    tertiary = IconCircleGreen,
    onTertiary = TextPrimaryWhite,
    background = ScreenGradientBottom,
    onBackground = TextPrimaryWhite,
    surface = CardGradientEnd,
    onSurface = TextPrimaryWhite,
    surfaceVariant = CardGradientStart,
    onSurfaceVariant = TextSecondaryMint,
    surfaceContainerLowest = DeepestEmerald,
    surfaceContainerLow = CardGradientEnd,
    surfaceContainer = CardGradientEnd,
    surfaceContainerHigh = CardGradientStart,
    surfaceContainerHighest = EmeraldSelected,
    outline = EmeraldBorderSoft,
    outlineVariant = EmeraldBorderSoft,
    error = SoftCoralError,
    onError = DeepestEmerald
)

val NoorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NoorTheme(
    darkTheme: Boolean = true,
    languageTag: String = "ar",
    content: @Composable () -> Unit
) {
    val typography = remember(languageTag) { buildAppTypography(languageTag) }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            // Always use light status/navigation bar icons over the deep emerald gradient theme
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = NoorEmeraldColorScheme,
        typography = typography,
        shapes = NoorShapes,
        content = content
    )
}
