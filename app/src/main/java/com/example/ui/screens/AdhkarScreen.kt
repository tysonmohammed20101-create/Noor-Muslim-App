package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.WorldCountriesDirectory
import com.example.data.remote.AdhkarPreset
import com.example.data.remote.AdhkarSplitMode
import com.example.data.remote.HisnChapter
import com.example.data.remote.HisnDhikr
import com.example.data.remote.HisnMuslimRepository
import com.example.domain.prayer.PrayerTimeEngine
import com.example.ui.components.EmeraldCircleIcon
import com.example.ui.components.EmeraldGradientButton
import com.example.ui.components.EmeraldGradientCard
import com.example.ui.theme.AppScreenBackgroundBrush
import com.example.ui.theme.CardGradientEnd
import com.example.ui.theme.CardGradientStart
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.EmeraldSelected
import com.example.ui.theme.QuranUthmaniFontFamily
import com.example.ui.theme.ScreenGradientTop
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class AdhkarSectionBlock(
    val key: String,
    val title: String,
    val items: List<HisnDhikr>
)

private data class SingleDhikrEntry(
    val storageKey: String,
    val sectionTitle: String,
    val dhikr: HisnDhikr
)

private fun List<AdhkarSectionBlock>.flattenEntries(): List<SingleDhikrEntry> =
    flatMap { block -> block.items.map { SingleDhikrEntry("${block.key}_${it.id}", block.title, it) } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhkarScreen(
    repository: HisnMuslimRepository,
    preset: AdhkarPreset,
    useEasternDigits: Boolean,
    morningReminderEnabled: Boolean,
    eveningReminderEnabled: Boolean,
    onToggleMorningReminder: (Boolean) -> Unit,
    onToggleEveningReminder: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val context = LocalContext.current
    val progressStore = remember(context) { AdhkarDailyProgressStore(context) }

    var showChaptersIndex by remember(preset) { mutableStateOf(preset.showAllChaptersInitially) }
    var selectedChapter by remember(preset) { mutableStateOf<HisnChapter?>(null) }

    var chapters by remember { mutableStateOf<List<HisnChapter>>(emptyList()) }
    var chapterQuery by remember { mutableStateOf("") }
    var sections by remember { mutableStateOf<List<AdhkarSectionBlock>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isOfflineCache by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    val counters = remember { mutableStateMapOf<String, Int>() }
    var currentIndex by remember { mutableIntStateOf(0) }
    var isFinished by remember { mutableStateOf(false) }
    var showRemindersSheet by remember { mutableStateOf(false) }
    var autoAdvanceJob by remember { mutableStateOf<Job?>(null) }

    val sessionKey = remember(preset, selectedChapter) {
        if (selectedChapter != null) {
            "chapter_${selectedChapter!!.id}"
        } else {
            "preset_${preset.splitMode.name}_${preset.chapterIds.joinToString("-")}"
        }
    }
    val flatItems = remember(sections) { sections.flattenEntries() }

    fun cancelAutoAdvance() {
        autoAdvanceJob?.cancel()
        autoAdvanceJob = null
    }

    fun persistProgress(index: Int = currentIndex, finished: Boolean = isFinished) {
        if (flatItems.isNotEmpty()) {
            progressStore.save(
                sessionKey = sessionKey,
                index = index.coerceIn(0, flatItems.lastIndex),
                finished = finished,
                counts = counters.toMap()
            )
        }
    }

    fun restoreProgressFor(targetSessionKey: String, loadedFlat: List<SingleDhikrEntry>) {
        counters.clear()
        if (loadedFlat.isEmpty()) {
            currentIndex = 0
            isFinished = false
            return
        }
        val saved = progressStore.load(targetSessionKey)
        counters.putAll(saved.counts)
        currentIndex = saved.index.coerceIn(0, loadedFlat.lastIndex)
        isFinished = saved.finished
    }

    fun restartSession() {
        cancelAutoAdvance()
        counters.clear()
        currentIndex = 0
        isFinished = false
        progressStore.clear(sessionKey)
    }

    DisposableEffect(Unit) {
        onDispose {
            autoAdvanceJob?.cancel()
            autoAdvanceJob = null
        }
    }

    BackHandler {
        cancelAutoAdvance()
        if (selectedChapter != null && preset.showAllChaptersInitially) {
            selectedChapter = null
            showChaptersIndex = true
        } else if (showChaptersIndex && !preset.showAllChaptersInitially) {
            showChaptersIndex = false
            selectedChapter = null
        } else {
            onBack()
        }
    }

    LaunchedEffect(preset, selectedChapter, showChaptersIndex, reloadNonce) {
        cancelAutoAdvance()
        isLoading = true
        errorMsg = null
        val force = reloadNonce > 0
        if (selectedChapter != null) {
            val ch = selectedChapter!!
            repository.getChapterItems(ch.id, AdhkarSplitMode.ALL, forceRefresh = force)
                .onSuccess { (title, list, cached) ->
                    val loadedSections = listOf(AdhkarSectionBlock("c_${ch.id}", title.ifBlank { ch.title }, list))
                    sections = loadedSections
                    isOfflineCache = cached
                    restoreProgressFor("chapter_${ch.id}", loadedSections.flattenEntries())
                }
                .onFailure {
                    errorMsg = it.localizedMessage ?: "error"
                }
        } else if (preset.showAllChaptersInitially || showChaptersIndex) {
            repository.getChapters(forceRefresh = force)
                .onSuccess { (list, cached) ->
                    chapters = list
                    isOfflineCache = cached
                }
                .onFailure {
                    errorMsg = it.localizedMessage ?: "error"
                }
        } else {
            val loaded = mutableListOf<AdhkarSectionBlock>()
            var anyCached = false
            var lastErr: Throwable? = null
            for (chId in preset.chapterIds) {
                repository.getChapterItems(chId, preset.splitMode, forceRefresh = force)
                    .onSuccess { (title, list, cached) ->
                        if (cached) anyCached = true
                        if (list.isNotEmpty()) {
                            loaded.add(AdhkarSectionBlock("p_$chId", title, list))
                        }
                    }
                    .onFailure { lastErr = it }
            }
            if (loaded.isNotEmpty()) {
                sections = loaded
                isOfflineCache = anyCached
                val presetKey = "preset_${preset.splitMode.name}_${preset.chapterIds.joinToString("-")}"
                restoreProgressFor(presetKey, loaded.flattenEntries())
            } else {
                errorMsg = lastErr?.localizedMessage ?: "error"
            }
        }
        isLoading = false
    }

    val headerTitle = when {
        selectedChapter != null -> selectedChapter!!.title
        showChaptersIndex && preset.showAllChaptersInitially -> stringResource(preset.titleRes)
        else -> stringResource(preset.titleRes)
    }

    val showReminders = preset.showAllChaptersInitially ||
        preset.splitMode == AdhkarSplitMode.MORNING_ONLY ||
        preset.splitMode == AdhkarSplitMode.EVENING_ONLY

    val filteredChapters = remember(chapters, chapterQuery) {
        val q = WorldCountriesDirectory.normalizeArabic(chapterQuery)
        if (q.isEmpty()) chapters
        else chapters.filter { WorldCountriesDirectory.normalizeArabic(it.title).contains(q) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppScreenBackgroundBrush)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .testTag("adhkar_screen")
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        cancelAutoAdvance()
                        if (preset.showAllChaptersInitially && selectedChapter != null) {
                            selectedChapter = null
                            showChaptersIndex = true
                        } else if (showChaptersIndex && !preset.showAllChaptersInitially) {
                            showChaptersIndex = false
                            selectedChapter = null
                        } else {
                            onBack()
                        }
                    },
                    modifier = Modifier.testTag("adhkar_back_button")
                ) {
                    EmeraldCircleIcon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.close),
                        circleSize = 40.dp,
                        iconSize = 22.dp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimaryWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!showChaptersIndex && showReminders && selectedChapter == null && !isFinished) {
                    IconButton(
                        onClick = { showRemindersSheet = true },
                        modifier = Modifier.testTag("adhkar_reminders_button")
                    ) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = stringResource(R.string.adhkar_reminders_title),
                            circleSize = 38.dp,
                            iconSize = 20.dp
                        )
                    }
                }
                if (!showChaptersIndex && flatItems.isNotEmpty() && !isFinished) {
                    IconButton(
                        onClick = { restartSession() },
                        modifier = Modifier.testTag("adhkar_reset_button")
                    ) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.adhkar_reset_counts),
                            circleSize = 38.dp,
                            iconSize = 20.dp
                        )
                    }
                }
            }

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = TextPrimaryWhite)
                            Text(
                                text = stringResource(R.string.adhkar_loading),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimaryWhite
                            )
                        }
                    }
                }

                errorMsg != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmeraldGradientCard(shape = RoundedCornerShape(20.dp)) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.adhkar_download_failed),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimaryWhite,
                                    textAlign = TextAlign.Center
                                )
                                EmeraldGradientButton(
                                    onClick = { reloadNonce++ },
                                    modifier = Modifier.testTag("adhkar_retry_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.retry),
                                        color = TextPrimaryWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                showChaptersIndex && selectedChapter == null -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (showReminders) {
                            item {
                                AdhkarReminderCard(
                                    morningEnabled = morningReminderEnabled,
                                    eveningEnabled = eveningReminderEnabled,
                                    onToggleMorning = onToggleMorningReminder,
                                    onToggleEvening = onToggleEveningReminder
                                )
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = chapterQuery,
                                onValueChange = { chapterQuery = it },
                                placeholder = { Text(stringResource(R.string.adhkar_search_hint)) },
                                leadingIcon = {
                                    EmeraldCircleIcon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        circleSize = 32.dp,
                                        iconSize = 18.dp
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextPrimaryWhite,
                                    unfocusedTextColor = TextPrimaryWhite,
                                    focusedBorderColor = EmeraldBorderBase,
                                    unfocusedBorderColor = EmeraldBorderSoft,
                                    focusedPlaceholderColor = TextSecondaryMint,
                                    unfocusedPlaceholderColor = TextSecondaryMint,
                                    cursorColor = TextPrimaryWhite,
                                    focusedContainerColor = CardGradientStart.copy(alpha = 0.35f),
                                    unfocusedContainerColor = CardGradientStart.copy(alpha = 0.25f)
                                ),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("adhkar_chapter_search")
                            )
                        }
                        items(filteredChapters, key = { it.id }) { chapter ->
                            EmeraldGradientCard(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.clickable {
                                    selectedChapter = chapter
                                    showChaptersIndex = false
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EmeraldCircleIcon(
                                        imageVector = Icons.Outlined.MenuBook,
                                        contentDescription = null,
                                        circleSize = 38.dp,
                                        iconSize = 20.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = chapter.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimaryWhite,
                                        modifier = Modifier.weight(1f)
                                    )
                                    EmeraldCircleIcon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        circleSize = 30.dp,
                                        iconSize = 18.dp
                                    )
                                }
                            }
                        }
                    }
                }

                isFinished && flatItems.isNotEmpty() -> {
                    AdhkarCompletionScreen(
                        onBackHome = {
                            cancelAutoAdvance()
                            onBack()
                        },
                        onRestart = { restartSession() }
                    )
                }

                flatItems.isNotEmpty() -> {
                    val safeIndex = currentIndex.coerceIn(0, flatItems.lastIndex)
                    val entry = flatItems[safeIndex]
                    val target = entry.dhikr.repeat.coerceAtLeast(1)
                    val done = counters[entry.storageKey] ?: 0
                    val isComplete = done >= target
                    val textScrollState = rememberScrollState()

                    LaunchedEffect(safeIndex, sessionKey) {
                        textScrollState.scrollTo(0)
                    }

                    SingleDhikrReadingView(
                        entry = entry,
                        currentIndex = safeIndex,
                        totalCount = flatItems.size,
                        showSectionTitle = sections.size > 1,
                        showAllChaptersButton = !preset.showAllChaptersInitially,
                        doneCount = done,
                        targetCount = target,
                        isComplete = isComplete,
                        useEasternDigits = useEasternDigits,
                        textScrollState = textScrollState,
                        onOpenAllChapters = {
                            cancelAutoAdvance()
                            showChaptersIndex = true
                            selectedChapter = null
                        },
                        onCountTap = {
                            if (!isComplete && autoAdvanceJob == null) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                val nextCount = done + 1
                                counters[entry.storageKey] = nextCount
                                persistProgress(index = safeIndex, finished = false)
                                if (nextCount >= target) {
                                    autoAdvanceJob = scope.launch {
                                        delay(500L)
                                        autoAdvanceJob = null
                                        if (safeIndex < flatItems.lastIndex) {
                                            val nextIdx = safeIndex + 1
                                            currentIndex = nextIdx
                                            persistProgress(index = nextIdx, finished = false)
                                        } else {
                                            isFinished = true
                                            persistProgress(index = safeIndex, finished = true)
                                        }
                                    }
                                }
                            }
                        },
                        onPrevious = {
                            if (safeIndex > 0) {
                                cancelAutoAdvance()
                                val prevIdx = safeIndex - 1
                                currentIndex = prevIdx
                                persistProgress(index = prevIdx, finished = false)
                            }
                        },
                        onNext = {
                            cancelAutoAdvance()
                            if (safeIndex < flatItems.lastIndex) {
                                val nextIdx = safeIndex + 1
                                currentIndex = nextIdx
                                persistProgress(index = nextIdx, finished = false)
                            } else {
                                isFinished = true
                                persistProgress(index = safeIndex, finished = true)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showRemindersSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRemindersSheet = false },
            containerColor = CardGradientEnd,
            contentColor = TextPrimaryWhite,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                AdhkarReminderCard(
                    morningEnabled = morningReminderEnabled,
                    eveningEnabled = eveningReminderEnabled,
                    onToggleMorning = onToggleMorningReminder,
                    onToggleEvening = onToggleEveningReminder
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SingleDhikrReadingView(
    entry: SingleDhikrEntry,
    currentIndex: Int,
    totalCount: Int,
    showSectionTitle: Boolean,
    showAllChaptersButton: Boolean,
    doneCount: Int,
    targetCount: Int,
    isComplete: Boolean,
    useEasternDigits: Boolean,
    textScrollState: androidx.compose.foundation.ScrollState,
    onOpenAllChapters: () -> Unit,
    onCountTap: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val positionText = stringResource(
        R.string.adhkar_position_label,
        PrayerTimeEngine.formatNumber(currentIndex + 1, useEasternDigits),
        PrayerTimeEngine.formatNumber(totalCount, useEasternDigits)
    )
    val overallProgress by animateFloatAsState(
        targetValue = (currentIndex + 1).toFloat() / totalCount.coerceAtLeast(1).toFloat(),
        animationSpec = tween(durationMillis = 220),
        label = "adhkar_overall_progress"
    )
    val ringProgress by animateFloatAsState(
        targetValue = (doneCount.toFloat() / targetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180),
        label = "adhkar_counter_ring"
    )
    val cardBorderColor by animateColorAsState(
        targetValue = if (isComplete) EmeraldBorderBase else EmeraldBorderSoft,
        animationSpec = tween(durationMillis = 200),
        label = "adhkar_card_border"
    )
    val counterInteraction = remember { MutableInteractionSource() }
    val isCounterPressed by counterInteraction.collectIsPressedAsState()
    val counterScale by animateFloatAsState(
        targetValue = if (isCounterPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "adhkar_counter_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Position indicator + optional all-chapters shortcut
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CardGradientStart.copy(alpha = 0.6f))
                        .border(1.dp, EmeraldBorderSoft, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag("adhkar_position_label")
                ) {
                    Text(
                        text = positionText,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimaryWhite
                    )
                }

                if (showAllChaptersButton) {
                    TextButton(
                        onClick = onOpenAllChapters,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("adhkar_all_chapters_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = null,
                            tint = EmeraldBorderBase,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.adhkar_all_chapters),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimaryWhite
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { overallProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = EmeraldBorderBase,
                trackColor = EmeraldBorderSoft.copy(alpha = 0.35f)
            )

            if (showSectionTitle && entry.sectionTitle.isNotBlank()) {
                Text(
                    text = entry.sectionTitle,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldBorderBase,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        // Scrollable single dhikr card
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ScreenGradientTop)
                .border(
                    width = if (isComplete) 2.dp else 1.2.dp,
                    color = cardBorderColor,
                    shape = RoundedCornerShape(22.dp)
                )
                .testTag("dhikr_card_${entry.storageKey}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(textScrollState)
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = entry.dhikr.text,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = QuranUthmaniFontFamily,
                        fontSize = 26.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TextPrimaryWhite,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Large circular haptic counter button
        val counterText = "${PrayerTimeEngine.formatNumber(doneCount, useEasternDigits)} / ${PrayerTimeEngine.formatNumber(targetCount, useEasternDigits)}"
        val counterLabel = if (isComplete) stringResource(R.string.adhkar_completed) else stringResource(R.string.adhkar_tap_to_count)
        Box(
            modifier = Modifier
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(126.dp)
                    .scale(counterScale)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            if (isComplete) {
                                listOf(EmeraldSelected, CardGradientStart)
                            } else {
                                listOf(CardGradientStart, CardGradientEnd)
                            }
                        )
                    )
                    .clickable(
                        interactionSource = counterInteraction,
                        indication = ripple(bounded = true, color = EmeraldBorderBase),
                        enabled = !isComplete,
                        role = Role.Button,
                        onClick = onCountTap
                    )
                    .semantics {
                        contentDescription = "$counterLabel $counterText"
                    }
                    .testTag("adhkar_counter_button"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                    val stroke = 6.dp.toPx()
                    drawArc(
                        color = EmeraldBorderSoft.copy(alpha = 0.4f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    if (ringProgress > 0f) {
                        drawArc(
                            color = EmeraldBorderBase,
                            startAngle = -90f,
                            sweepAngle = 360f * ringProgress,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (isComplete) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldBorderBase,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = counterText,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimaryWhite
                        )
                    } else {
                        Text(
                            text = PrayerTimeEngine.formatNumber(doneCount, useEasternDigits),
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimaryWhite
                        )
                        Text(
                            text = "/ ${PrayerTimeEngine.formatNumber(targetCount, useEasternDigits)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextSecondaryMint
                        )
                    }
                }
            }
        }

        Text(
            text = counterLabel,
            style = MaterialTheme.typography.labelMedium,
            color = if (isComplete) EmeraldBorderBase else TextSecondaryMint,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        // Previous / Next navigation row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onPrevious,
                enabled = currentIndex > 0,
                colors = emeraldOutlinedButtonColors(),
                border = emeraldOutlinedButtonBorder(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("adhkar_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.adhkar_previous),
                    fontWeight = FontWeight.Bold
                )
            }

            EmeraldGradientButton(
                onClick = onNext,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("adhkar_next_button")
            ) {
                Text(
                    text = stringResource(R.string.adhkar_next),
                    color = TextPrimaryWhite,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = TextPrimaryWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AdhkarCompletionScreen(
    onBackHome: () -> Unit,
    onRestart: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("adhkar_finish_screen"),
        contentAlignment = Alignment.Center
    ) {
        EmeraldGradientCard(shape = RoundedCornerShape(24.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                EmeraldCircleIcon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    circleSize = 72.dp,
                    iconSize = 40.dp
                )
                Text(
                    text = stringResource(R.string.adhkar_finish_message),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = QuranUthmaniFontFamily,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TextPrimaryWhite,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("adhkar_finish_message")
                )
                Spacer(modifier = Modifier.height(4.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EmeraldGradientButton(
                        onClick = onBackHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("adhkar_back_home_button")
                    ) {
                        Text(
                            text = stringResource(R.string.adhkar_back_home),
                            color = TextPrimaryWhite,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    OutlinedButton(
                        onClick = onRestart,
                        colors = emeraldOutlinedButtonColors(),
                        border = emeraldOutlinedButtonBorder(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("adhkar_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.adhkar_restart),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdhkarReminderCard(
    morningEnabled: Boolean,
    eveningEnabled: Boolean,
    onToggleMorning: (Boolean) -> Unit,
    onToggleEvening: (Boolean) -> Unit
) {
    EmeraldGradientCard(shape = RoundedCornerShape(18.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmeraldCircleIcon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    circleSize = 34.dp,
                    iconSize = 18.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.adhkar_reminders_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimaryWhite
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.adhkar_morning_reminder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimaryWhite,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = morningEnabled,
                    onCheckedChange = onToggleMorning,
                    colors = emeraldSwitchColors()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.adhkar_evening_reminder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimaryWhite,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = eveningEnabled,
                    onCheckedChange = onToggleEvening,
                    colors = emeraldSwitchColors()
                )
            }
        }
    }
}
