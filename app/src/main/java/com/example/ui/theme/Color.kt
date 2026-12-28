package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Deep Emerald Gradient Theme (full app & Mushaf; no beige/parchment anywhere)
val ScreenGradientTop = Color(0xFF155046)      // Screen & Mushaf gradient start
val ScreenGradientBottom = Color(0xFF0A2B25)   // Screen & Mushaf gradient end & Bottom Bar

val CardGradientStart = Color(0xFF1E6B55)      // Cards, menus, dialogs gradient start
val CardGradientEnd = Color(0xFF165044)        // Cards, menus, dialogs gradient end

val DeepestEmerald = Color(0xFF0A2B25)         // Bottom bar & dark surface anchor
val EmeraldSelected = Color(0xFF238260)        // Selected item & playing ayah highlight
val IconCircleGreen = Color(0xFF2E8B68)        // Lighter emerald circle behind white icons
val EmeraldBorderBase = Color(0xFF6AB07A)      // Borders, dividers & decorative ornaments
val EmeraldBorderSoft = Color(0x526AB07A)      // ~32% alpha subtle border/ornament

// Text Colors (crisp bright white & soft mint secondary)
val TextPrimaryWhite = Color(0xFFFFFFFF)
val TextSecondaryMint = Color(0xFFE3F1EA)

// Warm Ramadan Gold Accents (borders, headings & geometric highlights)
val RamadanGold = Color(0xFFECC562)
val RamadanGoldDeep = Color(0xFFC5913F)
val RamadanGoldBorder = Color(0x80ECC562)    // ~50% warm gold border for cards
val RamadanGoldSoft = Color(0x2EECC562)      // ~18% subtle gold wash/ornament

// Shared Brushes
val AppScreenBackgroundBrush = Brush.verticalGradient(
    colors = listOf(ScreenGradientTop, ScreenGradientBottom)
)

val CardSurfaceBrush = Brush.linearGradient(
    colors = listOf(CardGradientStart, CardGradientEnd)
)

val EmeraldDiagonalBrush = Brush.linearGradient(
    colors = listOf(EmeraldSelected, ScreenGradientTop)
)

val GoldGradientBrush = Brush.linearGradient(
    colors = listOf(TextPrimaryWhite, TextSecondaryMint)
)

// Backwards-compatible aliases mapped strictly to the new deep emerald palette
val EmeraldStart = EmeraldSelected
val EmeraldEnd = ScreenGradientTop
val EmeraldLightAccent = EmeraldBorderBase
val SoftEmeraldWash = EmeraldSelected
val LightEmeraldTint = IconCircleGreen

val GoldGradientStart = TextPrimaryWhite
val GoldGradientEnd = TextSecondaryMint
val DeepGoldIcon = IconCircleGreen

val ParchmentBackground = ScreenGradientBottom
val ParchmentCard = CardGradientEnd
val ParchmentBorder = EmeraldBorderSoft
val MushafPaperBackground = ScreenGradientBottom
val DeepEmeraldInk = TextPrimaryWhite
val SlateInkSecondary = TextSecondaryMint

val MidnightNavy = ScreenGradientBottom
val DeepNavy = CardGradientEnd
val SlateNavy = CardGradientStart
val ElevatedNavy = EmeraldSelected
val HighestNavy = IconCircleGreen
val NavyOutline = EmeraldBorderSoft
val MoonlightText = TextPrimaryWhite
val MutedBlueGrey = TextSecondaryMint

val SepiaBackground = ScreenGradientBottom
val SepiaSurface = CardGradientEnd
val SepiaInk = TextPrimaryWhite
val SepiaAccent = EmeraldBorderBase

val IvoryCanvas = ScreenGradientBottom
val PureWhiteCard = CardGradientEnd
val SoftIvoryOutline = EmeraldBorderSoft
val SoftGold = EmeraldBorderBase
val LuminousGold = TextPrimaryWhite
val AntiqueGold = IconCircleGreen
val CalmSkyBlue = EmeraldSelected
val DeepNavyInk = TextPrimaryWhite
val SoftSkyWash = EmeraldSelected
val SkyBlueDarkPrimary = EmeraldBorderBase
val OnEmeraldText = TextPrimaryWhite

// Hero Prayer Card Gradients
val FajrTop = CardGradientStart
val FajrBottom = ScreenGradientBottom
val DhuhrTop = CardGradientStart
val DhuhrBottom = ScreenGradientBottom
val AsrTop = CardGradientStart
val AsrBottom = ScreenGradientBottom
val MaghribTop = CardGradientStart
val MaghribBottom = ScreenGradientBottom
val IshaTop = CardGradientStart
val IshaBottom = ScreenGradientBottom

// Semantic Status
val EmeraldAligned = Color(0xFF6AB07A)
val EmeraldAlignedDark = Color(0xFF6AB07A)
val SoftCoralError = Color(0xFFF08C85)
val SoftCoralErrorDark = Color(0xFFF08C85)
