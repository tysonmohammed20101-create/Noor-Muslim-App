package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.AdhanMode
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.domain.model.CalcMethodOption
import com.example.domain.model.HighLatOption
import com.example.domain.model.MadhabOption
import com.example.domain.model.PrayerType
import com.example.domain.prayer.PrayerTimeEngine
import com.example.service.AlarmScheduler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.ui.components.EmeraldCircleIcon
import com.example.ui.components.EmeraldGradientCard
import com.example.ui.components.StaggeredEntrance
import com.example.ui.state.MainUiState
import com.example.ui.theme.AppScreenBackgroundBrush
import com.example.ui.theme.CardGradientEnd
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
    state: MainUiState,
    isAdhanPlaying: Boolean,
    previewingVoiceId: String?,
    onSetAdhanMuted: (Boolean) -> Unit,
    onUpdateCalcMethod: (CalcMethodOption) -> Unit,
    onUpdateMadhab: (MadhabOption) -> Unit,
    onUpdateHighLat: (HighLatOption) -> Unit,
    onUpdateOffset: (PrayerType, Int) -> Unit,
    onUpdateUse24Hour: (Boolean) -> Unit,
    onUpdateUseEasternDigits: (Boolean) -> Unit,
    onUpdateHijriAdj: (Int) -> Unit,
    onUpdateRamadanMode: (Boolean) -> Unit,
    onUpdateAdhanMode: (PrayerType, AdhanMode) -> Unit,
    onUpdatePreReminder: (Int) -> Unit,
    onUpdateMuezzinVoice: (String) -> Unit,
    onUpdateFajrMuezzinVoice: (String) -> Unit,
    onUpdatePrayerMuezzinVoice: (PrayerType, String?) -> Unit,
    onUpdateDistinctFajr: (Boolean) -> Unit,
    onUpdateAdhanVolume: (Int) -> Unit,
    onPreviewAdhan: (PrayerType) -> Unit,
    onTogglePreviewMuezzinVoice: (String) -> Unit,
    onStopAdhan: () -> Unit,
    onTestAdhanIn1Min: () -> Unit,
    onUpdateThemeMode: (AppThemeMode) -> Unit,
    onUpdateLanguage: (String) -> Unit,
    onIncrementTasbih: () -> Unit,
    onResetTasbih: () -> Unit,
    onSetTasbihTarget: (Int) -> Unit,
    onSetTasbihPhrase: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val useEasternDigits = state.calcConfig.useEasternDigits
    var showTasbih by remember { mutableStateOf(false) }
    var showAdhanSettings by remember { mutableStateOf(false) }
    var showCalcSettings by remember { mutableStateOf(false) }
    var showBatteryGuide by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }

    val checkNotifPerm: () -> Boolean = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }
    var hasNotificationPermission by remember { mutableStateOf(checkNotifPerm()) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasNotificationPermission = granted }

    val openNotificationSettings: () -> Unit = {
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            }
            context.startActivity(intent)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .testTag("more_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                StaggeredEntrance(index = 0) {
                    Text(
                        text = stringResource(R.string.more_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimaryWhite,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }

            // العبادات اليومية
            item {
                StaggeredEntrance(index = 1) {
                SectionCard(title = stringResource(R.string.daily_worship)) {
                MoreRowItem(
                    icon = Icons.Outlined.TouchApp,
                    title = stringResource(R.string.tasbih_title),
                    subtitle = "${PrayerTimeEngine.formatNumber(state.tasbihCount, useEasternDigits)} / ${PrayerTimeEngine.formatNumber(state.tasbihTarget, useEasternDigits)}",
                    testTag = "open_tasbih_row",
                    onClick = { showTasbih = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmeraldCircleIcon(
                        imageVector = Icons.Outlined.Bedtime,
                        contentDescription = null,
                        circleSize = 36.dp,
                        iconSize = 20.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.ramadan_mode),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimaryWhite
                        )
                        Text(
                            stringResource(R.string.ramadan_mode_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryMint
                        )
                    }
                    Switch(
                        checked = state.calcConfig.ramadanMode,
                        onCheckedChange = onUpdateRamadanMode,
                        colors = emeraldSwitchColors(),
                        modifier = Modifier.testTag("ramadan_mode_switch")
                    )
                }
            }
                }
            }

            // الصلاة والموثوقية
            item {
                StaggeredEntrance(index = 2) {
                SectionCard(title = stringResource(R.string.prayer_and_reliability)) {
                MoreRowItem(
                    icon = Icons.Outlined.NotificationsActive,
                    title = stringResource(R.string.adhan_settings),
                    subtitle = stringResource(R.string.adhan_settings_subtitle),
                    testTag = "open_adhan_settings_row",
                    onClick = { showAdhanSettings = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                MoreRowItem(
                    icon = Icons.Outlined.Calculate,
                    title = stringResource(R.string.calculation_settings),
                    subtitle = "${state.calcConfig.method.displayName} • ${stringResource(state.calcConfig.madhab.labelRes)}",
                    testTag = "open_calc_settings_row",
                    onClick = { showCalcSettings = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                MoreRowItem(
                    icon = Icons.Outlined.BatteryAlert,
                    title = stringResource(R.string.battery_guide_title),
                    subtitle = stringResource(R.string.battery_guide_subtitle),
                    testTag = "open_battery_guide_row",
                    onClick = { showBatteryGuide = true }
                )
            }
                }
            }

            // المظهر وشكل الأرقام
            item {
                StaggeredEntrance(index = 3) {
                SectionCard(title = stringResource(R.string.preferences_section)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            circleSize = 36.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            stringResource(R.string.theme_settings),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimaryWhite
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val selected = state.themeMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateThemeMode(mode) },
                                label = { Text(mode.displayName, color = TextPrimaryWhite) },
                                colors = emeraldFilterChipColors(),
                                border = emeraldFilterChipBorder(selected)
                            )
                        }
                    }
                }
                HorizontalDivider(color = EmeraldBorderSoft)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.FormatSize,
                            contentDescription = null,
                            circleSize = 36.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            stringResource(R.string.numeral_style_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimaryWhite
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = useEasternDigits,
                            onClick = { onUpdateUseEasternDigits(true) },
                            label = { Text(stringResource(R.string.numeral_eastern), color = TextPrimaryWhite) },
                            colors = emeraldFilterChipColors(),
                            border = emeraldFilterChipBorder(useEasternDigits),
                            modifier = Modifier.testTag("numeral_eastern_chip")
                        )
                        FilterChip(
                            selected = !useEasternDigits,
                            onClick = { onUpdateUseEasternDigits(false) },
                            label = { Text(stringResource(R.string.numeral_western), color = TextPrimaryWhite) },
                            colors = emeraldFilterChipColors(),
                            border = emeraldFilterChipBorder(!useEasternDigits),
                            modifier = Modifier.testTag("numeral_western_chip")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                val currentLangLabel = AppLanguage.displayNameFor(state.languageTag)
                MoreRowItem(
                    icon = Icons.Outlined.Language,
                    title = stringResource(R.string.language_title),
                    subtitle = currentLangLabel,
                    testTag = "open_language_picker_row",
                    onClick = { showLanguageSheet = true }
                )
            }
                }
            }

            // الخصوصية وتراخيص الخطوط المضمنة
            item {
                StaggeredEntrance(index = 4) {
                EmeraldGradientCard(shape = RoundedCornerShape(20.dp)) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.PrivacyTip,
                            contentDescription = null,
                            circleSize = 36.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                stringResource(R.string.privacy_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryWhite
                            )
                            Text(
                                text = stringResource(R.string.privacy_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryMint
                            )
                        }
                    }
                }
                }
            }

            item {
                StaggeredEntrance(index = 5) {
                EmeraldGradientCard(shape = RoundedCornerShape(20.dp)) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.FormatSize,
                            contentDescription = null,
                            circleSize = 36.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                stringResource(R.string.font_licenses_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryWhite
                            )
                            Text(
                                text = stringResource(R.string.font_licenses_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryMint
                            )
                        }
                    }
                }
                }
            }

            // حول التطبيق (مع الشعار الجديد هلال ونجمة)
            item {
                StaggeredEntrance(index = 6) {
                EmeraldGradientCard(shape = RoundedCornerShape(20.dp)) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = R.drawable.ic_app_logo,
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                stringResource(R.string.about_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryWhite
                            )
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldBorderBase
                            )
                            Text(
                                text = stringResource(R.string.translation_review_note),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryMint
                            )
                        }
                    }
                }
                }
            }
        }
    }

    if (showTasbih) {
        ModalBottomSheet(
            onDismissRequest = { showTasbih = false },
            containerColor = CardGradientEnd,
            contentColor = TextPrimaryWhite,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            TasbihSheet(
                count = state.tasbihCount,
                target = state.tasbihTarget,
                phraseIndex = state.tasbihPhraseIndex,
                useEasternDigits = useEasternDigits,
                onIncrement = onIncrementTasbih,
                onReset = onResetTasbih,
                onSelectTarget = onSetTasbihTarget,
                onSelectPhrase = onSetTasbihPhrase
            )
        }
    }

    if (showAdhanSettings) {
        ModalBottomSheet(
            onDismissRequest = { showAdhanSettings = false },
            containerColor = CardGradientEnd,
            contentColor = TextPrimaryWhite,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            AdhanSettingsSheet(
                settings = state.adhanSettings,
                useEasternDigits = useEasternDigits,
                canExactAlarm = AlarmScheduler.canScheduleExactAlarms(context),
                isAdhanPlaying = isAdhanPlaying,
                previewingVoiceId = previewingVoiceId,
                hasNotificationPermission = hasNotificationPermission,
                onSetMuted = onSetAdhanMuted,
                onRequestExactAlarm = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            )
                        }
                    }
                },
                onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onOpenNotificationSettings = openNotificationSettings,
                onUpdateMode = onUpdateAdhanMode,
                onUpdatePreReminder = onUpdatePreReminder,
                onUpdateVoice = onUpdateMuezzinVoice,
                onUpdateFajrVoice = onUpdateFajrMuezzinVoice,
                onUpdatePrayerVoice = onUpdatePrayerMuezzinVoice,
                onUpdateDistinctFajr = onUpdateDistinctFajr,
                onUpdateVolume = onUpdateAdhanVolume,
                onPreview = onPreviewAdhan,
                onTogglePreviewVoice = onTogglePreviewMuezzinVoice,
                onStop = onStopAdhan,
                onTest1Min = {
                    onTestAdhanIn1Min()
                    showAdhanSettings = false
                }
            )
        }
    }

    if (showCalcSettings) {
        ModalBottomSheet(
            onDismissRequest = { showCalcSettings = false },
            containerColor = CardGradientEnd,
            contentColor = TextPrimaryWhite,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            CalculationSettingsSheet(
                config = state.calcConfig,
                onMethod = onUpdateCalcMethod,
                onMadhab = onUpdateMadhab,
                onHighLat = onUpdateHighLat,
                onOffset = onUpdateOffset,
                onUse24H = onUpdateUse24Hour,
                onHijriAdj = onUpdateHijriAdj
            )
        }
    }

    if (showBatteryGuide) {
        ModalBottomSheet(
            onDismissRequest = { showBatteryGuide = false },
            containerColor = CardGradientEnd,
            contentColor = TextPrimaryWhite,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            BatteryGuideSheet(
                onOpenBatterySettings = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                }
            )
        }
    }

    if (showLanguageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLanguageSheet = false },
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
                Text(
                    stringResource(R.string.language_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimaryWhite
                )
                Text(
                    text = stringResource(R.string.translation_review_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryMint
                )
                HorizontalDivider(color = EmeraldBorderSoft)
                LazyColumn(modifier = Modifier.height(380.dp)) {
                    items(AppLanguage.all, key = { it.code }) { lang ->
                        val selected = AppLanguage.resolveEffectiveTag(state.languageTag) == lang.code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateLanguage(lang.code)
                                    showLanguageSheet = false
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp)
                                .testTag("lang_option_${lang.code}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang.nativeName,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) TextPrimaryWhite else TextSecondaryMint,
                                modifier = Modifier.weight(1f)
                            )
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

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondaryMint,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        EmeraldGradientCard(shape = RoundedCornerShape(20.dp)) {
            content()
        }
    }
}

@Composable
private fun MoreRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EmeraldCircleIcon(
            imageVector = icon,
            contentDescription = null,
            circleSize = 36.dp,
            iconSize = 20.dp
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimaryWhite)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryMint
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        EmeraldCircleIcon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            circleSize = 30.dp,
            iconSize = 18.dp
        )
    }
}
