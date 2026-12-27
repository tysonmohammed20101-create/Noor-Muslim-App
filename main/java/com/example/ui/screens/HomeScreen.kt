package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VolumeMute
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.AdhanMode
import com.example.domain.model.CityOption
import com.example.domain.model.PrayerMoment
import com.example.domain.model.PrayerType
import com.example.domain.prayer.PrayerTimeEngine
import com.example.ui.components.EmeraldCircleIcon
import com.example.ui.components.EmeraldGradientButton
import com.example.ui.components.EmeraldGradientCard
import com.example.ui.components.IslamicGeometricWatermark
import com.example.ui.components.LocalReduceMotion
import com.example.ui.components.PureWhiteIcon
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.pressScale
import com.example.ui.state.MainUiState
import com.example.ui.theme.AppScreenBackgroundBrush
import com.example.ui.theme.CardGradientEnd
import com.example.ui.theme.CardGradientStart
import com.example.ui.theme.CardSurfaceBrush
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.EmeraldSelected
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: MainUiState,
    monthlyTimetable: List<Pair<Int, List<PrayerMoment>>>,
    isAdhanPlaying: Boolean,
    onRequestGps: () -> Unit,
    onSelectCity: (CityOption) -> Unit,
    onSearchCities: (String) -> List<CityOption>,
    onCycleAdhanMode: (PrayerType) -> Unit,
    onToggleMute: () -> Unit,
    onStopAdhan: () -> Unit,
    onLoadMonthly: (Int, Int) -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showLocationSheet by remember { mutableStateOf(false) }
    var showMonthlySheet by remember { mutableStateOf(false) }

    val checkNotificationPermission: () -> Boolean = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    var hasNotificationPermission by remember { mutableStateOf(checkNotificationPermission()) }
    var askedNotificationOnce by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    // Re-check notification permission when returning from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = checkNotificationPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Request POST_NOTIFICATIONS once on Android 13+ when not yet granted
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasNotificationPermission &&
            !askedNotificationOnce
        ) {
            askedNotificationOnce = true
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val openNotificationSettings: () -> Unit = {
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = android.net.Uri.parse("package:${context.packageName}")
                }
            }
            context.startActivity(intent)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onRequestGps()
        } else {
            showLocationSheet = true
        }
    }

    val requestLocationFlow: () -> Unit = {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            onRequestGps()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppScreenBackgroundBrush)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Optional status toast card
            state.statusBanner?.let { banner ->
                item {
                    StaggeredEntrance(index = 0) {
                        EmeraldGradientCard(shape = RoundedCornerShape(14.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = banner,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimaryWhite,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onDismissBanner) {
                                    EmeraldCircleIcon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.close),
                                        circleSize = 32.dp,
                                        iconSize = 18.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Hero Header Card
            item {
                StaggeredEntrance(index = 0) {
                    HeroPrayerCard(
                        state = state,
                        onLocationClick = { showLocationSheet = true },
                        onEnableGpsClick = requestLocationFlow
                    )
                }
            }

            // Notification Permission Denied Card (Android 13+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                item {
                    StaggeredEntrance(index = 1) {
                        NotificationPermissionCard(
                            onOpenSettings = openNotificationSettings
                        )
                    }
                }
            }

            // Prominent In-App Adhan Mute / Unmute Button
            item {
                StaggeredEntrance(index = 1) {
                    AdhanMuteControlCard(
                        isMuted = state.adhanSettings.isMuted,
                        isAdhanPlaying = isAdhanPlaying,
                        onToggleMute = onToggleMute,
                        onStopActiveAdhan = onStopAdhan
                    )
                }
            }

            // Ramadan Mode Banner (Imsak & Iftar)
            if (state.calcConfig.ramadanMode && state.schedule != null) {
                item {
                    StaggeredEntrance(index = 1) {
                        RamadanStripCard(
                            imsakMillis = state.schedule.imsakMillis,
                            maghribMillis = state.schedule.prayers
                                .firstOrNull { it.type == PrayerType.MAGHRIB }?.epochMillis ?: 0L,
                            timeZoneId = state.schedule.timeZoneId,
                            use24Hour = state.calcConfig.use24Hour,
                            useEasternDigits = state.calcConfig.useEasternDigits,
                            nowMillis = state.nowMillis
                        )
                    }
                }
            }

            // If no location set yet, show calm onboarding rationale card
            if (state.location == null) {
                item {
                    StaggeredEntrance(index = 1) {
                        LocationOnboardingCard(
                            isFetching = state.isFetchingLocation,
                            errorMessage = state.locationError,
                            onAllowLocation = requestLocationFlow,
                            onManualCity = { showLocationSheet = true }
                        )
                    }
                }
            } else {
                // Today's Prayers section header + Monthly Timetable trigger
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.today_prayers),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimaryWhite
                        )
                        val monthlyInteraction = remember { MutableInteractionSource() }
                        TextButton(
                            onClick = {
                                val cal = Calendar.getInstance()
                                onLoadMonthly(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
                                showMonthlySheet = true
                            },
                            interactionSource = monthlyInteraction,
                            modifier = Modifier
                                .pressScale(monthlyInteraction)
                                .testTag("open_monthly_timetable_button")
                        ) {
                            EmeraldCircleIcon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                circleSize = 32.dp,
                                iconSize = 18.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.monthly_timetable),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimaryWhite
                            )
                        }
                    }
                }

                val schedule = state.schedule
                if (schedule != null) {
                    itemsIndexed(schedule.prayers, key = { _, it -> it.type.name }) { idx, moment ->
                        val isNext = !schedule.isNextPrayerTomorrow &&
                            schedule.nextPrayer?.type == moment.type
                        val mode = state.adhanSettings.modes[moment.type]
                            ?: if (moment.type.supportsAdhan) AdhanMode.FULL_ADHAN else AdhanMode.OFF
                        StaggeredEntrance(index = idx + 1) {
                            PrayerTimeRow(
                                moment = moment,
                                timeZoneId = schedule.timeZoneId,
                                use24Hour = state.calcConfig.use24Hour,
                                useEasternDigits = state.calcConfig.useEasternDigits,
                                isNext = isNext,
                                adhanMode = mode,
                                onCycleMode = { onCycleAdhanMode(moment.type) }
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = schedule.methodUsed.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondaryMint
                            )
                            Text(
                                text = if (state.location.isFromGps) {
                                    stringResource(R.string.gps_badge)
                                } else {
                                    stringResource(R.string.offline_location_notice)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.location.isFromGps) EmeraldBorderBase
                                else TextSecondaryMint
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLocationSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLocationSheet = false },
            containerColor = CardGradientEnd,
            contentColor = TextPrimaryWhite,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            ManualCitySearchSheet(
                isFetchingGps = state.isFetchingLocation,
                onUseGps = {
                    showLocationSheet = false
                    requestLocationFlow()
                },
                onSearch = onSearchCities,
                onPickCity = { city ->
                    onSelectCity(city)
                    showLocationSheet = false
                }
            )
        }
    }

    if (showMonthlySheet && state.location != null) {
        ModalBottomSheet(
            onDismissRequest = { showMonthlySheet = false },
            containerColor = CardGradientEnd,
            contentColor = TextPrimaryWhite,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            MonthlyTimetableSheet(
                cityName = state.location.cityName,
                timeZoneId = state.location.timeZoneId,
                use24Hour = state.calcConfig.use24Hour,
                useEasternDigits = state.calcConfig.useEasternDigits,
                rows = monthlyTimetable
            )
        }
    }
}

