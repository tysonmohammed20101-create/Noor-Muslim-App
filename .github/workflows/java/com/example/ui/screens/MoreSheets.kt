package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.FloatingTasbihService
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AdhkarRepository
import com.example.domain.model.AdhanMode
import com.example.domain.model.AdhanSettings
import com.example.domain.model.CalcMethodOption
import com.example.domain.model.CalculationConfig
import com.example.domain.model.HighLatOption
import com.example.domain.model.MadhabOption
import com.example.domain.model.MuezzinVoice
import com.example.domain.model.PrayerType
import com.example.domain.prayer.PrayerTimeEngine
import androidx.compose.ui.graphics.Color
import com.example.ui.components.EmeraldCircleIcon
import com.example.ui.components.EmeraldGradientButton
import com.example.ui.components.EmeraldGradientCard
import com.example.ui.components.LocalReduceMotion
import com.example.ui.components.pressScale
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CardGradientEnd
import com.example.ui.theme.CardSurfaceBrush
import com.example.ui.theme.DeepestEmerald
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.EmeraldSelected
import com.example.ui.theme.IconCircleGreen
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint

@Composable
internal fun emeraldFilterChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = CardGradientEnd,
    labelColor = TextSecondaryMint,
    iconColor = TextPrimaryWhite,
    selectedContainerColor = EmeraldSelected,
    selectedLabelColor = TextPrimaryWhite,
    selectedLeadingIconColor = TextPrimaryWhite
)

@Composable
internal fun emeraldFilterChipBorder(selected: Boolean) = BorderStroke(
    width = if (selected) 1.5.dp else 1.dp,
    color = if (selected) TextPrimaryWhite else EmeraldBorderSoft
)

@Composable
internal fun emeraldSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = TextPrimaryWhite,
    checkedTrackColor = IconCircleGreen,
    checkedBorderColor = TextPrimaryWhite,
    uncheckedThumbColor = TextSecondaryMint,
    uncheckedTrackColor = DeepestEmerald,
    uncheckedBorderColor = EmeraldBorderBase
)

@Composable
internal fun emeraldSliderColors() = SliderDefaults.colors(
    thumbColor = TextPrimaryWhite,
    activeTrackColor = TextPrimaryWhite,
    inactiveTrackColor = EmeraldBorderSoft
)

@Composable
internal fun emeraldOutlinedButtonColors() = ButtonDefaults.outlinedButtonColors(
    contentColor = TextPrimaryWhite
)

@Composable
internal fun emeraldOutlinedButtonBorder() = BorderStroke(1.dp, EmeraldBorderBase)

