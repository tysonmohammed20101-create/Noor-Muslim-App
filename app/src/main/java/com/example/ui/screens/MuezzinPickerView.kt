package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AdhanSettings
import com.example.domain.model.MuezzinVoice
import com.example.domain.model.PrayerType
import com.example.ui.components.EmeraldCircleIcon
import com.example.ui.components.EmeraldGradientCard
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.EmeraldSelected
import com.example.ui.theme.IconCircleGreen
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint

@Composable
fun MuezzinPickerView(
    settings: AdhanSettings,
    isAdhanPlaying: Boolean,
    previewingVoiceId: String?,
    onBack: () -> Unit,
    onSelectGeneralVoice: (String) -> Unit,
    onSelectFajrVoice: (String) -> Unit,
    onSelectPerPrayerVoice: (PrayerType, String?) -> Unit,
    onUpdateDistinctFajr: (Boolean) -> Unit,
    onTogglePreviewVoice: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var expandedPrayer by remember { mutableStateOf<PrayerType?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with Back button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("muezzin_picker_back")
            ) {
                EmeraldCircleIcon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    circleSize = 38.dp,
                    iconSize = 20.dp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.muezzin_voice),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimaryWhite
                )
                Text(
                    text = stringResource(R.string.muezzin_picker_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryMint
                )
            }
        }

        // Section 1: General Adhan (all prayers)
        Text(
            text = stringResource(R.string.muezzin_general_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimaryWhite
        )
        MuezzinVoice.standardVoices.forEach { voice ->
            val isSelected = settings.muezzinVoiceId == voice.id
            val isPlayingThis = isAdhanPlaying && previewingVoiceId == voice.id
            MuezzinCard(
                voice = voice,
                subtitle = null,
                isSelected = isSelected,
                isPlaying = isPlayingThis,
                isFajrIcon = false,
                onSelect = { onSelectGeneralVoice(voice.id) },
                onTogglePreview = { onTogglePreviewVoice(voice.id) },
                modifier = Modifier.testTag("muezzin_general_${voice.id}")
            )
        }

        HorizontalDivider(color = EmeraldBorderSoft)

        // Section 2: Dedicated Fajr Adhan
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.muezzin_fajr_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimaryWhite
                )
                Text(
                    text = stringResource(R.string.muezzin_fajr_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryMint
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = settings.distinctFajrAdhan,
                onCheckedChange = onUpdateDistinctFajr,
                colors = emeraldSwitchColors(),
                modifier = Modifier.testTag("muezzin_distinct_fajr_switch")
            )
        }

        if (settings.distinctFajrAdhan) {
            MuezzinVoice.fajrVoices.forEach { voice ->
                val isSelected = settings.fajrMuezzinVoiceId == voice.id
                val isPlayingThis = isAdhanPlaying && previewingVoiceId == voice.id
                MuezzinCard(
                    voice = voice,
                    subtitle = if (voice.isFajrOnly) stringResource(R.string.muezzin_fajr_subtitle) else null,
                    isSelected = isSelected,
                    isPlaying = isPlayingThis,
                    isFajrIcon = voice.isFajrOnly,
                    onSelect = { onSelectFajrVoice(voice.id) },
                    onTogglePreview = { onTogglePreviewVoice(voice.id) },
                    modifier = Modifier.testTag("muezzin_fajr_${voice.id}")
                )
            }
        }

        HorizontalDivider(color = EmeraldBorderSoft)

        // Section 3: Per-prayer custom muezzin override
        Text(
            text = stringResource(R.string.muezzin_per_prayer_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimaryWhite
        )
        PrayerType.entries.filter { it.supportsAdhan }.forEach { prayer ->
            val overrideId = settings.perPrayerMuezzinIds[prayer]
            val activeVoiceLabel = if (overrideId.isNullOrBlank()) {
                if (prayer == PrayerType.FAJR && settings.distinctFajrAdhan) {
                    MuezzinVoice.fromId(settings.fajrMuezzinVoiceId).displayName
                } else {
                    stringResource(R.string.muezzin_per_prayer_default)
                }
            } else {
                MuezzinVoice.fromId(overrideId).displayName
            }
            val isExpanded = expandedPrayer == prayer
            val availableVoices = if (prayer == PrayerType.FAJR) {
                MuezzinVoice.fajrVoices
            } else {
                MuezzinVoice.standardVoices
            }

            EmeraldGradientCard(
                shape = RoundedCornerShape(16.dp),
                borderColor = if (isExpanded) EmeraldBorderBase else EmeraldBorderSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedPrayer = if (isExpanded) null else prayer }
                    .testTag("muezzin_prayer_row_${prayer.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(prayer.labelRes),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimaryWhite
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = activeVoiceLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryMint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isExpanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val defaultSelected = overrideId.isNullOrBlank()
                            FilterChip(
                                selected = defaultSelected,
                                onClick = { onSelectPerPrayerVoice(prayer, null) },
                                label = {
                                    Text(
                                        stringResource(R.string.muezzin_per_prayer_default),
                                        color = TextPrimaryWhite
                                    )
                                },
                                colors = emeraldFilterChipColors(),
                                border = emeraldFilterChipBorder(defaultSelected)
                            )
                            availableVoices.forEach { v ->
                                val selected = overrideId == v.id
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectPerPrayerVoice(prayer, v.id) },
                                    label = { Text(v.displayName, color = TextPrimaryWhite) },
                                    colors = emeraldFilterChipColors(),
                                    border = emeraldFilterChipBorder(selected)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun MuezzinCard(
    voice: MuezzinVoice,
    subtitle: String?,
    isSelected: Boolean,
    isPlaying: Boolean,
    isFajrIcon: Boolean,
    onSelect: () -> Unit,
    onTogglePreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    EmeraldGradientCard(
        shape = RoundedCornerShape(18.dp),
        borderColor = if (isSelected) TextPrimaryWhite else EmeraldBorderSoft,
        borderWidth = if (isSelected) 1.5.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmeraldCircleIcon(
                imageVector = when {
                    isPlaying -> Icons.Outlined.GraphicEq
                    isFajrIcon -> Icons.Outlined.NightsStay
                    else -> Icons.Outlined.RecordVoiceOver
                },
                contentDescription = voice.displayName,
                circleSize = 42.dp,
                iconSize = 22.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = voice.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimaryWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryMint,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isSelected) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(R.string.muezzin_selected),
                    tint = TextPrimaryWhite,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Surface(
                onClick = onTogglePreview,
                shape = RoundedCornerShape(50),
                color = if (isPlaying) EmeraldSelected else IconCircleGreen,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isPlaying) TextPrimaryWhite else EmeraldBorderBase
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("muezzin_preview_${voice.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(
                            if (isPlaying) R.string.muezzin_stop_preview else R.string.muezzin_listen
                        ),
                        tint = TextPrimaryWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            if (isPlaying) R.string.muezzin_stop_preview else R.string.muezzin_listen
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimaryWhite
                    )
                }
            }
        }
    }
}