@Composable
private fun HeroPrayerCard(
    state: MainUiState,
    onLocationClick: () -> Unit,
    onEnableGpsClick: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_prayer_sky_header)
    } else null

    val schedule = state.schedule
    val next = schedule?.nextPrayer
    val remaining = next?.let { (it.epochMillis - state.nowMillis).coerceAtLeast(0L) } ?: 0L
    val countdownText = PrayerTimeEngine.formatCountdown(remaining, state.calcConfig.useEasternDigits)

    val borderPulseAlpha = if (reduceMotion) {
        0.48f
    } else {
        val infinite = rememberInfiniteTransition(label = "heroPulse")
        val a by infinite.animateFloat(
            initialValue = 0.30f,
            targetValue = 0.68f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "heroBorderAlpha"
        )
        a
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.2.dp,
                color = EmeraldBorderBase.copy(alpha = borderPulseAlpha),
                shape = RoundedCornerShape(26.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 250.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_prayer_sky_header,
                contentDescription = stringResource(R.string.app_name),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                CardGradientStart.copy(alpha = 0.90f),
                                CardGradientEnd.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            IslamicGeometricWatermark(
                modifier = Modifier.matchParentSize(),
                color = EmeraldBorderBase.copy(alpha = 0.14f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val locInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onLocationClick,
                        interactionSource = locInteraction,
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.24f),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .pressScale(locInteraction)
                            .testTag("home_location_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EmeraldCircleIcon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                circleSize = 30.dp,
                                iconSize = 18.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = state.location?.cityName ?: stringResource(R.string.location_not_set),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimaryWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val gpsInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onEnableGpsClick,
                        interactionSource = gpsInteraction,
                        modifier = Modifier
                            .pressScale(gpsInteraction)
                            .testTag("home_refresh_gps_button")
                    ) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = stringResource(R.string.enable_location),
                            circleSize = 40.dp,
                            iconSize = 22.dp
                        )
                    }
                }

                if (schedule != null && next != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = buildString {
                                append(stringResource(R.string.next_prayer))
                                if (schedule.isNextPrayerTomorrow) {
                                    append(" • ")
                                    append(stringResource(R.string.tomorrow))
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondaryMint
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = stringResource(next.type.labelRes),
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimaryWhite,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = PrayerTimeEngine.formatTime(
                                    next.epochMillis,
                                    schedule.timeZoneId,
                                    state.calcConfig.use24Hour,
                                    state.calcConfig.useEasternDigits
                                ),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 24.sp,
                                    lineHeight = 32.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TextPrimaryWhite
                            )
                        }
                        AnimatedContent(
                            targetState = countdownText,
                            transitionSpec = {
                                if (reduceMotion) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                        slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 4 }) togetherWith
                                        (fadeOut(tween(160)) +
                                            slideOutVertically(tween(160)) { -it / 4 })
                                }
                            },
                            label = "countdownAnim"
                        ) { textValue ->
                            Text(
                                text = textValue,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 40.sp,
                                    lineHeight = 46.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TextPrimaryWhite
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        val hijriStr = PrayerTimeEngine.formatHijriArabicDate(
                            schedule.hijriDay,
                            schedule.hijriMonthName,
                            schedule.hijriYear,
                            state.calcConfig.useEasternDigits
                        )
                        val gregStr = PrayerTimeEngine.formatGregorianArabicDate(
                            state.nowMillis,
                            schedule.timeZoneId,
                            state.calcConfig.useEasternDigits
                        )
                        Text(
                            text = "$hijriStr  •  $gregStr",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryMint
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimaryWhite
                        )
                        Text(
                            text = stringResource(R.string.location_rationale_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondaryMint
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationOnboardingCard(
    isFetching: Boolean,
    errorMessage: String?,
    onAllowLocation: () -> Unit,
    onManualCity: () -> Unit
) {
    EmeraldGradientCard(shape = RoundedCornerShape(22.dp)) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmeraldCircleIcon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    circleSize = 44.dp,
                    iconSize = 24.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.location_rationale_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimaryWhite
                )
            }
            Text(
                text = stringResource(R.string.location_rationale_body),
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
            EmeraldGradientButton(
                onClick = onAllowLocation,
                enabled = !isFetching,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("allow_location_button")
            ) {
                if (isFetching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = TextPrimaryWhite
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    stringResource(R.string.enable_location),
                    color = TextPrimaryWhite,
                    fontWeight = FontWeight.Bold
                )
            }
            val manualInteraction = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = onManualCity,
                interactionSource = manualInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScale(manualInteraction)
                    .testTag("manual_city_button")
            ) {
                EmeraldCircleIcon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    circleSize = 30.dp,
                    iconSize = 18.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(R.string.choose_city_manually),
                    color = TextPrimaryWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun NotificationPermissionCard(
    onOpenSettings: () -> Unit
) {
    EmeraldGradientCard(
        shape = RoundedCornerShape(18.dp),
        borderColor = EmeraldBorderBase
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmeraldCircleIcon(
                    imageVector = Icons.Outlined.NotificationsOff,
                    contentDescription = null,
                    circleSize = 40.dp,
                    iconSize = 22.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.notif_permission_denied_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimaryWhite
                    )
                    Text(
                        text = stringResource(R.string.notif_permission_denied_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryMint
                    )
                }
            }
            EmeraldGradientButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_notification_settings_button")
            ) {
                PureWhiteIcon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.open_notification_settings),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimaryWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AdhanMuteControlCard(
    isMuted: Boolean,
    isAdhanPlaying: Boolean,
    onToggleMute: () -> Unit,
    onStopActiveAdhan: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)
    val bgBrush = if (isMuted) {
        Brush.linearGradient(listOf(EmeraldSelected, CardGradientEnd))
    } else {
        CardSurfaceBrush
    }
    val borderColor = if (isMuted) EmeraldBorderBase else EmeraldBorderSoft

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clip(shape)
            .background(brush = bgBrush)
            .border(width = if (isMuted) 1.5.dp else 1.dp, color = borderColor, shape = shape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                onClick = onToggleMute
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("home_mute_adhan_button"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EmeraldCircleIcon(
            imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
            contentDescription = stringResource(
                if (isMuted) R.string.adhan_unmute_action else R.string.adhan_mute_action
            ),
            circleSize = 46.dp,
            iconSize = 24.dp
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    if (isMuted) R.string.adhan_unmute_action else R.string.adhan_mute_action
                ),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimaryWhite
            )
            Text(
                text = stringResource(
                    if (isMuted) R.string.adhan_muted_status else R.string.adhan_active_status
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryMint
            )
        }
        if (isAdhanPlaying) {
            Spacer(modifier = Modifier.width(8.dp))
            EmeraldGradientButton(
                onClick = onStopActiveAdhan,
                modifier = Modifier.testTag("home_stop_active_adhan_button")
            ) {
                Text(
                    text = stringResource(R.string.stop_short),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimaryWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun RamadanStripCard(
    imsakMillis: Long,
    maghribMillis: Long,
    timeZoneId: String,
    use24Hour: Boolean,
    useEasternDigits: Boolean,
    nowMillis: Long
) {
    val iftarRemaining = (maghribMillis - nowMillis).coerceAtLeast(0L)
    EmeraldGradientCard(shape = RoundedCornerShape(18.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.ramadan_mode),
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldBorderBase
                )
                Text(
                    text = "${stringResource(R.string.imsak)} ${PrayerTimeEngine.formatTime(imsakMillis, timeZoneId, use24Hour, useEasternDigits)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryWhite
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${stringResource(R.string.iftar)} ${PrayerTimeEngine.formatTime(maghribMillis, timeZoneId, use24Hour, useEasternDigits)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryWhite
                )
                if (iftarRemaining > 0L) {
                    Text(
                        text = stringResource(R.string.time_in, PrayerTimeEngine.formatCountdown(iftarRemaining, useEasternDigits)),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryMint
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerTimeRow(
    moment: PrayerMoment,
    timeZoneId: String,
    use24Hour: Boolean,
    useEasternDigits: Boolean,
    isNext: Boolean,
    adhanMode: AdhanMode,
    onCycleMode: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val nextBorderAlpha = if (isNext && !reduceMotion) {
        val infinite = rememberInfiniteTransition(label = "nextRowPulse")
        val a by infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.90f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "nextRowBorderAlpha"
        )
        a
    } else if (isNext) 0.78f else 1f

    val rowBrush = if (isNext) {
        Brush.linearGradient(listOf(EmeraldSelected, EmeraldSelected))
    } else {
        CardSurfaceBrush
    }
    val borderColor = if (isNext) {
        EmeraldBorderBase.copy(alpha = nextBorderAlpha)
    } else {
        EmeraldBorderSoft
    }

    val leadingIcon = when (moment.type) {
        PrayerType.FAJR, PrayerType.ISHA -> Icons.Outlined.NightsStay
        PrayerType.SUNRISE, PrayerType.DHUHR, PrayerType.ASR, PrayerType.MAGHRIB -> Icons.Outlined.WbSunny
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(brush = rowBrush)
            .border(if (isNext) 1.5.dp else 0.8.dp, borderColor, RoundedCornerShape(18.dp))
            .testTag("prayer_row_${moment.type.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmeraldCircleIcon(
                imageVector = leadingIcon,
                contentDescription = null,
                circleSize = if (isNext) 46.dp else 40.dp,
                iconSize = if (isNext) 24.dp else 22.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(moment.type.labelRes),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 24.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TextPrimaryWhite
                )
                if (!moment.type.supportsAdhan) {
                    Text(
                        text = stringResource(R.string.no_adhan_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryMint
                    )
                } else if (isNext) {
                    Text(
                        text = stringResource(R.string.next_prayer),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryMint
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = PrayerTimeEngine.formatTime(moment.epochMillis, timeZoneId, use24Hour, useEasternDigits),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 24.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TextPrimaryWhite
            )
            if (moment.type.supportsAdhan) {
                val bellIcon = when (adhanMode) {
                    AdhanMode.FULL_ADHAN -> Icons.Rounded.NotificationsActive
                    AdhanMode.SHORT_ALERT -> Icons.Outlined.NotificationsActive
                    AdhanMode.SILENT -> Icons.Outlined.NotificationsNone
                    AdhanMode.OFF -> Icons.Outlined.NotificationsOff
                }
                val bellInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onCycleMode,
                    interactionSource = bellInteraction,
                    modifier = Modifier
                        .pressScale(bellInteraction)
                        .testTag("adhan_toggle_${moment.type.name.lowercase()}")
                ) {
                    EmeraldCircleIcon(
                        imageVector = bellIcon,
                        contentDescription = stringResource(adhanMode.labelRes),
                        circleSize = 36.dp,
                        iconSize = 20.dp,
                        circleAlpha = if (adhanMode == AdhanMode.OFF) 0.45f else 1f
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }
        }
    }
}

@Composable
private fun ManualCitySearchSheet(
    isFetchingGps: Boolean,
    onUseGps: () -> Unit,
    onSearch: (String) -> List<CityOption>,
    onPickCity: (CityOption) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val results = remember(query) { onSearch(query) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.choose_city_manually),
            style = MaterialTheme.typography.titleLarge
        )
        Button(
            onClick = onUseGps,
            enabled = !isFetchingGps,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            EmeraldCircleIcon(
                imageVector = Icons.Outlined.MyLocation,
                contentDescription = null,
                circleSize = 30.dp,
                iconSize = 18.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.enable_location))
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.search_city_hint)) },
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
                .testTag("city_search_input")
        )
        if (results.isEmpty()) {
            Text(
                text = stringResource(R.string.no_cities_found),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(results, key = { "${it.cityName}_${it.countryCode}_${it.latitude}" }) { city ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPickCity(city) }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(city.cityName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${city.countryName} • ${city.timeZoneId}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        EmeraldCircleIcon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            circleSize = 32.dp,
                            iconSize = 18.dp
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                }
            }
        }
    }
}

@Composable
private fun MonthlyTimetableSheet(
    cityName: String,
    timeZoneId: String,
    use24Hour: Boolean,
    useEasternDigits: Boolean,
    rows: List<Pair<Int, List<PrayerMoment>>>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "${stringResource(R.string.monthly_timetable)} — $cityName",
            style = MaterialTheme.typography.titleLarge
        )
        val scrollState = rememberScrollState()
        Column(modifier = Modifier.horizontalScroll(scrollState)) {
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.day_column),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.width(78.dp)
                )
                listOf(
                    R.string.prayer_fajr,
                    R.string.prayer_dhuhr,
                    R.string.prayer_asr,
                    R.string.prayer_maghrib,
                    R.string.prayer_isha
                ).forEach { labelId ->
                    Text(
                        stringResource(labelId),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.width(106.dp)
                    )
                }
            }
            LazyColumn(modifier = Modifier.height(380.dp)) {
                items(rows, key = { it.first }) { (day, prayers) ->
                    val map = prayers.associateBy { it.type }
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = PrayerTimeEngine.formatNumber(day, useEasternDigits),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(78.dp)
                        )
                        listOf(
                            PrayerType.FAJR, PrayerType.DHUHR, PrayerType.ASR,
                            PrayerType.MAGHRIB, PrayerType.ISHA
                        ).forEach { type ->
                            val t = map[type]?.epochMillis
                            Text(
                                text = if (t != null) PrayerTimeEngine.formatTime(
                                    t, timeZoneId, use24Hour, useEasternDigits, compactNoSuffix = true
                                ) else "--",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.width(106.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}
