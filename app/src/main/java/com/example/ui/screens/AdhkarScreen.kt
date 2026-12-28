package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.theme.CardGradientStart
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.EmeraldSelected
import com.example.ui.theme.QuranUthmaniFontFamily
import com.example.ui.theme.ScreenGradientTop
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint
import kotlinx.coroutines.launch

private data class AdhkarSectionBlock(
    val key: String,
    val title: String,
    val items: List<HisnDhikr>
)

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

    BackHandler {
        if (!preset.showAllChaptersInitially) {
            onBack()
        } else if (selectedChapter != null) {
            selectedChapter = null
            showChaptersIndex = true
        } else {
            onBack()
        }
    }

    LaunchedEffect(preset, selectedChapter, reloadNonce) {
        isLoading = true
        errorMsg = null
        val force = reloadNonce > 0
        if (selectedChapter != null) {
            val ch = selectedChapter!!
            repository.getChapterItems(ch.id, AdhkarSplitMode.ALL, forceRefresh = force)
                .onSuccess { (title, list, cached) ->
                    sections = listOf(AdhkarSectionBlock("c_${ch.id}", title.ifBlank { ch.title }, list))
                    isOfflineCache = cached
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
                        if (preset.showAllChaptersInitially && selectedChapter != null) {
                            selectedChapter = null
                            showChaptersIndex = true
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
                        color = TextPrimaryWhite
                    )
                }
                if (!showChaptersIndex && sections.isNotEmpty()) {
                    IconButton(
                        onClick = { counters.clear() },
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

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (showReminders && selectedChapter == null) {
                            item {
                                AdhkarReminderCard(
                                    morningEnabled = morningReminderEnabled,
                                    eveningEnabled = eveningReminderEnabled,
                                    onToggleMorning = onToggleMorningReminder,
                                    onToggleEvening = onToggleEveningReminder
                                )
                            }
                        }

                        if (!preset.showAllChaptersInitially) {
                            item {
                                OutlinedButton(
                                    onClick = {
                                        showChaptersIndex = true
                                        selectedChapter = null
                                        scope.launch {
                                            if (chapters.isEmpty()) {
                                                repository.getChapters()
                                                    .onSuccess { (list, cached) ->
                                                        chapters = list
                                                        isOfflineCache = cached
                                                    }
                                            }
                                        }
                                    },
                                    colors = emeraldOutlinedButtonColors(),
                                    border = emeraldOutlinedButtonBorder(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(R.string.adhkar_all_chapters),
                                        color = TextPrimaryWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        sections.forEach { block ->
                            if (sections.size > 1) {
                                item(key = "hdr_${block.key}") {
                                    Text(
                                        text = block.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = EmeraldBorderBase,
                                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                                    )
                                }
                            }
                            items(block.items, key = { "${block.key}_${it.id}" }) { dhikr ->
                                val itemKey = "${block.key}_${dhikr.id}"
                                val done = counters[itemKey] ?: 0
                                val isComplete = done >= dhikr.repeat
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(ScreenGradientTop)
                                        .border(
                                            width = if (isComplete) 1.8.dp else 1.dp,
                                            color = if (isComplete) EmeraldBorderBase else EmeraldBorderSoft,
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        .clickable {
                                            if (done < dhikr.repeat) {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                counters[itemKey] = done + 1
                                            }
                                        }
                                        .padding(16.dp)
                                        .testTag("dhikr_card_$itemKey"),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = dhikr.text,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = QuranUthmaniFontFamily,
                                            fontSize = 26.sp,
                                            lineHeight = 46.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = TextPrimaryWhite,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    HorizontalDivider(color = EmeraldBorderSoft.copy(alpha = 0.55f))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isComplete) {
                                                EmeraldCircleIcon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = stringResource(R.string.adhkar_completed),
                                                    circleSize = 30.dp,
                                                    iconSize = 18.dp
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = stringResource(R.string.adhkar_completed),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = TextPrimaryWhite
                                                )
                                            } else {
                                                Text(
                                                    text = stringResource(R.string.adhkar_repeat_label),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = TextSecondaryMint
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${PrayerTimeEngine.formatNumber(done, useEasternDigits)} / ${PrayerTimeEngine.formatNumber(dhikr.repeat, useEasternDigits)}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimaryWhite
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
