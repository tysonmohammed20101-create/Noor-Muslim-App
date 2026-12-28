package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AyahEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.SurahEntity
import com.example.domain.model.QuranPreferences
import com.example.domain.prayer.PrayerTimeEngine
import com.example.ui.components.AyahNumberMedallion
import com.example.ui.components.EmeraldCircleIcon
import com.example.ui.components.EmeraldGradientButton
import com.example.ui.components.EmeraldGradientCard
import com.example.ui.components.LocalIsScrolling
import com.example.ui.components.MorningSunriseBackground
import com.example.ui.components.PureWhiteIcon
import com.example.ui.components.QuranHeaderArtwork
import com.example.ui.components.pressScale
import com.example.ui.theme.AppScreenBackgroundBrush
import com.example.ui.theme.CardGradientEnd
import com.example.ui.theme.CardGradientStart
import com.example.ui.theme.EmeraldAligned
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.QuranUthmaniFontFamily
import com.example.ui.theme.RamadanGold
import com.example.ui.theme.RamadanGoldBorder
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint

@Composable
fun QuranScreen(
    surahs: List<SurahEntity>,
    juzNumbers: List<Int>,
    bookmarks: List<BookmarkEntity>,
    prefs: QuranPreferences,
    useEasternDigits: Boolean,
    isVerified: Boolean,
    isDownloading: Boolean,
    downloadProgress: Int,
    errorMessage: String?,
    searchResults: List<AyahEntity>,
    lastMushafPage: Int,
    onOpenAudioReciters: () -> Unit,
    onOpenPrintedMushaf: (Int) -> Unit,
    onDownloadQuran: () -> Unit,
    onSearch: (String) -> Unit,
    onOpenSurah: (Int, Int) -> Unit,
    onDeleteBookmark: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_quran_header)
    } else null

    val listState = rememberLazyListState()
    val isScrolling by remember { derivedStateOf { listState.isScrollInProgress } }

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        CompositionLocalProvider(LocalIsScrolling provides isScrolling) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .testTag("quran_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 160.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(1.4.dp, RamadanGoldBorder, RoundedCornerShape(24.dp))
                    ) {
                        QuranHeaderArtwork(
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.CenterStart)
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.quran_title),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = 34.sp,
                                    lineHeight = 42.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TextPrimaryWhite
                            )
                            if (surahs.isNotEmpty()) {
                                val lastSurah = surahs.firstOrNull { it.number == prefs.lastReadSurahNumber }
                                val ayahNumText = PrayerTimeEngine.formatNumber(prefs.lastReadAyahInSurah, useEasternDigits)
                                val continueInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = { onOpenSurah(prefs.lastReadSurahNumber, prefs.lastReadAyahInSurah) },
                                    interactionSource = continueInteraction,
                                    shape = RoundedCornerShape(50),
                                    color = Color.Black.copy(alpha = 0.24f),
                                    modifier = Modifier
                                        .pressScale(continueInteraction)
                                        .testTag("continue_reading_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        EmeraldCircleIcon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            circleSize = 30.dp,
                                            iconSize = 18.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${stringResource(R.string.quran_continue_reading)}: ${lastSurah?.nameArabic ?: "سورة الفاتحة"} ($ayahNumText)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimaryWhite
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

            // Two large cards: قرآن كريم (Listening) & قرآن مطبوع (604-page Madani Mushaf)
            item {
                Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val audioInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .pressScale(audioInteraction)
                                .clip(RoundedCornerShape(22.dp))
                                .border(1.2.dp, RamadanGoldBorder, RoundedCornerShape(22.dp))
                                .clickable(
                                    interactionSource = audioInteraction,
                                    indication = androidx.compose.material3.ripple(),
                                    onClick = onOpenAudioReciters
                                )
                                .testTag("quran_card_audio")
                        ) {
                            MorningSunriseBackground(
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(Color(0xFF0A2B25).copy(alpha = 0.48f))
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                EmeraldCircleIcon(
                                    imageVector = Icons.Outlined.Headphones,
                                    contentDescription = stringResource(R.string.quran_audio_card_title),
                                    circleSize = 58.dp,
                                    iconSize = 30.dp
                                )
                                Text(
                                    text = stringResource(R.string.quran_audio_card_title),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimaryWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.quran_audio_card_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondaryMint,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val printedInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .pressScale(printedInteraction)
                                .clip(RoundedCornerShape(22.dp))
                                .border(1.2.dp, RamadanGoldBorder, RoundedCornerShape(22.dp))
                                .clickable(
                                    interactionSource = printedInteraction,
                                    indication = androidx.compose.material3.ripple(),
                                    onClick = { onOpenPrintedMushaf(lastMushafPage) }
                                )
                                .testTag("quran_card_printed")
                        ) {
                            MorningSunriseBackground(
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(Color(0xFF0A2B25).copy(alpha = 0.48f))
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.Center)
                                    .padding(horizontal = 14.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                            ) {
                                EmeraldCircleIcon(
                                    imageVector = Icons.Outlined.MenuBook,
                                    contentDescription = stringResource(R.string.quran_printed_card_title),
                                    circleSize = 58.dp,
                                    iconSize = 30.dp
                                )
                                Text(
                                    text = stringResource(R.string.quran_printed_card_title),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimaryWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

            // Section header for optional ayah-by-ayah text reader
            item {
                Column(
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.quran_ayah_mode_option),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimaryWhite
                    )
                    Text(
                        text = stringResource(R.string.quran_ayah_mode_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryMint
                    )
                }
            }

        if (surahs.isEmpty() || !isVerified || isDownloading) {
            item {
                EmeraldGradientCard(shape = RoundedCornerShape(20.dp)) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                EmeraldCircleIcon(
                                    imageVector = Icons.Outlined.CloudDownload,
                                    contentDescription = null,
                                    circleSize = 38.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.quran_download_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimaryWhite
                                )
                            }
                            Text(
                                text = stringResource(R.string.quran_download_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryMint
                            )
                            errorMessage?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            if (isDownloading) {
                                LinearProgressIndicator(
                                    progress = { downloadProgress / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                )
                                Text(
                                    text = stringResource(
                                        R.string.quran_downloading,
                                        PrayerTimeEngine.formatNumber(downloadProgress, useEasternDigits)
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldBorderBase
                                )
                            } else {
                                EmeraldGradientButton(
                                    onClick = onDownloadQuran,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("download_quran_button")
                                ) {
                                    Text(
                                        stringResource(R.string.quran_download_btn),
                                        color = TextPrimaryWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
        } else {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(EmeraldAligned)
                            .padding(3.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.quran_verified),
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldAligned
                    )
                }
            }
        }

        if (surahs.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        onSearch(it)
                    },
                    placeholder = { Text(stringResource(R.string.quran_search_hint)) },
                    leadingIcon = {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            circleSize = 32.dp,
                            iconSize = 18.dp
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran_search_input")
                )
            }
        }

        if (searchQuery.trim().length >= 2) {
            items(searchResults, key = { it.numberGlobal }) { ayah ->
                val surah = surahs.firstOrNull { it.number == ayah.surahNumber }
                val ayahNumText = PrayerTimeEngine.formatNumber(ayah.numberInSurah, useEasternDigits)
                EmeraldGradientCard(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.clickable { onOpenSurah(ayah.surahNumber, ayah.numberInSurah) }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${surah?.nameArabic ?: ""} • ${stringResource(R.string.ayah_label, ayahNumText)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondaryMint
                        )
                        Text(
                            text = ayah.textUthmani,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = QuranUthmaniFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextPrimaryWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else if (surahs.isNotEmpty()) {
            item {
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = TextPrimaryWhite
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringResource(R.string.tab_surahs)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringResource(R.string.tab_juz)) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text(stringResource(R.string.tab_bookmarks)) }
                    )
                }
            }

            when (selectedTab) {
                0 -> items(surahs, key = { it.number }) { surah ->
                    SurahRow(
                        surah = surah,
                        useEasternDigits = useEasternDigits,
                        onClick = { onOpenSurah(surah.number, 1) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                }
                1 -> items(juzNumbers.ifEmpty { (1..30).toList() }, key = { it }) { juz ->
                    val approximateSurah = juzStartSurah(juz)
                    val juzText = PrayerTimeEngine.formatNumber(juz, useEasternDigits)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenSurah(approximateSurah, 1) }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            AyahNumberMedallion(modifier = Modifier.fillMaxSize())
                            Text(juzText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.juz_label, juzText), style = MaterialTheme.typography.titleMedium)
                            val surah = surahs.firstOrNull { it.number == approximateSurah }
                            Text(
                                text = surah?.nameArabic ?: "",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = QuranUthmaniFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = null,
                            circleSize = 36.dp,
                            iconSize = 20.dp
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                }
                2 -> {
                    if (bookmarks.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                EmeraldCircleIcon(
                                    imageVector = Icons.Outlined.BookmarkBorder,
                                    contentDescription = null,
                                    circleSize = 56.dp,
                                    iconSize = 30.dp
                                )
                                Text(
                                    text = stringResource(R.string.no_bookmarks_yet),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(bookmarks, key = { it.numberGlobal }) { bm ->
                            val ayahText = PrayerTimeEngine.formatNumber(bm.numberInSurah, useEasternDigits)
                            EmeraldGradientCard(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.clickable { onOpenSurah(bm.surahNumber, bm.numberInSurah) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${bm.surahName} • ${stringResource(R.string.ayah_label, ayahText)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextSecondaryMint
                                        )
                                        Text(
                                            text = bm.snippet,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = QuranUthmaniFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = TextPrimaryWhite,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onDeleteBookmark(bm.numberGlobal) }) {
                                        EmeraldCircleIcon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = stringResource(R.string.quran_delete_bookmark),
                                            circleSize = 34.dp,
                                            iconSize = 18.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
    }
}

@Composable
private fun SurahRow(surah: SurahEntity, useEasternDigits: Boolean, onClick: () -> Unit) {
    val numText = PrayerTimeEngine.formatNumber(surah.number, useEasternDigits)
    val countText = PrayerTimeEngine.formatNumber(surah.numberOfAyahs, useEasternDigits)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .testTag("surah_row_${surah.number}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            AyahNumberMedallion(modifier = Modifier.fillMaxSize(), strokeColor = EmeraldBorderBase)
            Text(
                text = numText,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimaryWhite
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = surah.nameArabic,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = QuranUthmaniFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = TextPrimaryWhite
            )
            Text(
                text = "${surah.revelationType} • ${pluralStringResource(R.plurals.ayah_count, surah.numberOfAyahs, countText)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryMint
            )
        }
    }
}

private fun juzStartSurah(juz: Int): Int = when (juz) {
    1 -> 1; 2 -> 2; 3 -> 2; 4 -> 3; 5 -> 4; 6 -> 4; 7 -> 5; 8 -> 6; 9 -> 7; 10 -> 8
    11 -> 9; 12 -> 11; 13 -> 12; 14 -> 15; 15 -> 17; 16 -> 18; 17 -> 21; 18 -> 23
    19 -> 25; 20 -> 27; 21 -> 29; 22 -> 33; 23 -> 36; 24 -> 39; 25 -> 41; 26 -> 46
    27 -> 51; 28 -> 58; 29 -> 67; else -> 78
}