@Composable
fun TasbihSheet(
    count: Int,
    target: Int,
    phraseIndex: Int,
    useEasternDigits: Boolean,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onSelectTarget: (Int) -> Unit,
    onSelectPhrase: (Int) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isFloatingRunning by FloatingTasbihService.isRunningFlow.collectAsStateWithLifecycle()
    var showOverlayPermDialog by remember { mutableStateOf(false) }
    val phrase = AdhkarRepository.tasbihPhrases.getOrElse(phraseIndex) { AdhkarRepository.tasbihPhrases.first() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            stringResource(R.string.tasbih_title),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimaryWhite
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdhkarRepository.tasbihPhrases.forEachIndexed { idx, p ->
                val selected = idx == phraseIndex
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPhrase(idx) },
                    label = { Text(p.second, color = TextPrimaryWhite) },
                    colors = emeraldFilterChipColors(),
                    border = emeraldFilterChipBorder(selected)
                )
            }
        }

        Text(
            text = phrase.first,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = AmiriFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = TextPrimaryWhite,
            textAlign = TextAlign.Center
        )
        Text(
            text = phrase.third,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondaryMint,
            textAlign = TextAlign.Center
        )

        val tapInteraction = remember { MutableInteractionSource() }
        val reduceMotion = LocalReduceMotion.current
        Box(
            modifier = Modifier
                .size(180.dp)
                .pressScale(tapInteraction, pressedScale = 0.93f)
                .clip(CircleShape)
                .background(brush = CardSurfaceBrush)
                .border(2.dp, EmeraldBorderBase.copy(alpha = 0.65f), CircleShape)
                .clickable(
                    interactionSource = tapInteraction,
                    indication = androidx.compose.material3.ripple(),
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onIncrement()
                    }
                )
                .testTag("tasbih_tap_circle"),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(
                    targetState = count,
                    transitionSpec = {
                        if (reduceMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.85f, animationSpec = tween(200))) togetherWith
                                fadeOut(tween(120))
                        }
                    },
                    label = "tasbihCountAnim"
                ) { animatedCount ->
                    Text(
                        text = PrayerTimeEngine.formatNumber(animatedCount, useEasternDigits),
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimaryWhite
                    )
                }
                Text(
                    text = stringResource(
                        R.string.tasbih_target,
                        PrayerTimeEngine.formatNumber(target, useEasternDigits)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondaryMint
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(33, 99, 100).forEach { t ->
                val selected = target == t
                FilterChip(
                    selected = selected,
                    onClick = { onSelectTarget(t) },
                    label = { Text(PrayerTimeEngine.formatNumber(t, useEasternDigits), color = TextPrimaryWhite) },
                    colors = emeraldFilterChipColors(),
                    border = emeraldFilterChipBorder(selected)
                )
            }
            OutlinedButton(
                onClick = onReset,
                colors = emeraldOutlinedButtonColors(),
                border = emeraldOutlinedButtonBorder()
            ) {
                EmeraldCircleIcon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    circleSize = 28.dp,
                    iconSize = 16.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.tasbih_reset), color = TextPrimaryWhite)
            }
        }

        // Launch / stop Floating Tasbih overlay above other apps
        EmeraldGradientButton(
            onClick = {
                if (isFloatingRunning) {
                    FloatingTasbihService.stop(context)
                } else if (Settings.canDrawOverlays(context)) {
                    FloatingTasbihService.start(context)
                } else {
                    showOverlayPermDialog = true
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("floating_tasbih_toggle_button")
        ) {
            EmeraldCircleIcon(
                imageVector = if (isFloatingRunning) Icons.Rounded.Stop else Icons.Outlined.Layers,
                contentDescription = null,
                circleSize = 28.dp,
                iconSize = 16.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(
                    if (isFloatingRunning) R.string.floating_tasbih_stop else R.string.floating_tasbih_start
                ),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimaryWhite
            )
        }
    }

    if (showOverlayPermDialog) {
        AlertDialog(
            onDismissRequest = { showOverlayPermDialog = false },
            containerColor = CardGradientEnd,
            titleContentColor = TextPrimaryWhite,
            textContentColor = TextSecondaryMint,
            title = {
                Text(
                    text = stringResource(R.string.floating_tasbih_perm_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.floating_tasbih_perm_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOverlayPermDialog = false
                        runCatching {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        }.onFailure {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                            }
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.floating_tasbih_perm_grant),
                        color = TextPrimaryWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverlayPermDialog = false }) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = TextSecondaryMint
                    )
                }
            }
        )
    }
}

@Composable
fun AdhkarSheet(useEasternDigits: Boolean) {
    var tab by remember { mutableIntStateOf(0) }
    val counts = remember { mutableStateMapOf<String, Int>() }
    val items = remember(tab) {
        AdhkarRepository.items.filter { if (tab == 0) it.isMorning else it.isEvening }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            stringResource(R.string.adhkar_title),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimaryWhite
        )
        PrimaryTabRow(
            selectedTabIndex = tab,
            containerColor = CardGradientEnd,
            contentColor = TextPrimaryWhite
        ) {
            Tab(
                selected = tab == 0,
                onClick = { tab = 0 },
                selectedContentColor = TextPrimaryWhite,
                unselectedContentColor = TextSecondaryMint,
                text = { Text(stringResource(R.string.adhkar_morning)) }
            )
            Tab(
                selected = tab == 1,
                onClick = { tab = 1 },
                selectedContentColor = TextPrimaryWhite,
                unselectedContentColor = TextSecondaryMint,
                text = { Text(stringResource(R.string.adhkar_evening)) }
            )
        }
        LazyColumn(
            modifier = Modifier.height(420.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items, key = { it.id }) { item ->
                val done = counts[item.id] ?: 0
                val isComplete = done >= item.targetCount
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            brush = if (isComplete) {
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(EmeraldSelected, EmeraldSelected)
                                )
                            } else CardSurfaceBrush
                        )
                        .border(
                            width = if (isComplete) 1.2.dp else 0.8.dp,
                            color = if (isComplete) EmeraldBorderBase else EmeraldBorderSoft,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            counts[item.id] = (done + 1).coerceAtMost(item.targetCount)
                        }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimaryWhite
                        )
                        Text(
                            text = "${PrayerTimeEngine.formatNumber(done, useEasternDigits)} / ${PrayerTimeEngine.formatNumber(item.targetCount, useEasternDigits)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondaryMint
                        )
                    }
                    Text(
                        text = item.arabic,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextPrimaryWhite,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = item.benefit,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryMint
                    )
                    Text(
                        text = item.reference,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldBorderBase
                    )
                }
            }
        }
    }
}

