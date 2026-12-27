package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.domain.model.AdhanMode
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.ui.components.EmeraldCircleIcon
import com.example.ui.components.IslamicGeometricWatermark
import com.example.ui.components.LocalReduceMotion
import com.example.ui.components.pressScale
import com.example.ui.components.rememberReduceMotion
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuranReaderScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.state.NoorViewModel
import com.example.ui.state.QuranViewModel
import com.example.ui.theme.AppScreenBackgroundBrush
import com.example.ui.theme.DeepestEmerald
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.NoorTheme
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint
import kotlinx.coroutines.delay
import java.util.Locale

private enum class NoorTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    QURAN("quran", R.string.nav_quran, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    QIBLA("qibla", R.string.nav_qibla, Icons.Rounded.Explore, Icons.Outlined.Explore),
    MORE("more", R.string.nav_more, Icons.Rounded.MoreHoriz, Icons.Outlined.MoreHoriz)
}

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val noorViewModel: NoorViewModel = viewModel()
            val quranViewModel: QuranViewModel = viewModel()
            val mainState by noorViewModel.uiState.collectAsStateWithLifecycle()

            val effectiveTag = remember(mainState.languageTag, mainState.isLanguageLoaded) {
                if (mainState.isLanguageLoaded) {
                    AppLanguage.resolveEffectiveTag(mainState.languageTag)
                } else {
                    val savedAppLocale = AppCompatDelegate.getApplicationLocales()
                        .toLanguageTags()
                        .substringBefore(',')
                    AppLanguage.resolveEffectiveTag(savedAppLocale)
                }
            }
            val layoutDirection = if (AppLanguage.isRtl(effectiveTag)) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }

            LaunchedEffect(effectiveTag, mainState.isLanguageLoaded) {
                if (!mainState.isLanguageLoaded) return@LaunchedEffect
                Locale.setDefault(Locale.forLanguageTag(effectiveTag))
                val currentPrimary = AppCompatDelegate.getApplicationLocales()
                    .toLanguageTags()
                    .substringBefore(',')
                    .substringBefore('-')
                    .lowercase(Locale.ROOT)
                    .let { if (it == "in") "id" else it }
                val targetPrimary = effectiveTag
                    .substringBefore('-')
                    .lowercase(Locale.ROOT)
                    .let { if (it == "in") "id" else it }
                if (currentPrimary != targetPrimary) {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(targetPrimary))
                }
            }

            val useDarkTheme = when (mainState.themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            val reduceMotion = rememberReduceMotion()
            CompositionLocalProvider(
                LocalLayoutDirection provides layoutDirection,
                LocalReduceMotion provides reduceMotion
            ) {
                NoorTheme(darkTheme = useDarkTheme, languageTag = effectiveTag) {
                    var showSplash by rememberSaveable { mutableStateOf(true) }
                    LaunchedEffect(Unit) {
                        delay(if (reduceMotion) 350L else 950L)
                        showSplash = false
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AppScreenBackgroundBrush)
                    ) {
                        NoorAppShell(
                            noorViewModel = noorViewModel,
                            quranViewModel = quranViewModel,
                            effectiveLanguageTag = effectiveTag
                        )
                        AnimatedVisibility(
                            visible = showSplash,
                            exit = if (reduceMotion) ExitTransition.None else fadeOut(animationSpec = tween(360))
                        ) {
                            NoorSplashOverlay()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoorSplashOverlay() {
    val reduceMotion = LocalReduceMotion.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_app_logo)
    } else null

    var entered by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) entered = true
    }

    val logoScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.82f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 400, easing = FastOutSlowInEasing),
        label = "splashLogoScale"
    )
    val logoRotation by animateFloatAsState(
        targetValue = if (entered) 0f else -8f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 400, easing = FastOutSlowInEasing),
        label = "splashLogoRotation"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 320, easing = FastOutSlowInEasing),
        label = "splashLogoAlpha"
    )
    val floatOffsetPx = if (reduceMotion) {
        0f
    } else {
        val infinite = rememberInfiniteTransition(label = "splashFloat")
        val f by infinite.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "splashFloatY"
        )
        f
    }
    val haloAlpha = if (reduceMotion) {
        0.25f
    } else {
        val infinite = rememberInfiniteTransition(label = "splashHalo")
        val a by infinite.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.36f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "splashHaloAlpha"
        )
        a
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppScreenBackgroundBrush),
        contentAlignment = Alignment.Center
    ) {
        IslamicGeometricWatermark(color = EmeraldBorderBase.copy(alpha = 0.14f))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(204.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(196.dp)
                        .clip(CircleShape)
                        .border(
                            width = 1.5.dp,
                            color = EmeraldBorderBase.copy(alpha = haloAlpha),
                            shape = CircleShape
                        )
                )
                AsyncImage(
                    model = R.drawable.ic_app_logo,
                    contentDescription = stringResource(R.string.app_name),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(168.dp)
                        .graphicsLayer {
                            scaleX = logoScale
                            scaleY = logoScale
                            rotationZ = logoRotation
                            translationY = floatOffsetPx
                            alpha = logoAlpha
                        }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimaryWhite,
                modifier = Modifier.graphicsLayer { alpha = logoAlpha }
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .size(width = 56.dp, height = 3.dp)
                    .clip(CircleShape)
                    .background(EmeraldBorderBase.copy(alpha = 0.85f))
                    .graphicsLayer { alpha = logoAlpha }
            )
        }
    }
}

