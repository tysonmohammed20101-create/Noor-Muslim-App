package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.remote.MushafJuzMeta
import com.example.data.remote.MushafRepository
import com.example.data.remote.MushafSurahMeta
import com.example.domain.prayer.PrayerTimeEngine
import com.example.ui.components.EmeraldCircleIcon
import com.example.ui.components.EmeraldGradientButton
import com.example.ui.theme.CardGradientEnd
import com.example.ui.theme.DeepestEmerald
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.QuranUthmaniFontFamily
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Displays the authentic 604-page printed Madani Mushaf with RTL page flipping,
 * pinch/double-tap zoom, Surah/Juz index from api.alquran.cloud/v1/meta,
 * jump-to-page, last-page saving, and offline page downloading.
 * Preserves the original printed Mushaf page colors unaltered.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafReaderScreen(
    repository: MushafRepository,
    initialPage: Int,
    useEasternDigits: Boolean,
    onSaveLastPage: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = (initialPage.coerceIn(1, MushafRepository.TOTAL_PAGES) - 1),
        pageCount = { MushafRepository.TOTAL_PAGES }
    )

    var showControls by remember { mutableStateOf(true) }
    var showIndexSheet by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var jumpText by remember { mutableStateOf("") }

    var surahs by remember { mutableStateOf<List<MushafSurahMeta>>(emptyList()) }
    var juzs by remember { mutableStateOf<List<MushafJuzMeta>>(emptyList()) }
    var indexTab by remember { mutableIntStateOf(0) }

    var downloadedCount by remember { mutableIntStateOf(0) }
    var isDownloadingAll by remember { mutableStateOf(false) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    val currentPageNumber = pagerState.currentPage + 1

    BackHandler {
        downloadJob?.cancel()
        onBack()
    }

    LaunchedEffect(Unit) {
        downloadedCount = repository.countDownloadedPages()
        repository.loadMushafMeta().onSuccess { (s, j) ->
            surahs = s
            juzs = j
        }
    }

    LaunchedEffect(currentPageNumber) {
        onSaveLastPage(currentPageNumber)
    }

    fun startOfflineDownload() {
        if (isDownloadingAll) return
        isDownloadingAll = true
        downloadJob = scope.launch {
            var count = repository.countDownloadedPages()
            downloadedCount = count
            for (p in 1..MushafRepository.TOTAL_PAGES) {
                if (!isActive) break
                val local = repository.localPageFile(p)
                if (!local.exists() || local.length() <= 1000L) {
                    if (repository.downloadPage(p)) {
                        count++
                        downloadedCount = count
                    }
                }
            }
            isDownloadingAll = false
        }
    }

    val currentSurahLabel = remember(currentPageNumber, surahs) {
        surahs.lastOrNull { it.startPage <= currentPageNumber }?.nameArabic.orEmpty()
    }

    // Authentic white paper background for the printed Madani Mushaf — never tinted
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFFFFFFF))
                .testTag("mushaf_reader_screen")
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                val pageNum = pageIndex + 1
                var scale by remember(pageNum) { mutableFloatStateOf(1f) }
                var offsetX by remember(pageNum) { mutableFloatStateOf(0f) }
                var offsetY by remember(pageNum) { mutableFloatStateOf(0f) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFFFFFF))
                        .pointerInput(pageNum) {
                            detectTapGestures(
                                onTap = { showControls = !showControls },
                                onDoubleTap = {
                                    if (scale > 1.05f) {
                                        scale = 1f
                                        offsetX = 0f
                                        offsetY = 0f
                                    } else {
                                        scale = 2.1f
                                    }
                                }
                            )
                        }
                        .then(
                            if (scale > 1.01f) {
                                Modifier.pointerInput(pageNum) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val next = (scale * zoom).coerceIn(1f, 3.5f)
                                        scale = next
                                        if (next <= 1.01f) {
                                            offsetX = 0f
                                            offsetY = 0f
                                        } else {
                                            offsetX += pan.x
                                            offsetY += pan.y
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val pageContext = LocalContext.current
                    val isBundled = remember { repository.hasBundledPages() }
                    val imageRequest = remember(pageNum, isBundled) {
                        ImageRequest.Builder(pageContext)
                            .data(repository.modelForPage(pageNum))
                            .allowRgb565(false)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(if (isBundled) CachePolicy.DISABLED else CachePolicy.ENABLED)
                            .crossfade(false)
                            .build()
                    }
                    SubcomposeAsyncImage(
                        model = imageRequest,
                        contentDescription = stringResource(
                            R.string.mushaf_page_indicator,
                            PrayerTimeEngine.formatNumber(pageNum, useEasternDigits)
                        ),
                        contentScale = ContentScale.Fit,
                        loading = {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = DeepestEmerald)
                            }
                        },
                        error = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.error_network),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DeepestEmerald
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            }
                    )
                }
            }

            // Top overlay bar
            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DeepestEmerald.copy(alpha = 0.94f))
                        .safeDrawingPadding()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            downloadJob?.cancel()
                            onBack()
                        },
                        modifier = Modifier.testTag("mushaf_back_button")
                    ) {
                        EmeraldCircleIcon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.close),
                            circleSize = 38.dp,
                            iconSize = 20.dp
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentSurahLabel.ifBlank { stringResource(R.string.quran_printed_card_title) },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = QuranUthmaniFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextPrimaryWhite
                        )
                        Text(
                            text = stringResource(
                                R.string.mushaf_page_indicator,
                                PrayerTimeEngine.formatNumber(currentPageNumber, useEasternDigits)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondaryMint
                        )
                    }
                    IconButton(
                        onClick = {
                            jumpText = currentPageNumber.toString()
                            showJumpDialog = true
                        },
                        modifier = Modifier.testTag("mushaf_jump_button")
                    ) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.Pin,
                            contentDescription = stringResource(R.string.mushaf_jump_page),
                            circleSize = 38.dp,
                            iconSize = 20.dp
                        )
                    }
                    IconButton(
                        onClick = { showIndexSheet = true },
                        modifier = Modifier.testTag("mushaf_index_button")
                    ) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.FormatListBulleted,
                            contentDescription = stringResource(R.string.mushaf_index_title),
                            circleSize = 38.dp,
                            iconSize = 20.dp
                        )
                    }
                }
            }

            // Bottom overlay bar with offline download & attribution
            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DeepestEmerald.copy(alpha = 0.94f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isDownloadingAll) {
                        LinearProgressIndicator(
                            progress = { downloadedCount.toFloat() / MushafRepository.TOTAL_PAGES.toFloat() },
                            color = EmeraldBorderBase,
                            trackColor = EmeraldBorderSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.mushaf_downloading_pages,
                                    PrayerTimeEngine.formatNumber(downloadedCount, useEasternDigits),
                                    PrayerTimeEngine.formatNumber(MushafRepository.TOTAL_PAGES, useEasternDigits)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimaryWhite
                            )
                            TextButton(onClick = {
                                downloadJob?.cancel()
                                isDownloadingAll = false
                            }) {
                                EmeraldCircleIcon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = null,
                                    circleSize = 26.dp,
                                    iconSize = 15.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.mushaf_stop_download), color = TextPrimaryWhite)
                            }
                        }
                    } else if (downloadedCount >= MushafRepository.TOTAL_PAGES) {
                        Text(
                            text = stringResource(
                                R.string.mushaf_offline_ready,
                                PrayerTimeEngine.formatNumber(MushafRepository.TOTAL_PAGES, useEasternDigits)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldBorderBase
                        )
                    } else {
                        EmeraldGradientButton(
                            onClick = { startOfflineDownload() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mushaf_download_all_button")
                        ) {
                            EmeraldCircleIcon(
                                imageVector = Icons.Outlined.CloudDownload,
                                contentDescription = null,
                                circleSize = 28.dp,
                                iconSize = 16.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${stringResource(R.string.mushaf_download_all)} (${PrayerTimeEngine.formatNumber(downloadedCount, useEasternDigits)} / ${PrayerTimeEngine.formatNumber(MushafRepository.TOTAL_PAGES, useEasternDigits)})",
                                color = TextPrimaryWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (showJumpDialog) {
            AlertDialog(
                onDismissRequest = { showJumpDialog = false },
                containerColor = CardGradientEnd,
                titleContentColor = TextPrimaryWhite,
                textContentColor = TextPrimaryWhite,
                title = { Text(stringResource(R.string.mushaf_jump_page)) },
                text = {
                    OutlinedTextField(
                        value = jumpText,
                        onValueChange = { jumpText = it.filter { ch -> ch.isDigit() } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimaryWhite,
                            unfocusedTextColor = TextPrimaryWhite,
                            focusedBorderColor = EmeraldBorderBase,
                            unfocusedBorderColor = EmeraldBorderSoft,
                            cursorColor = TextPrimaryWhite
                        ),
                        placeholder = { Text("1 - 604", color = TextSecondaryMint) }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val target = jumpText.toIntOrNull()?.coerceIn(1, MushafRepository.TOTAL_PAGES)
                        if (target != null) {
                            scope.launch { pagerState.scrollToPage(target - 1) }
                        }
                        showJumpDialog = false
                    }) {
                        Text(stringResource(R.string.mushaf_jump_page), color = TextPrimaryWhite, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showJumpDialog = false }) {
                        Text(stringResource(R.string.close), color = TextSecondaryMint)
                    }
                }
            )
        }

        if (showIndexSheet) {
            ModalBottomSheet(
                onDismissRequest = { showIndexSheet = false },
                containerColor = CardGradientEnd,
                contentColor = TextPrimaryWhite,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.mushaf_index_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimaryWhite
                    )
                    PrimaryTabRow(
                        selectedTabIndex = indexTab,
                        containerColor = Color.Transparent,
                        contentColor = TextPrimaryWhite
                    ) {
                        Tab(
                            selected = indexTab == 0,
                            onClick = { indexTab = 0 },
                            selectedContentColor = TextPrimaryWhite,
                            unselectedContentColor = TextSecondaryMint,
                            text = { Text(stringResource(R.string.tab_surahs)) }
                        )
                        Tab(
                            selected = indexTab == 1,
                            onClick = { indexTab = 1 },
                            selectedContentColor = TextPrimaryWhite,
                            unselectedContentColor = TextSecondaryMint,
                            text = { Text(stringResource(R.string.tab_juz)) }
                        )
                    }
                    LazyColumn(modifier = Modifier.height(400.dp)) {
                        if (indexTab == 0) {
                            items(surahs, key = { it.number }) { s ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            scope.launch { pagerState.scrollToPage((s.startPage - 1).coerceIn(0, 603)) }
                                            showIndexSheet = false
                                        }
                                        .padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${PrayerTimeEngine.formatNumber(s.number, useEasternDigits)}. ${s.nameArabic}",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = QuranUthmaniFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = TextPrimaryWhite
                                        )
                                        Text(
                                            text = "${s.revelationType} • ${PrayerTimeEngine.formatNumber(s.numberOfAyahs, useEasternDigits)} آية",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondaryMint
                                        )
                                    }
                                    Text(
                                        text = "ص ${PrayerTimeEngine.formatNumber(s.startPage, useEasternDigits)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldBorderBase
                                    )
                                }
                                HorizontalDivider(color = EmeraldBorderSoft.copy(alpha = 0.4f))
                            }
                        } else {
                            items(juzs, key = { it.number }) { j ->
                                val surahName = surahs.firstOrNull { it.number == j.startSurah }?.nameArabic.orEmpty()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            scope.launch { pagerState.scrollToPage((j.startPage - 1).coerceIn(0, 603)) }
                                            showIndexSheet = false
                                        }
                                        .padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = stringResource(
                                                R.string.juz_label,
                                                PrayerTimeEngine.formatNumber(j.number, useEasternDigits)
                                            ),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimaryWhite
                                        )
                                        if (surahName.isNotBlank()) {
                                            Text(
                                                text = surahName,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = QuranUthmaniFontFamily),
                                                color = TextSecondaryMint
                                            )
                                        }
                                    }
                                    Text(
                                        text = "ص ${PrayerTimeEngine.formatNumber(j.startPage, useEasternDigits)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldBorderBase
                                    )
                                }
                                HorizontalDivider(color = EmeraldBorderSoft.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }
    }
}
