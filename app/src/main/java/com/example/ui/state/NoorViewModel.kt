package com.example.ui.state

import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NoorApplication
import com.example.R
import com.example.data.local.CityDirectory
import com.example.data.location.LocationHelper
import com.example.domain.model.AdhanMode
import com.example.domain.model.AdhanSettings
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.domain.model.CalcMethodOption
import com.example.domain.model.CalculationConfig
import com.example.domain.model.CityOption
import com.example.domain.model.DayPrayerSchedule
import com.example.domain.model.HighLatOption
import com.example.domain.model.MadhabOption
import com.example.domain.model.PrayerMoment
import com.example.domain.model.PrayerType
import com.example.domain.model.SavedLocation
import com.example.domain.prayer.PrayerTimeEngine
import com.example.service.AdhanPlaybackService
import com.example.service.AdhkarReminderReceiver
import com.example.service.AlarmScheduler
import com.example.widget.PrayerTimesWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val location: SavedLocation? = null,
    val isLocationLoaded: Boolean = false,
    val isLocationOnboarded: Boolean = false,
    val calcConfig: CalculationConfig = CalculationConfig(),
    val adhanSettings: AdhanSettings = AdhanSettings(),
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val languageTag: String = AppLanguage.DEFAULT_TAG,
    val isLanguageLoaded: Boolean = false,
    val schedule: DayPrayerSchedule? = null,
    val nowMillis: Long = System.currentTimeMillis(),
    val isFetchingLocation: Boolean = false,
    val locationError: String? = null,
    val statusBanner: String? = null,
    val tasbihCount: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihPhraseIndex: Int = 0,
    val adhkarMorningReminder: Boolean = false,
    val adhkarEveningReminder: Boolean = false,
    val lastMushafPage: Int = 1
)

class NoorViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NoorApplication
    private val settings = app.container.settings

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val _isFetchingLocation = MutableStateFlow(false)
    private val _locationError = MutableStateFlow<String?>(null)
    private val _statusBanner = MutableStateFlow<String?>(null)

    private val _monthlyTimetable = MutableStateFlow<List<Pair<Int, List<PrayerMoment>>>>(emptyList())
    val monthlyTimetable: StateFlow<List<Pair<Int, List<PrayerMoment>>>> = _monthlyTimetable.asStateFlow()

    val uiState: StateFlow<MainUiState> = combine(
        combine(
            settings.locationFlow,
            settings.isLocationOnboarded,
            settings.calculationConfigFlow,
            settings.adhanSettingsFlow,
            settings.appThemeModeFlow
        ) { loc, onboarded, calc, adhan, theme ->
            listOf(loc, onboarded, calc, adhan, theme)
        },
        combine(
            settings.appLanguageFlow,
            settings.tasbihStateFlow,
            _nowMillis,
            _isFetchingLocation,
            _locationError
        ) { lang, tasbih, now, fetching, locErr ->
            listOf(lang, tasbih, now, fetching, locErr)
        },
        combine(
            _statusBanner,
            settings.adhkarRemindersFlow,
            settings.lastMushafPageFlow
        ) { banner, reminders, lastPage ->
            Triple(banner, reminders, lastPage)
        }
    ) { partA, partB, partC ->
        val loc = partA[0] as SavedLocation?
        val onboarded = partA[1] as Boolean
        val calc = partA[2] as CalculationConfig
        val adhan = partA[3] as AdhanSettings
        val theme = partA[4] as AppThemeMode
        val lang = partB[0] as String
        @Suppress("UNCHECKED_CAST")
        val tasbih = partB[1] as Triple<Int, Int, Int>
        val now = partB[2] as Long
        val fetching = partB[3] as Boolean
        val locErr = partB[4] as String?
        val (banner, reminders, lastPage) = partC

        val schedule = loc?.let { PrayerTimeEngine.calculateSchedule(it, calc, now) }

        MainUiState(
            location = loc,
            isLocationLoaded = true,
            isLocationOnboarded = onboarded,
            calcConfig = calc,
            adhanSettings = adhan,
            themeMode = theme,
            languageTag = lang,
            isLanguageLoaded = true,
            schedule = schedule,
            nowMillis = now,
            isFetchingLocation = fetching,
            locationError = locErr,
            statusBanner = banner,
            tasbihCount = tasbih.first,
            tasbihTarget = tasbih.second,
            tasbihPhraseIndex = tasbih.third,
            adhkarMorningReminder = reminders.first,
            adhkarEveningReminder = reminders.second,
            lastMushafPage = lastPage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            while (true) {
                _nowMillis.value = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    private var lastAutoLocationCheckMillis: Long = 0L

    fun shouldRunAutoLocationCheck(minIntervalMs: Long = 60_000L): Boolean {
        val now = System.currentTimeMillis()
        return lastAutoLocationCheckMillis == 0L || (now - lastAutoLocationCheckMillis) >= minIntervalMs
    }

    fun requestGpsLocation(context: Context, isAutoCheck: Boolean = false) {
        if (_isFetchingLocation.value) return
        lastAutoLocationCheckMillis = System.currentTimeMillis()
        viewModelScope.launch {
            val previous = settings.snapshotLocation()
            if (!isAutoCheck || previous == null) {
                _isFetchingLocation.value = true
                _locationError.value = null
            }
            LocationHelper.fetchCurrentLocation(context, previousLocation = previous)
                .onSuccess { loc ->
                    val shouldSave = !isAutoCheck ||
                        previous == null ||
                        !previous.isFromGps ||
                        LocationHelper.hasSignificantTravel(previous, loc)
                    if (shouldSave) {
                        settings.saveLocation(loc)
                        rescheduleAndRefreshWidget()
                        _locationError.value = null
                        val label = LocationHelper.formatDisplayLabel(loc).ifBlank { loc.cityName }
                        _statusBanner.value = app.getString(R.string.location_updated, label)
                    }
                }
                .onFailure { err ->
                    if (!isAutoCheck || previous == null) {
                        _locationError.value = err.localizedMessage
                            ?: app.getString(R.string.error_location_generic)
                    }
                }
            _isFetchingLocation.value = false
        }
    }

    fun selectManualCity(city: CityOption) {
        viewModelScope.launch {
            val saved = SavedLocation(
                cityName = city.cityName,
                countryName = city.countryName,
                countryCode = city.countryCode,
                latitude = city.latitude,
                longitude = city.longitude,
                timeZoneId = city.timeZoneId,
                isFromGps = false,
                updatedAtMillis = System.currentTimeMillis()
            )
            settings.saveLocation(saved)
            _locationError.value = null
            rescheduleAndRefreshWidget()
            _statusBanner.value = app.getString(R.string.location_set_to, city.cityName)
        }
    }

    fun searchCities(query: String): List<CityOption> = CityDirectory.search(query)

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun loadMonthlyTimetable(year: Int, monthOneBased: Int) {
        viewModelScope.launch {
            val loc = settings.snapshotLocation() ?: return@launch
            val cfg = settings.snapshotCalcConfig()
            _monthlyTimetable.value = PrayerTimeEngine.calculateMonthlyTimetable(
                location = loc,
                config = cfg,
                year = year,
                monthOneBased = monthOneBased
            )
        }
    }

    fun updateCalcMethod(method: CalcMethodOption) {
        viewModelScope.launch {
            settings.updateCalculationMethod(method)
            rescheduleAndRefreshWidget()
        }
    }

    fun updateMadhab(madhab: MadhabOption) {
        viewModelScope.launch {
            settings.updateMadhab(madhab)
            rescheduleAndRefreshWidget()
        }
    }

    fun updateHighLat(highLat: HighLatOption) {
        viewModelScope.launch {
            settings.updateHighLat(highLat)
            rescheduleAndRefreshWidget()
        }
    }

    fun updateOffset(prayer: PrayerType, minutes: Int) {
        viewModelScope.launch {
            settings.updateOffset(prayer, minutes)
            rescheduleAndRefreshWidget()
        }
    }

    fun updateUse24Hour(use24: Boolean) {
        viewModelScope.launch {
            settings.updateUse24Hour(use24)
            PrayerTimesWidgetProvider.triggerUpdate(app)
        }
    }

    fun updateUseEasternDigits(eastern: Boolean) {
        viewModelScope.launch {
            settings.updateUseEasternDigits(eastern)
            PrayerTimesWidgetProvider.triggerUpdate(app)
        }
    }

    fun updateHijriAdjustment(days: Int) {
        viewModelScope.launch {
            settings.updateHijriAdjustment(days)
            PrayerTimesWidgetProvider.triggerUpdate(app)
        }
    }

    fun updateRamadanMode(enabled: Boolean) {
        viewModelScope.launch {
            settings.updateRamadanMode(enabled)
        }
    }

    fun updateAdhanMode(prayer: PrayerType, mode: AdhanMode) {
        viewModelScope.launch {
            settings.updateAdhanMode(prayer, mode)
            rescheduleAndRefreshWidget()
        }
    }

    fun updatePrePrayerReminder(minutes: Int) {
        viewModelScope.launch {
            settings.updatePrePrayerReminder(minutes)
            rescheduleAndRefreshWidget()
        }
    }

    fun updateMuezzinVoice(voiceId: String) {
        viewModelScope.launch { settings.updateMuezzinVoice(voiceId) }
    }

    fun updateFajrMuezzinVoice(voiceId: String) {
        viewModelScope.launch { settings.updateFajrMuezzinVoice(voiceId) }
    }

    fun updatePrayerMuezzinVoice(prayer: PrayerType, voiceId: String?) {
        viewModelScope.launch { settings.updatePrayerMuezzinVoice(prayer, voiceId) }
    }

    fun updateDistinctFajrAdhan(enabled: Boolean) {
        viewModelScope.launch { settings.updateDistinctFajrAdhan(enabled) }
    }

    fun updateAdhanVolume(percent: Int) {
        viewModelScope.launch { settings.updateAdhanVolume(percent) }
    }

    fun previewAdhan(prayer: PrayerType = PrayerType.DHUHR) {
        AdhanPlaybackService.previewTone(app, prayer)
    }

    fun previewMuezzinVoice(voiceId: String) {
        if (previewingVoiceId.value == voiceId && isAdhanPlaying.value) {
            AdhanPlaybackService.stopAdhan(app)
        } else {
            val prayer = if (voiceId == com.example.domain.model.MuezzinVoice.FAJR_MAKKAH.id) {
                PrayerType.FAJR
            } else {
                PrayerType.DHUHR
            }
            AdhanPlaybackService.previewTone(app, prayer, voiceId)
        }
    }

    fun stopAdhan() {
        AdhanPlaybackService.stopAdhan(app)
    }

    val isAdhanPlaying: StateFlow<Boolean> = AdhanPlaybackService.isPlayingFlow
    val previewingVoiceId: StateFlow<String?> = AdhanPlaybackService.previewingVoiceIdFlow

    fun toggleAdhanMuted() {
        setAdhanMuted(!uiState.value.adhanSettings.isMuted)
    }

    fun setAdhanMuted(muted: Boolean) {
        viewModelScope.launch {
            settings.updateAdhanMuted(muted)
            if (muted) {
                AdhanPlaybackService.stopAdhan(app)
                _statusBanner.value = app.getString(R.string.adhan_muted_status)
            } else {
                _statusBanner.value = app.getString(R.string.adhan_active_status)
            }
        }
    }

    fun setAdhkarMorningReminder(enabled: Boolean) {
        viewModelScope.launch {
            settings.updateAdhkarMorningReminder(enabled)
            AdhkarReminderReceiver.schedule(app, isMorning = true, enabled = enabled)
        }
    }

    fun setAdhkarEveningReminder(enabled: Boolean) {
        viewModelScope.launch {
            settings.updateAdhkarEveningReminder(enabled)
            AdhkarReminderReceiver.schedule(app, isMorning = false, enabled = enabled)
        }
    }

    fun saveLastMushafPage(page: Int) {
        viewModelScope.launch {
            settings.saveLastMushafPage(page)
        }
    }

    fun scheduleTestAdhanInOneMinute() {
        AlarmScheduler.scheduleTestAdhanInOneMinute(app)
        _statusBanner.value = app.getString(R.string.test_adhan_scheduled)
    }

    fun updateThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { settings.updateAppThemeMode(mode) }
    }

    fun updateLanguage(tag: String) {
        viewModelScope.launch {
            settings.updateAppLanguage(tag)
            val effective = AppLanguage.resolveEffectiveTag(tag)
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag(effective))
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(effective))
            PrayerTimesWidgetProvider.triggerUpdate(app)
        }
    }

    fun incrementTasbih() {
        viewModelScope.launch {
            val current = uiState.value
            val nextCount = current.tasbihCount + 1
            settings.saveTasbihState(nextCount, current.tasbihTarget, current.tasbihPhraseIndex)
        }
    }

    fun resetTasbih() {
        viewModelScope.launch {
            val current = uiState.value
            settings.saveTasbihState(0, current.tasbihTarget, current.tasbihPhraseIndex)
        }
    }

    fun setTasbihTarget(target: Int) {
        viewModelScope.launch {
            val current = uiState.value
            settings.saveTasbihState(current.tasbihCount, target, current.tasbihPhraseIndex)
        }
    }

    fun setTasbihPhrase(index: Int) {
        viewModelScope.launch {
            val current = uiState.value
            settings.saveTasbihState(0, current.tasbihTarget, index)
        }
    }

    private suspend fun rescheduleAndRefreshWidget() {
        val loc = settings.snapshotLocation() ?: return
        val cfg = settings.snapshotCalcConfig()
        val adhan = settings.snapshotAdhanSettings()
        AlarmScheduler.scheduleAll(app, loc, cfg, adhan)
        PrayerTimesWidgetProvider.triggerUpdate(app)
    }
}