@Composable
private fun NoorAppShell(
    noorViewModel: NoorViewModel,
    quranViewModel: QuranViewModel,
    effectiveLanguageTag: String
) {
    val mainState by noorViewModel.uiState.collectAsStateWithLifecycle()
    val monthlyTimetable by noorViewModel.monthlyTimetable.collectAsStateWithLifecycle()

    val surahs by quranViewModel.surahs.collectAsStateWithLifecycle()
    val juzNumbers by quranViewModel.juzNumbers.collectAsStateWithLifecycle()
    val bookmarks by quranViewModel.bookmarks.collectAsStateWithLifecycle()
    val reciters by quranViewModel.reciters.collectAsStateWithLifecycle()
    val downloadedSurahs by quranViewModel.downloadedSurahs.collectAsStateWithLifecycle()
    val quranPrefs by quranViewModel.prefs.collectAsStateWithLifecycle()
    val isQuranVerified by quranViewModel.isVerified.collectAsStateWithLifecycle()
    val isDownloadingQuran by quranViewModel.isDownloadingQuran.collectAsStateWithLifecycle()
    val downloadProgress by quranViewModel.downloadProgress.collectAsStateWithLifecycle()
    val quranError by quranViewModel.errorMessage.collectAsStateWithLifecycle()
    val searchResults by quranViewModel.searchResults.collectAsStateWithLifecycle()
    val playback by quranViewModel.playback.collectAsStateWithLifecycle()
    val translationEditions by quranViewModel.translationEditions.collectAsStateWithLifecycle()
    val isLoadingTranslation by quranViewModel.isLoadingTranslation.collectAsStateWithLifecycle()
    val translationError by quranViewModel.translationError.collectAsStateWithLifecycle()

    var currentTabName by rememberSaveable { mutableStateOf(NoorTab.HOME.name) }
    val currentTab = NoorTab.valueOf(currentTabName)
    var activeReaderSurah by rememberSaveable { mutableStateOf<Int?>(null) }
    var activeReaderAyah by rememberSaveable { mutableIntStateOf(1) }

    val useEasternDigits = mainState.calcConfig.useEasternDigits
    val reduceMotion = LocalReduceMotion.current

    AnimatedContent(
        targetState = activeReaderSurah,
        transitionSpec = {
            if (reduceMotion) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))
            }
        },
        label = "readerTransition"
    ) { openSurahNumber ->
        if (openSurahNumber != null) {
            val ayahsFlow = remember(openSurahNumber) { quranViewModel.observeSurahAyahs(openSurahNumber) }
            val ayahs by ayahsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
            val surah = surahs.firstOrNull { it.number == openSurahNumber }
            LaunchedEffect(openSurahNumber, quranPrefs.showTranslation, quranPrefs.selectedTranslationEdition) {
                quranViewModel.ensureTranslationForSurah(openSurahNumber)
            }
            QuranReaderScreen(
                surah = surah,
                ayahs = ayahs,
                initialAyahInSurah = activeReaderAyah,
                bookmarks = bookmarks,
                reciters = reciters,
                downloadedSurahs = downloadedSurahs,
                prefs = quranPrefs,
                useEasternDigits = useEasternDigits,
                effectiveLanguageTag = effectiveLanguageTag,
                playback = playback,
                translationEditions = translationEditions,
                isLoadingTranslation = isLoadingTranslation,
                translationError = translationError,
                onLoadTranslations = quranViewModel::loadTranslationEditions,
                onSelectTranslation = { ed, name -> quranViewModel.selectTranslation(ed, name, openSurahNumber) },
                onDisableTranslation = quranViewModel::disableTranslation,
                onBack = { activeReaderSurah = null },
                onToggleBookmark = quranViewModel::toggleBookmark,
                onSaveLastRead = quranViewModel::saveLastRead,
                onUpdateFontSize = quranViewModel::updateFontSize,
                onUpdateLineSpacing = quranViewModel::updateLineSpacing,
                onUpdateTheme = quranViewModel::updateReadingTheme,
                onUpdateKeepScreenOn = quranViewModel::updateKeepScreenOn,
                onUpdatePageView = quranViewModel::updatePageViewMode,
                onSelectReciter = quranViewModel::selectReciter,
                onRefreshReciters = quranViewModel::refreshReciters,
                onPlaySurah = quranViewModel::playSurah,
                onTogglePlayPause = quranViewModel::togglePlayPause,
                onSkipNext = quranViewModel::skipNextAyah,
                onSkipPrevious = quranViewModel::skipPreviousAyah,
                onToggleRepeat = quranViewModel::toggleRepeatAyah,
                onCycleSpeed = quranViewModel::cyclePlaybackSpeed,
                onSleepTimer = quranViewModel::startSleepTimer,
                onDownloadSurahAudio = quranViewModel::downloadSurahAudio,
                onDeleteSurahAudio = quranViewModel::deleteSurahAudio
            )
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppScreenBackgroundBrush)
            ) {
                val isExpanded = maxWidth >= 600.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!isExpanded) {
                            Column {
                                HorizontalDivider(color = EmeraldBorderSoft, thickness = 0.8.dp)
                                NavigationBar(
                                    containerColor = DeepestEmerald,
                                    tonalElevation = 0.dp
                                ) {
                                    NoorTab.entries.forEach { tab ->
                                        val selected = tab == currentTab
                                        val interactionSource = remember { MutableInteractionSource() }
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTabName = tab.name },
                                            interactionSource = interactionSource,
                                            colors = NavigationBarItemDefaults.colors(
                                                indicatorColor = Color.Transparent,
                                                selectedTextColor = TextPrimaryWhite,
                                                unselectedTextColor = TextSecondaryMint,
                                                selectedIconColor = TextPrimaryWhite,
                                                unselectedIconColor = TextPrimaryWhite
                                            ),
                                            icon = {
                                                EmeraldCircleIcon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes),
                                                    circleSize = if (selected) 46.dp else 36.dp,
                                                    iconSize = if (selected) 26.dp else 20.dp
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(tab.labelRes),
                                                    fontSize = 16.sp,
                                                    lineHeight = 20.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier
                                                .pressScale(interactionSource)
                                                .testTag("nav_${tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isExpanded) {
                            NavigationRail(containerColor = DeepestEmerald) {
                                NoorTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    val interactionSource = remember { MutableInteractionSource() }
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTabName = tab.name },
                                        interactionSource = interactionSource,
                                        colors = NavigationRailItemDefaults.colors(
                                            indicatorColor = Color.Transparent,
                                            selectedTextColor = TextPrimaryWhite,
                                            unselectedTextColor = TextSecondaryMint,
                                            selectedIconColor = TextPrimaryWhite,
                                            unselectedIconColor = TextPrimaryWhite
                                        ),
                                        icon = {
                                            EmeraldCircleIcon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                                circleSize = if (selected) 46.dp else 36.dp,
                                                iconSize = if (selected) 26.dp else 20.dp
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                fontSize = 16.sp,
                                                lineHeight = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier
                                            .pressScale(interactionSource)
                                            .testTag("rail_${tab.route}")
                                    )
                                }
                            }
                            VerticalDivider(color = EmeraldBorderSoft, thickness = 0.8.dp)
                        }

                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                if (reduceMotion) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) togetherWith
                                        fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))
                                }
                            },
                            modifier = Modifier.weight(1f),
                            label = "tabTransition"
                        ) { tab ->
                            when (tab) {
                                NoorTab.HOME -> {
                                    val isAdhanPlaying by noorViewModel.isAdhanPlaying.collectAsStateWithLifecycle()
                                    HomeScreen(
                                        state = mainState,
                                        monthlyTimetable = monthlyTimetable,
                                        isAdhanPlaying = isAdhanPlaying,
                                        onRequestGps = { noorViewModel.requestGpsLocation(noorViewModel.getApplication()) },
                                        onSelectCity = noorViewModel::selectManualCity,
                                        onSearchCities = noorViewModel::searchCities,
                                        onCycleAdhanMode = { type ->
                                            val current = mainState.adhanSettings.modes[type] ?: AdhanMode.FULL_ADHAN
                                            val next = AdhanMode.entries[(current.ordinal + 1) % AdhanMode.entries.size]
                                            noorViewModel.updateAdhanMode(type, next)
                                        },
                                        onToggleMute = noorViewModel::toggleAdhanMuted,
                                        onStopAdhan = noorViewModel::stopAdhan,
                                        onLoadMonthly = noorViewModel::loadMonthlyTimetable,
                                        onDismissBanner = noorViewModel::dismissBanner,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                NoorTab.QURAN -> QuranScreen(
                                    surahs = surahs,
                                    juzNumbers = juzNumbers,
                                    bookmarks = bookmarks,
                                    prefs = quranPrefs,
                                    useEasternDigits = useEasternDigits,
                                    isVerified = isQuranVerified,
                                    isDownloading = isDownloadingQuran,
                                    downloadProgress = downloadProgress,
                                    errorMessage = quranError,
                                    searchResults = searchResults,
                                    onDownloadQuran = quranViewModel::downloadFullQuran,
                                    onSearch = quranViewModel::search,
                                    onOpenSurah = { surahNum, ayahNum ->
                                        activeReaderSurah = surahNum
                                        activeReaderAyah = ayahNum
                                        quranViewModel.saveLastRead(surahNum, ayahNum)
                                    },
                                    onDeleteBookmark = quranViewModel::deleteBookmark,
                                    modifier = Modifier.fillMaxSize()
                                )
                                NoorTab.QIBLA -> QiblaScreen(
                                    location = mainState.location,
                                    useEasternDigits = useEasternDigits,
                                    modifier = Modifier.fillMaxSize()
                                )
                                NoorTab.MORE -> MoreScreen(
                                    state = mainState,
                                    onUpdateCalcMethod = noorViewModel::updateCalcMethod,
                                    onUpdateMadhab = noorViewModel::updateMadhab,
                                    onUpdateHighLat = noorViewModel::updateHighLat,
                                    onUpdateOffset = noorViewModel::updateOffset,
                                    onUpdateUse24Hour = noorViewModel::updateUse24Hour,
                                    onUpdateUseEasternDigits = noorViewModel::updateUseEasternDigits,
                                    onUpdateHijriAdj = noorViewModel::updateHijriAdjustment,
                                    onUpdateRamadanMode = noorViewModel::updateRamadanMode,
                                    onUpdateAdhanMode = noorViewModel::updateAdhanMode,
                                    onUpdatePreReminder = noorViewModel::updatePrePrayerReminder,
                                    onUpdateMuezzinVoice = noorViewModel::updateMuezzinVoice,
                                    onUpdateDistinctFajr = noorViewModel::updateDistinctFajrAdhan,
                                    onUpdateAdhanVolume = noorViewModel::updateAdhanVolume,
                                    onPreviewAdhan = noorViewModel::previewAdhan,
                                    onStopAdhan = noorViewModel::stopAdhan,
                                    onTestAdhanIn1Min = noorViewModel::scheduleTestAdhanInOneMinute,
                                    onUpdateThemeMode = noorViewModel::updateThemeMode,
                                    onUpdateLanguage = noorViewModel::updateLanguage,
                                    onIncrementTasbih = noorViewModel::incrementTasbih,
                                    onResetTasbih = noorViewModel::resetTasbih,
                                    onSetTasbihTarget = noorViewModel::setTasbihTarget,
                                    onSetTasbihPhrase = noorViewModel::setTasbihPhrase,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