@Composable
fun AdhanSettingsSheet(
    settings: AdhanSettings,
    useEasternDigits: Boolean,
    canExactAlarm: Boolean,
    isAdhanPlaying: Boolean,
    previewingVoiceId: String?,
    hasNotificationPermission: Boolean,
    onSetMuted: (Boolean) -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onUpdateMode: (PrayerType, AdhanMode) -> Unit,
    onUpdatePreReminder: (Int) -> Unit,
    onUpdateVoice: (String) -> Unit,
    onUpdateFajrVoice: (String) -> Unit,
    onUpdatePrayerVoice: (PrayerType, String?) -> Unit,
    onUpdateDistinctFajr: (Boolean) -> Unit,
    onUpdateVolume: (Int) -> Unit,
    onPreview: (PrayerType) -> Unit,
    onTogglePreviewVoice: (String) -> Unit,
    onStop: () -> Unit,
    onTest1Min: () -> Unit
) {
    var showMuezzinPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showMuezzinPicker) {
            MuezzinPickerView(
                settings = settings,
                isAdhanPlaying = isAdhanPlaying,
                previewingVoiceId = previewingVoiceId,
                onBack = { showMuezzinPicker = false },
                onSelectGeneralVoice = onUpdateVoice,
                onSelectFajrVoice = onUpdateFajrVoice,
                onSelectPerPrayerVoice = onUpdatePrayerVoice,
                onUpdateDistinctFajr = onUpdateDistinctFajr,
                onTogglePreviewVoice = onTogglePreviewVoice
            )
            return@Column
        }

        Text(
            stringResource(R.string.adhan_settings),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = TextPrimaryWhite
        )

        // Prominent Mute Adhan Audio Switch at the VERY TOP of this page ONLY
        EmeraldGradientCard(
            shape = RoundedCornerShape(18.dp),
            borderColor = if (settings.isMuted) EmeraldBorderBase else EmeraldBorderSoft,
            borderWidth = if (settings.isMuted) 1.5.dp else 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmeraldCircleIcon(
                        imageVector = if (settings.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.mute_adhan_switch_title),
                        circleSize = 42.dp,
                        iconSize = 22.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.mute_adhan_switch_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimaryWhite
                        )
                        Text(
                            text = stringResource(R.string.mute_adhan_switch_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryMint
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = settings.isMuted,
                        onCheckedChange = onSetMuted,
                        colors = emeraldSwitchColors(),
                        modifier = Modifier.testTag("adhan_settings_mute_switch")
                    )
                }
                if (isAdhanPlaying) {
                    EmeraldGradientButton(
                        onClick = onStop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("adhan_settings_stop_active_button")
                    ) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = null,
                            circleSize = 28.dp,
                            iconSize = 16.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.stop_adhan),
                            color = TextPrimaryWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (!canExactAlarm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        stringResource(R.string.exact_alarm_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimaryWhite
                    )
                    Text(
                        stringResource(R.string.exact_alarm_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryMint
                    )
                    OutlinedButton(
                        onClick = onRequestExactAlarm,
                        colors = emeraldOutlinedButtonColors(),
                        border = emeraldOutlinedButtonBorder()
                    ) {
                        Text(stringResource(R.string.grant_permission), color = TextPrimaryWhite)
                    }
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            EmeraldGradientCard(shape = RoundedCornerShape(16.dp), borderColor = EmeraldBorderBase) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.NotificationsOff,
                            contentDescription = null,
                            circleSize = 36.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.notif_permission_denied_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimaryWhite
                            )
                            Text(
                                text = stringResource(R.string.notif_permission_denied_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryMint
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onRequestNotificationPermission,
                            colors = emeraldOutlinedButtonColors(),
                            border = emeraldOutlinedButtonBorder(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.allow_notification_permission), color = TextPrimaryWhite)
                        }
                        OutlinedButton(
                            onClick = onOpenNotificationSettings,
                            colors = emeraldOutlinedButtonColors(),
                            border = emeraldOutlinedButtonBorder(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.open_notification_settings), color = TextPrimaryWhite)
                        }
                    }
                }
            }
        }

        EmeraldGradientButton(
            onClick = onTest1Min,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("test_adhan_1min_button")
        ) {
            Text(stringResource(R.string.test_adhan_1_min), color = TextPrimaryWhite, fontWeight = FontWeight.Bold)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onPreview(PrayerType.DHUHR) },
                colors = emeraldOutlinedButtonColors(),
                border = emeraldOutlinedButtonBorder()
            ) {
                EmeraldCircleIcon(
                    imageVector = Icons.Outlined.VolumeUp,
                    contentDescription = null,
                    circleSize = 28.dp,
                    iconSize = 16.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.preview_adhan), color = TextPrimaryWhite)
            }
            OutlinedButton(
                onClick = onStop,
                colors = emeraldOutlinedButtonColors(),
                border = emeraldOutlinedButtonBorder()
            ) {
                EmeraldCircleIcon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = null,
                    circleSize = 28.dp,
                    iconSize = 16.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.stop_adhan), color = TextPrimaryWhite)
            }
        }

        Text(
            text = "${stringResource(R.string.adhan_volume)}: ${PrayerTimeEngine.formatNumber(settings.volumePercent, useEasternDigits)}٪",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimaryWhite
        )
        Slider(
            value = settings.volumePercent.toFloat(),
            onValueChange = { onUpdateVolume(it.toInt()) },
            valueRange = 10f..100f,
            colors = emeraldSliderColors()
        )

        val reminderText = if (settings.prePrayerReminderMinutes == 0) {
            stringResource(R.string.reminder_off)
        } else {
            "${PrayerTimeEngine.formatNumber(settings.prePrayerReminderMinutes, useEasternDigits)} ${stringResource(R.string.minutes_short)}"
        }
        Text(
            text = "${stringResource(R.string.pre_prayer_reminder)}: $reminderText",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimaryWhite
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0, 5, 10, 15).forEach { mins ->
                val selected = settings.prePrayerReminderMinutes == mins
                val label = if (mins == 0) {
                    stringResource(R.string.reminder_off)
                } else {
                    stringResource(
                        R.string.reminder_minutes_chip,
                        PrayerTimeEngine.formatNumber(mins, useEasternDigits)
                    )
                }
                FilterChip(
                    selected = selected,
                    onClick = { onUpdatePreReminder(mins) },
                    label = { Text(label, color = TextPrimaryWhite) },
                    colors = emeraldFilterChipColors(),
                    border = emeraldFilterChipBorder(selected),
                    modifier = Modifier.testTag("pre_reminder_chip_$mins")
                )
            }
        }

        Text(
            stringResource(R.string.per_prayer_alert_mode),
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimaryWhite
        )
        PrayerType.entries.filter { it.supportsAdhan }.forEach { prayer ->
            val current = settings.modes[prayer] ?: AdhanMode.FULL_ADHAN
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(prayer.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimaryWhite
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AdhanMode.entries.forEach { mode ->
                        val selected = current == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateMode(prayer, mode) },
                            label = { Text(stringResource(mode.labelRes), color = TextPrimaryWhite) },
                            colors = emeraldFilterChipColors(),
                            border = emeraldFilterChipBorder(selected)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = EmeraldBorderSoft)
        val generalVoiceName = MuezzinVoice.fromId(settings.muezzinVoiceId).displayName
        val fajrVoiceName = MuezzinVoice.fromId(settings.fajrMuezzinVoiceId).displayName
        val muezzinSummary = if (settings.distinctFajrAdhan) {
            "$generalVoiceName • ${stringResource(R.string.prayer_fajr)}: $fajrVoiceName"
        } else {
            generalVoiceName
        }
        EmeraldGradientCard(
            shape = RoundedCornerShape(18.dp),
            borderColor = EmeraldBorderBase,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showMuezzinPicker = true }
                .testTag("open_muezzin_picker_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EmeraldCircleIcon(
                    imageVector = Icons.Outlined.RecordVoiceOver,
                    contentDescription = stringResource(R.string.muezzin_voice),
                    circleSize = 44.dp,
                    iconSize = 24.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.muezzin_voice),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimaryWhite
                    )
                    Text(
                        text = muezzinSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryMint
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TextPrimaryWhite,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun CalculationSettingsSheet(
    config: CalculationConfig,
    onMethod: (CalcMethodOption) -> Unit,
    onMadhab: (MadhabOption) -> Unit,
    onHighLat: (HighLatOption) -> Unit,
    onOffset: (PrayerType, Int) -> Unit,
    onUse24H: (Boolean) -> Unit,
    onHijriAdj: (Int) -> Unit
) {
    val useEasternDigits = config.useEasternDigits
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.calculation_settings),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimaryWhite
        )

        Text(
            stringResource(R.string.calculation_method),
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimaryWhite
        )
        CalcMethodOption.entries.forEach { method ->
            val selected = config.method == method
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onMethod(method) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        method.displayName,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (selected) TextPrimaryWhite else TextSecondaryMint
                    )
                    Text(
                        method.authorityNote,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryMint
                    )
                }
            }
        }

        HorizontalDivider(color = EmeraldBorderSoft)
        Text(
            stringResource(R.string.asr_madhab),
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimaryWhite
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MadhabOption.entries.forEach { m ->
                val selected = config.madhab == m
                FilterChip(
                    selected = selected,
                    onClick = { onMadhab(m) },
                    label = { Text(stringResource(m.labelRes), color = TextPrimaryWhite) },
                    colors = emeraldFilterChipColors(),
                    border = emeraldFilterChipBorder(selected)
                )
            }
        }

        Text(
            stringResource(R.string.high_latitude_rule),
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimaryWhite
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HighLatOption.entries.forEach { h ->
                val selected = config.highLat == h
                FilterChip(
                    selected = selected,
                    onClick = { onHighLat(h) },
                    label = { Text(h.displayName, color = TextPrimaryWhite) },
                    colors = emeraldFilterChipColors(),
                    border = emeraldFilterChipBorder(selected)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.clock_format), color = TextPrimaryWhite)
            Switch(
                checked = config.use24Hour,
                onCheckedChange = onUse24H,
                colors = emeraldSwitchColors()
            )
        }

        val hijriAdjText = "${PrayerTimeEngine.formatNumber(config.hijriDayAdjustment, useEasternDigits)} ${stringResource(R.string.days_label)}"
        Text(
            text = "${stringResource(R.string.hijri_adjustment)}: $hijriAdjText",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimaryWhite
        )
        Slider(
            value = config.hijriDayAdjustment.toFloat(),
            onValueChange = { onHijriAdj(it.toInt()) },
            valueRange = -3f..3f,
            steps = 5,
            colors = emeraldSliderColors()
        )

        Text(
            stringResource(R.string.minute_adjustments),
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimaryWhite
        )
        PrayerType.entries.forEach { type ->
            val current = config.offsetsMinutes[type] ?: 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(type.labelRes), color = TextPrimaryWhite, modifier = Modifier.weight(1f))
                IconButton(onClick = { onOffset(type, current - 1) }) {
                    Text("−", style = MaterialTheme.typography.titleLarge, color = TextPrimaryWhite)
                }
                Text(
                    text = "${PrayerTimeEngine.formatNumber(current, useEasternDigits)} ${stringResource(R.string.minutes_short)}",
                    color = TextPrimaryWhite,
                    style = MaterialTheme.typography.labelLarge
                )
                IconButton(onClick = { onOffset(type, current + 1) }) {
                    Text("+", style = MaterialTheme.typography.titleLarge, color = TextPrimaryWhite)
                }
            }
        }
    }
}

