package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.ListeningAyahLine
import com.example.domain.prayer.PrayerTimeEngine
import com.example.domain.quran.QuranDisplayHelper
import com.example.ui.components.LocalReduceMotion
import com.example.ui.theme.CardSurfaceBrush
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.EmeraldSelected
import com.example.ui.theme.QuranUthmaniFontFamily
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint

/**
 * Mandatory single-line-per-ayah vertical viewer shown while listening to Quran recitations.
 * - Each ayah sits alone on its own independent row (never two ayahs on one line).
 * - Bismillah appears alone centered with no number for surahs 2..114 (excluding Surah 9),
 *   is Ayah 1 in Surah 1, and omitted in Surah 9.
 * - Concatenated Bismillah is separated strictly for display without altering letters/diacritics.
 * - Highlighting & auto-scroll ONLY occur when [activeAyahNumber] is non-null (verified timing).
 */
@Composable
fun ListeningAyahsPanel(
    surahNumber: Int,
    ayahs: List<ListeningAyahLine>,
    isLoading: Boolean,
    errorMessage: String?,
    hasVerifiedTiming: Boolean,
    activeAyahNumber: Int?,
    useEasternDigits: Boolean,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val reduceMotion = LocalReduceMotion.current
    val showBismillahHeader = QuranDisplayHelper.shouldShowBismillahHeader(surahNumber)
    val headerOffset = if (showBismillahHeader) 1 else 0

    LaunchedEffect(activeAyahNumber, hasVerifiedTiming, surahNumber, ayahs.size) {
        if (!hasVerifiedTiming || activeAyahNumber == null || ayahs.isEmpty()) return@LaunchedEffect
        val idx = ayahs.indexOfFirst { it.numberInSurah == activeAyahNumber }
        if (idx >= 0) {
            val target = idx + headerOffset
            if (reduceMotion) {
                listState.scrollToItem(target)
            } else {
                listState.animateScrollToItem(target)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("listening_ayahs_panel")
    ) {
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = TextPrimaryWhite)
                        Text(
                            text = stringResource(R.string.audio_ayahs_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryMint
                        )
                    }
                }
            }

            errorMessage != null && ayahs.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.audio_ayahs_load_failed),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondaryMint,
                        textAlign = TextAlign.Center
                    )
                }
            }

            else -> {
                if (!hasVerifiedTiming) {
                    Text(
                        text = stringResource(R.string.audio_ayahs_manual_scroll),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryMint,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("listening_ayahs_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    if (showBismillahHeader) {
                        item(key = "listening_bismillah_$surahNumber") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 12.dp)
                                    .background(CardSurfaceBrush, RoundedCornerShape(16.dp))
                                    .border(1.dp, EmeraldBorderSoft, RoundedCornerShape(16.dp))
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = QuranDisplayHelper.BISMILLAH_DISPLAY,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontFamily = QuranUthmaniFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 28.sp,
                                            lineHeight = 50.sp,
                                            letterSpacing = 0.sp
                                        ),
                                        color = TextPrimaryWhite,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }

                    items(ayahs, key = { "${surahNumber}_${it.numberInSurah}" }) { ayah ->
                        val displayText = remember(surahNumber, ayah.numberInSurah, ayah.textUthmani) {
                            QuranDisplayHelper.stripLeadingBismillahForDisplay(
                                surahNumber = surahNumber,
                                numberInSurah = ayah.numberInSurah,
                                textUthmani = ayah.textUthmani
                            )
                        }
                        val isActive = hasVerifiedTiming && activeAyahNumber == ayah.numberInSurah
                        val bgColor by animateColorAsState(
                            targetValue = if (isActive) EmeraldSelected else Color.Transparent,
                            animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220),
                            label = "listeningAyahHighlight"
                        )
                        val ayahNumText = PrayerTimeEngine.formatNumber(ayah.numberInSurah, useEasternDigits)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bgColor, RoundedCornerShape(12.dp))
                                .then(
                                    if (isActive) {
                                        Modifier.border(1.dp, EmeraldBorderBase, RoundedCornerShape(12.dp))
                                    } else Modifier
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = "$displayText ﴿$ayahNumText﴾",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = QuranUthmaniFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 27.sp,
                                        lineHeight = 49.sp,
                                        letterSpacing = 0.sp
                                    ),
                                    color = TextPrimaryWhite,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        HorizontalDivider(
                            color = EmeraldBorderSoft,
                            thickness = 0.6.dp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
