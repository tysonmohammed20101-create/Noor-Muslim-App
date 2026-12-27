package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Arabic UI: IBM Plex Sans Arabic bundled locally (SemiBold 600 & Bold 700; SIL OFL 1.1)
// Normal/Medium are mapped to SemiBold so no thin or regular strokes ever appear.
val IbmPlexSansArabicFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold)
)

// Noto fonts bundled locally at SemiBold (600) for languages not covered by IBM Plex Sans Arabic
val NotoSansFontFamily = FontFamily(
    Font(R.font.noto_sans_semibold, FontWeight.Normal),
    Font(R.font.noto_sans_semibold, FontWeight.Medium),
    Font(R.font.noto_sans_semibold, FontWeight.SemiBold),
    Font(R.font.noto_sans_semibold, FontWeight.Bold)
)

val NotoSansArabicFontFamily = FontFamily(
    Font(R.font.noto_sans_arabic_semibold, FontWeight.Normal),
    Font(R.font.noto_sans_arabic_semibold, FontWeight.Medium),
    Font(R.font.noto_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.noto_sans_arabic_semibold, FontWeight.Bold)
)

val NotoSansDevanagariFontFamily = FontFamily(
    Font(R.font.noto_sans_devanagari_semibold, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari_semibold, FontWeight.Medium),
    Font(R.font.noto_sans_devanagari_semibold, FontWeight.SemiBold),
    Font(R.font.noto_sans_devanagari_semibold, FontWeight.Bold)
)

val NotoSansBengaliFontFamily = FontFamily(
    Font(R.font.noto_sans_bengali_semibold, FontWeight.Normal),
    Font(R.font.noto_sans_bengali_semibold, FontWeight.Medium),
    Font(R.font.noto_sans_bengali_semibold, FontWeight.SemiBold),
    Font(R.font.noto_sans_bengali_semibold, FontWeight.Bold)
)

// Quran Uthmani Arabic text: ALWAYS Scheherazade New Bold so Mushaf marks render accurately
val QuranUthmaniFontFamily = FontFamily(
    Font(R.font.scheherazade_new_bold, FontWeight.Normal),
    Font(R.font.scheherazade_new_bold, FontWeight.Medium),
    Font(R.font.scheherazade_new_bold, FontWeight.SemiBold),
    Font(R.font.scheherazade_new_bold, FontWeight.Bold)
)

val AmiriFontFamily = QuranUthmaniFontFamily

/**
 * Selects the optimal bundled font family for each supported language:
 * - Arabic (ar): IBM Plex Sans Arabic (SemiBold 600 / Bold 700)
 * - Urdu / Persian (ur, fa): Noto Sans Arabic (SemiBold 600)
 * - Hindi (hi): Noto Sans Devanagari (SemiBold 600)
 * - Bengali (bn): Noto Sans Bengali (SemiBold 600)
 * - Chinese / Japanese / Korean (zh, ja, ko): system SansSerif (full Noto CJK coverage)
 * - Latin & Cyrillic languages: Noto Sans (SemiBold 600)
 */
fun fontFamilyForLanguage(languageTag: String): FontFamily {
    val lang = languageTag.substringBefore('-').lowercase()
    return when (lang) {
        "ar" -> IbmPlexSansArabicFontFamily
        "ur", "fa" -> NotoSansArabicFontFamily
        "hi" -> NotoSansDevanagariFontFamily
        "bn" -> NotoSansBengaliFontFamily
        "zh", "ja", "ko" -> FontFamily.SansSerif
        else -> NotoSansFontFamily
    }
}

fun buildAppTypography(languageTag: String): Typography {
    val lang = languageTag.substringBefore('-').lowercase()
    val uiFont = fontFamilyForLanguage(languageTag)
    val headingWeight = if (lang == "ar") FontWeight.Bold else FontWeight.SemiBold
    val bodyWeight = FontWeight.SemiBold

    return Typography(
        displayLarge = TextStyle(
            fontFamily = uiFont,
            fontWeight = headingWeight,
            fontSize = 44.sp,
            lineHeight = 52.sp,
            letterSpacing = 0.sp
        ),
        displayMedium = TextStyle(
            fontFamily = uiFont,
            fontWeight = headingWeight,
            fontSize = 34.sp,
            lineHeight = 42.sp,
            letterSpacing = 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = uiFont,
            fontWeight = headingWeight,
            fontSize = 26.sp,
            lineHeight = 35.sp,
            letterSpacing = 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = uiFont,
            fontWeight = headingWeight,
            fontSize = 26.sp,
            lineHeight = 35.sp,
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = uiFont,
            fontWeight = headingWeight,
            fontSize = 22.sp,
            lineHeight = 30.sp,
            letterSpacing = 0.sp
        ),
        titleSmall = TextStyle(
            fontFamily = uiFont,
            fontWeight = headingWeight,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = uiFont,
            fontWeight = bodyWeight,
            fontSize = 20.sp,
            lineHeight = 29.sp,
            letterSpacing = 0.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = uiFont,
            fontWeight = bodyWeight,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.sp
        ),
        labelLarge = TextStyle(
            fontFamily = uiFont,
            fontWeight = bodyWeight,
            fontSize = 20.sp,
            lineHeight = 27.sp,
            letterSpacing = 0.sp
        ),
        labelMedium = TextStyle(
            fontFamily = uiFont,
            fontWeight = bodyWeight,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = 0.sp
        ),
        labelSmall = TextStyle(
            fontFamily = uiFont,
            fontWeight = bodyWeight,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = 0.sp
        )
    )
}

val NoorTypography = buildAppTypography("ar")