@Composable
fun BatteryGuideSheet(onOpenBatterySettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            stringResource(R.string.battery_guide_title),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimaryWhite
        )
        Text(
            stringResource(R.string.battery_guide_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondaryMint
        )
        listOf(
            "شاومي (Xiaomi / HyperOS)" to "الإعدادات ← التطبيقات ← إدارة التطبيقات ← نور المسلم ← موفّر البطارية ← بلا قيود. وفعّل التشغيل التلقائي.",
            "سامسونج (Samsung)" to "الإعدادات ← التطبيقات ← نور المسلم ← البطارية ← غير مقيّد. وأزله من قائمة التطبيقات الخاملة.",
            "هواوي وهونر (Huawei / Honor)" to "الإعدادات ← البطارية ← تشغيل التطبيقات ← إدارة يدوية ← فعّل التشغيل التلقائي والعمل في الخلفية.",
            "أوبو وريلمي وون بلس (Oppo / Realme)" to "الإعدادات ← البطارية ← إدارة بطارية التطبيقات ← نور المسلم ← اسمح بالنشاط في الخلفية والتشغيل التلقائي.",
            "فيفو (Vivo)" to "الإعدادات ← البطارية ← استهلاك الطاقة العالي في الخلفية ← فعّل تطبيق نور المسلم."
        ).forEach { (brand, tip) ->
            EmeraldGradientCard(shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(brand, style = MaterialTheme.typography.titleSmall, color = TextPrimaryWhite)
                    Text(tip, style = MaterialTheme.typography.bodyMedium, color = TextSecondaryMint)
                }
            }
        }
        EmeraldGradientButton(onClick = onOpenBatterySettings, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.open_battery_settings), color = TextPrimaryWhite, fontWeight = FontWeight.Bold)
        }
    }
}
