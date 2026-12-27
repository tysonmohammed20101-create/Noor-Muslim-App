package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AyahEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadedSurahEntity
import com.example.data.local.ReciterEntity
import com.example.data.local.SurahEntity
import com.example.data.remote.EditionDto
import com.example.domain.model.AppLanguage
import com.example.domain.model.QuranPreferences
import com.example.domain.model.QuranReadingTheme
import com.example.domain.prayer.PrayerTimeEngine
import com.example.domain.quran.QuranDisplayHelper
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.ui.components.EmeraldCircleIcon
import com.example.ui.components.LocalReduceMotion
import com.example.ui.components.MushafPaperTexture
import com.example.ui.components.PureWhiteIcon
import com.example.ui.components.pressScale
import com.example.ui.state.QuranPlaybackState
import com.example.ui.theme.AppScreenBackgroundBrush
import com.example.ui.theme.CardGradientEnd
import com.example.ui.theme.CardSurfaceBrush
import com.example.ui.theme.DeepestEmerald
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.EmeraldSelected
import com.example.ui.theme.QuranUthmaniFontFamily
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint
import com.example.ui.theme.fontFamilyForLanguage
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReaderScreen(
    surah: SurahEntity?,
    ayahs: List<AyahEntity>,
    initialAyahInSurah: Int,
    bookmarks: List<BookmarkEntity>,
    reciters: List<ReciterEntity>,
    downloadedSurahs: List<DownloadedSurahEntity>,
    prefs: QuranPreferences,
    useEasternDigits: Boolean,
    effectiveLanguageTag: String,
    playback: QuranPlaybackState,
    translationEditions: List<EditionDto>,
    isLoadingTranslation: Boolean,
    translationError: String?,
    onLoadTranslations: () -> Unit,
    onSelectTranslation: (String, String) -> Unit,
    onDisableTranslation: () -> Unit,
    onBack: () -> Unit,
    onToggleBookmark: (AyahEntity, String, Boolean) -> Unit,
    onSaveLastRead: (Int, Int) -> Unit,
    onUpdateFontSize: (Float) -> Unit,
    onUpdateLineSpacing: (Float) -> Unit,
    onUpdateTheme: (QuranReadingTheme) -> Unit,
    onUpdateKeepScreenOn: (Boolean) -> Unit,
    onUpdatePageView: (Boolean) -> Unit,
    onSelectReciter: (String) -> Unit,
    onRefreshReciters: () -> Unit,
    onPlaySurah: (Int, Int, String) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleRepeat: () -> Unit,
    onCycleSpeed: () -> Unit,
    onSleepTimer: (Int) -> Unit,
    onDownloadSurahAudio: (Int) -> Unit,
    onDeleteSurahAudio: (String, Int) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val view = LocalView.current
    DisposableEffect(prefs.keepScreenOn) {
        view.keepScreenOn = prefs.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showReciterSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showTranslationSheet by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val bookmarkedIds = remember(bookmarks) { bookmarks.map { it.numberGlobal }.toSet() }
    val surahNum = surah?.number ?: 1
    val showBismillahHeader = QuranDisplayHelper.shouldShowBismillahHeader(surahNum)
    val surahLabel = stringResource(R.string.surah_label)
    val shareTitle = stringResource(R.string.share_ayah_title)
    val surahName = surah?.nameArabic ?: "$surahLabel ${PrayerTimeEngine.formatNumber(surahNum, useEasternDigits)}"
    val isDownloaded = downloadedSurahs.any {
        it.surahNumber == surahNum && it.edition == prefs.selectedReciterEdition
    }
    val downloadedEntry = downloadedSurahs.firstOrNull {
        it.surahNumber == surahNum && it.edition == prefs.selectedReciterEdition
    }

    val reduceMotion = LocalReduceMotion.current
    val headerOffset = if (showBismillahHeader) 1 else 0

    // الانتقال إلى الآية المحددة عند فتح السورة
    LaunchedEffect(ayahs.size, initialAyahInSurah, showBismillahHeader) {
        if (ayahs.isNotEmpty() && initialAyahInSurah > 1) {
            val targetIdx = (initialAyahInSurah - 1).coerceIn(0, ayahs.lastIndex) + headerOffset
            listState.scrollToItem(targetIdx)
        }
    }

    // تمرير تلقائي إلى الآية التي تُتلى الآن (مع حساب سطر البسملة)
    LaunchedEffect(playback.activeGlobalAyahNumber, playback.activeSurahNumber, showBismillahHeader) {
        if (playback.activeSurahNumber == surahNum && playback.activeAyahIndex in ayahs.indices) {
            val targetIdx = playback.activeAyahIndex + headerOffset
            if (reduceMotion) {
                listState.scrollToItem(targetIdx)
            } else {
                listState.animateScrollToItem(targetIdx)
            }
        }
    }

    // All themes use the requested deep emerald gradient palette (no parchment/beige)
    val palette = ReaderPalette(
        card = CardGradientEnd,
        ink = TextPrimaryWhite,
        secondary = TextSecondaryMint,
        primary = EmeraldBorderBase,
        divider = EmeraldBorderSoft,
        activeWash = EmeraldSelected
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppScreenBackgroundBrush)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardSurfaceBrush)
                ) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = TextPrimaryWhite,
                            navigationIconContentColor = TextPrimaryWhite,
                            actionIconContentColor = TextPrimaryWhite
                        ),
                        navigationIcon = {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
                                PureWhiteIcon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.back),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = surahName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimaryWhite
                                )
                            surah?.let {
                                val countText = PrayerTimeEngine.formatNumber(it.numberOfAyahs, useEasternDigits)
                                val ayahCountLabel = pluralStringResource(
                                    R.plurals.ayah_count,
                                    it.numberOfAyahs,
                                    countText
                                )
                                Text(
                                    text = "${it.revelationType} • $ayahCountLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondaryMint
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                onLoadTranslations()
                                showTranslationSheet = true
                            },
                            modifier = Modifier.testTag("reader_translation_button")
                        ) {
                            PureWhiteIcon(
                                Icons.Outlined.Translate,
                                contentDescription = stringResource(R.string.quran_translation_title),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (isDownloaded) {
                                    onDeleteSurahAudio(prefs.selectedReciterEdition, surahNum)
                                } else {
                                    onDownloadSurahAudio(surahNum)
                                }
                            }
                        ) {
                            PureWhiteIcon(
                                imageVector = if (isDownloaded) Icons.Outlined.DeleteOutline else Icons.Outlined.CloudDownload,
                                contentDescription = if (isDownloaded) stringResource(R.string.quran_delete_audio)
                                else stringResource(R.string.quran_download_surah),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(onClick = { showReciterSheet = true }) {
                            PureWhiteIcon(
                                Icons.Outlined.GraphicEq,
                                contentDescription = stringResource(R.string.quran_reciters),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(onClick = { showSettingsSheet = true }) {
                            PureWhiteIcon(
                                Icons.Outlined.FormatSize,
                                contentDescription = stringResource(R.string.quran_font_size),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                )
                HorizontalDivider(color = EmeraldBorderSoft, thickness = 0.8.dp)
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepestEmerald)
            ) {
                HorizontalDivider(color = EmeraldBorderSoft, thickness = 0.8.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onSkipPrevious) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.quran_prev_ayah),
                            circleSize = 36.dp,
                            iconSize = 20.dp
                        )
                    }
                    val playInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            if (playback.activeSurahNumber == surahNum) {
                                onTogglePlayPause()
                            } else {
                                onPlaySurah(surahNum, 0, surahName)
                            }
                        },
                        interactionSource = playInteraction,
                        modifier = Modifier
                            .pressScale(playInteraction)
                            .testTag("reader_play_pause_button")
                    ) {
                        val playingThis = playback.isPlaying && playback.activeSurahNumber == surahNum
                        EmeraldCircleIcon(
                            imageVector = if (playingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.quran_play_audio),
                            circleSize = 46.dp,
                            iconSize = 28.dp
                        )
                    }
                    IconButton(onClick = onSkipNext) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.quran_next_ayah),
                            circleSize = 36.dp,
                            iconSize = 20.dp
                        )
                    }
                    IconButton(onClick = onToggleRepeat) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Rounded.RepeatOne,
                            contentDescription = stringResource(R.string.quran_repeat_ayah),
                            circleSize = 36.dp,
                            iconSize = 20.dp,
                            circleAlpha = if (playback.repeatAyah) 1f else 0.45f
                        )
                    }
                    TextButton(onClick = onCycleSpeed) {
                        Text(
                            text = PrayerTimeEngine.formatDigits("${playback.speed}×", useEasternDigits),
                            color = TextPrimaryWhite,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    IconButton(onClick = { showSleepSheet = true }) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = stringResource(R.string.quran_sleep_timer),
                            circleSize = 36.dp,
                            iconSize = 20.dp,
                            circleAlpha = if (playback.sleepMinutesRemaining > 0) 1f else 0.45f
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .pointerInput(prefs.fontSizeSp) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            onUpdateFontSize((prefs.fontSizeSp * zoom).coerceIn(26f, 60f))
                        }
                    }
                }
        ) {
            MushafPaperTexture(tint = EmeraldBorderBase)
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(if (prefs.pageViewMode) 0.dp else 12.dp)
            ) {
                // البسملة وحدها في سطر مستقل في المنتصف لكل السور عدا الفاتحة (١) والتوبة (٩)
                if (showBismillahHeader) {
                    item(key = "bismillah_header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CardSurfaceBrush, RoundedCornerShape(18.dp))
                                    .border(1.dp, EmeraldBorderSoft, RoundedCornerShape(18.dp))
                            ) {
                                Text(
                                    text = QuranDisplayHelper.BISMILLAH_DISPLAY,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = QuranUthmaniFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = prefs.fontSizeSp.coerceIn(26f, 60f).sp,
                                        lineHeight = (prefs.fontSizeSp.coerceIn(26f, 60f) * prefs.lineSpacingMultiplier).sp,
                                        letterSpacing = 0.sp
                                    ),
                                    color = TextPrimaryWhite,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp)
                                )
                            }
                        }
                    }
                }

                if (downloadedEntry != null) {
                    item(key = "offline_audio_badge") {
                        val sizeMb = PrayerTimeEngine.formatDigits(
                            String.format(Locale.US, "%.2f", downloadedEntry.sizeBytes / (1024.0 * 1024.0)),
                            useEasternDigits
                        )
                        Text(
                            text = stringResource(R.string.offline_audio_ready, sizeMb),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // كل آية في سطر مستقل دائمًا في كلا الوضعين — لا تظهر آيتان في سطر واحد أبدًا
                itemsIndexed(ayahs, key = { _, a -> a.numberGlobal }) { index, ayah ->
                    val displayText = remember(surahNum, ayah.numberInSurah, ayah.textUthmani) {
                        QuranDisplayHelper.stripLeadingBismillahForDisplay(
                            surahNumber = surahNum,
                            numberInSurah = ayah.numberInSurah,
                            textUthmani = ayah.textUthmani
                        )
                    }
                    val isPlayingThisAyah = playback.activeSurahNumber == surahNum &&
                        playback.activeGlobalAyahNumber == ayah.numberGlobal
                    val isBookmarked = ayah.numberGlobal in bookmarkedIds
                    val ayahNumText = PrayerTimeEngine.formatNumber(ayah.numberInSurah, useEasternDigits)

                    val animatedBgColor by animateColorAsState(
                        targetValue = if (isPlayingThisAyah) palette.activeWash else palette.card,
                        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 260),
                        label = "ayahPlayingBg"
                    )

                    if (prefs.pageViewMode) {
                        // وضع القراءة المبسطة: خلفية زمردية متدرجة، كل آية في سطر مستقل بفاصل خفيف
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = if (isPlayingThisAyah) animatedBgColor else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onSaveLastRead(ayah.surahNumber, ayah.numberInSurah)
                                    onPlaySurah(surahNum, index, surahName)
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = "$displayText ﴿$ayahNumText﴾",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = QuranUthmaniFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = prefs.fontSizeSp.coerceIn(26f, 60f).sp,
                                        lineHeight = (prefs.fontSizeSp.coerceIn(26f, 60f) * prefs.lineSpacingMultiplier).sp,
                                        letterSpacing = 0.sp
                                    ),
                                    color = TextPrimaryWhite,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (prefs.showTranslation && ayah.translationEdition == prefs.selectedTranslationEdition && !ayah.translationText.isNullOrBlank()) {
                                val trLang = prefs.selectedTranslationEdition.substringBefore('.')
                                val trDir = if (AppLanguage.isRtl(trLang)) LayoutDirection.Rtl else LayoutDirection.Ltr
                                CompositionLocalProvider(LocalLayoutDirection provides trDir) {
                                    Text(
                                        text = ayah.translationText,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = fontFamilyForLanguage(trLang),
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = palette.secondary,
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(
                            color = palette.divider,
                            thickness = 0.75.dp,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    } else {
                        // وضع البطاقات مع أزرار التفاعل: كل آية في بطاقة مستقلة تبدأ بسطر جديد
                        val juzText = stringResource(
                            R.string.juz_label,
                            PrayerTimeEngine.formatNumber(ayah.juz, useEasternDigits)
                        )
                        val pageText = stringResource(
                            R.string.page_label,
                            PrayerTimeEngine.formatNumber(ayah.page, useEasternDigits)
                        )
                        val ayahBadgeText = stringResource(R.string.ayah_label, ayahNumText)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = if (isPlayingThisAyah) {
                                        androidx.compose.ui.graphics.Brush.linearGradient(
                                            listOf(animatedBgColor, animatedBgColor)
                                        )
                                    } else CardSurfaceBrush,
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .border(
                                    width = if (isPlayingThisAyah) 1.4.dp else 0.8.dp,
                                    color = if (isPlayingThisAyah) EmeraldBorderBase else palette.divider,
                                    shape = RoundedCornerShape(18.dp)
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "$ayahBadgeText  •  $juzText  •  $pageText",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.secondary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        IconButton(onClick = {
                                            onSaveLastRead(ayah.surahNumber, ayah.numberInSurah)
                                            onPlaySurah(surahNum, index, surahName)
                                        }) {
                                            EmeraldCircleIcon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = stringResource(R.string.quran_play_audio),
                                                circleSize = 34.dp,
                                                iconSize = 18.dp
                                            )
                                        }
                                        IconButton(onClick = {
                                            onToggleBookmark(ayah, surahName, isBookmarked)
                                        }) {
                                            EmeraldCircleIcon(
                                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark
                                                else Icons.Outlined.BookmarkBorder,
                                                contentDescription = stringResource(R.string.quran_bookmark),
                                                circleSize = 34.dp,
                                                iconSize = 18.dp
                                            )
                                        }
                                        IconButton(onClick = {
                                            copyAyah(context, surahName, displayText, ayah.numberInSurah, useEasternDigits)
                                            copiedNotice = true
                                        }) {
                                            EmeraldCircleIcon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = stringResource(R.string.quran_copy),
                                                circleSize = 34.dp,
                                                iconSize = 18.dp
                                            )
                                        }
                                        IconButton(onClick = {
                                            shareAyah(context, surahName, displayText, ayah.numberInSurah, useEasternDigits, shareTitle)
                                        }) {
                                            EmeraldCircleIcon(
                                                imageVector = Icons.Outlined.Share,
                                                contentDescription = stringResource(R.string.quran_share),
                                                circleSize = 34.dp,
                                                iconSize = 18.dp
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = palette.divider, thickness = 0.6.dp)

                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = "$displayText ﴿$ayahNumText﴾",
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontFamily = QuranUthmaniFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = prefs.fontSizeSp.coerceIn(26f, 60f).sp,
                                            lineHeight = (prefs.fontSizeSp.coerceIn(26f, 60f) * prefs.lineSpacingMultiplier).sp,
                                            letterSpacing = 0.sp
                                        ),
                                        color = TextPrimaryWhite,
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    )
                                }
                                if (prefs.showTranslation && ayah.translationEdition == prefs.selectedTranslationEdition && !ayah.translationText.isNullOrBlank()) {
                                    val trLang = prefs.selectedTranslationEdition.substringBefore('.')
                                    val trDir = if (AppLanguage.isRtl(trLang)) LayoutDirection.Rtl else LayoutDirection.Ltr
                                    HorizontalDivider(color = palette.divider.copy(alpha = 0.65f), thickness = 0.5.dp)
                                    CompositionLocalProvider(LocalLayoutDirection provides trDir) {
                                        Text(
                                            text = ayah.translationText,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = fontFamilyForLanguage(trLang),
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = palette.secondary,
                                            textAlign = TextAlign.Start,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "reader_footer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (prefs.showTranslation && prefs.selectedTranslationName.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.quran_translator_credit, prefs.selectedTranslationName),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.primary,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = stringResource(R.string.quran_audio_attribution),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.ink.copy(alpha = 0.65f),
                            textAlign = TextAlign.Center
                        )
                        if (copiedNotice) {
                            Text(
                                text = stringResource(R.string.quran_copied),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primary
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            containerColor = CardGradientEnd,
            contentColor = TextPrimaryWhite,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.reading_preferences), style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !prefs.pageViewMode,
                        onClick = { onUpdatePageView(false) },
                        label = { Text(stringResource(R.string.quran_ayah_view)) }
                    )
                    FilterChip(
                        selected = prefs.pageViewMode,
                        onClick = { onUpdatePageView(true) },
                        label = { Text(stringResource(R.string.quran_page_view)) }
                    )
                }
                val fontSizeText = PrayerTimeEngine.formatNumber(prefs.fontSizeSp.toInt(), useEasternDigits)
                Text("${stringResource(R.string.quran_font_size)}: $fontSizeText", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = prefs.fontSizeSp.coerceIn(26f, 60f),
                    onValueChange = onUpdateFontSize,
                    valueRange = 26f..60f
                )
                val lineSpacingText = PrayerTimeEngine.formatDigits(
                    String.format(Locale.US, "%.1f", prefs.lineSpacingMultiplier),
                    useEasternDigits
                )
                Text("${stringResource(R.string.quran_line_spacing)}: $lineSpacingText×", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = prefs.lineSpacingMultiplier.coerceIn(1.5f, 2.6f),
                    onValueChange = onUpdateLineSpacing,
                    valueRange = 1.5f..2.6f
                )
                Row(
                    modifier = Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuranReadingTheme.entries.forEach { t ->
                        FilterChip(
                            selected = prefs.readingTheme == t,
                            onClick = { onUpdateTheme(t) },
                            label = { Text(stringResource(t.labelRes)) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.quran_keep_screen_on), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = prefs.keepScreenOn, onCheckedChange = onUpdateKeepScreenOn)
                }
            }
        }
    }

    if (showReciterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReciterSheet = false },
            containerColor = CardGradientEnd,
            contentColor = TextPrimaryWhite,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.quran_reciters), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onRefreshReciters) {
                        Text(stringResource(R.string.refresh))
                    }
                }
                if (reciters.isEmpty()) {
                    Text(
                        text = stringResource(R.string.quran_reciters_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(320.dp)) {
                        itemsIndexed(reciters, key = { _, r -> r.identifier }) { _, reciter ->
                            val selected = reciter.identifier == prefs.selectedReciterEdition
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectReciter(reciter.identifier)
                                        showReciterSheet = false
                                    }
                                    .padding(vertical = 14.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = reciter.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }

    if (showSleepSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepSheet = false },
            containerColor = CardGradientEnd,
            contentColor = TextPrimaryWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.quran_sleep_timer), style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 15, 30, 60).forEach { mins ->
                        val label = if (mins == 0) {
                            stringResource(R.string.sleep_off)
                        } else {
                            stringResource(
                                R.string.sleep_minutes,
                                PrayerTimeEngine.formatNumber(mins, useEasternDigits)
                            )
                        }
                        FilterChip(
                            selected = playback.sleepMinutesRemaining == mins,
                            onClick = {
                                onSleepTimer(mins)
                                showSleepSheet = false
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    }

    if (showTranslationSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTranslationSheet = false },
            containerColor = CardGradientEnd,
            contentColor = TextPrimaryWhite,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.quran_translation_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    text = stringResource(R.string.quran_translation_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDisableTranslation()
                            showTranslationSheet = false
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.quran_translation_off),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (!prefs.showTranslation) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (!prefs.showTranslation) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            circleSize = 28.dp,
                            iconSize = 16.dp
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (isLoadingTranslation) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text(
                            text = "  ${stringResource(R.string.loading)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else if (translationError != null) {
                    Text(
                        text = translationError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = onLoadTranslations) {
                        Text(stringResource(R.string.retry))
                    }
                } else {
                    val sortedEditions = remember(translationEditions, effectiveLanguageTag) {
                        translationEditions.sortedByDescending {
                            it.language.equals(effectiveLanguageTag, ignoreCase = true)
                        }
                    }
                    LazyColumn(modifier = Modifier.height(340.dp)) {
                        itemsIndexed(sortedEditions, key = { _, e -> e.identifier }) { _, ed ->
                            val selected = prefs.showTranslation && prefs.selectedTranslationEdition == ed.identifier
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectTranslation(ed.identifier, ed.englishName.ifBlank { ed.name })
                                        showTranslationSheet = false
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ed.englishName.ifBlank { ed.name },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${ed.language.uppercase(Locale.ROOT)} • ${ed.name}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    EmeraldCircleIcon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        circleSize = 28.dp,
                                        iconSize = 16.dp
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
}

private data class ReaderPalette(
    val card: Color,
    val ink: Color,
    val secondary: Color,
    val primary: Color,
    val divider: Color,
    val activeWash: Color
)

private fun copyAyah(
    context: Context,
    surahName: String,
    displayText: String,
    numberInSurah: Int,
    useEasternDigits: Boolean
) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val numText = PrayerTimeEngine.formatNumber(numberInSurah, useEasternDigits)
    val text = "$displayText ﴿$numText﴾\n— $surahName"
    cm.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.quran_title), text))
}

private fun shareAyah(
    context: Context,
    surahName: String,
    displayText: String,
    numberInSurah: Int,
    useEasternDigits: Boolean,
    chooserTitle: String
) {
    val numText = PrayerTimeEngine.formatNumber(numberInSurah, useEasternDigits)
    val text = "$displayText ﴿$numText﴾\n— $surahName"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}
