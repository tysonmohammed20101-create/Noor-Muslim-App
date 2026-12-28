package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AdhanMode
import com.example.domain.model.AdhanSettings
import com.example.domain.model.AppThemeMode
import com.example.domain.model.CalcMethodOption
import com.example.domain.model.CalculationConfig
import com.example.domain.model.HighLatOption
import com.example.domain.model.MadhabOption
import com.example.domain.model.MuezzinVoice
import com.example.domain.model.PrayerType
import com.example.domain.model.QuranPreferences
import com.example.domain.model.QuranReadingTheme
import com.example.domain.model.SavedLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.noorDataStore: DataStore<Preferences> by preferencesDataStore(name = "noor_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val LOCATION_CITY = stringPreferencesKey("loc_city")
        val LOCATION_COUNTRY = stringPreferencesKey("loc_country")
        val LOCATION_COUNTRY_CODE = stringPreferencesKey("loc_country_code")
        val LOCATION_LAT = doublePreferencesKey("loc_lat")
        val LOCATION_LON = doublePreferencesKey("loc_lon")
        val LOCATION_TZ = stringPreferencesKey("loc_tz")
        val LOCATION_IS_GPS = booleanPreferencesKey("loc_is_gps")
        val LOCATION_UPDATED_AT = longPreferencesKey("loc_updated_at")
        val LOCATION_ONBOARDED = booleanPreferencesKey("loc_onboarded")

        val CALC_METHOD = stringPreferencesKey("calc_method")
        val ASR_MADHAB = stringPreferencesKey("asr_madhab")
        val HIGH_LAT = stringPreferencesKey("high_lat")
        val USE_24H = booleanPreferencesKey("use_24h")
        val USE_EASTERN_DIGITS = booleanPreferencesKey("use_eastern_digits")
        val HIJRI_ADJ = intPreferencesKey("hijri_adj")
        val RAMADAN_MODE = booleanPreferencesKey("ramadan_mode")

        val ADHAN_PRE_REMINDER = intPreferencesKey("adhan_pre_reminder")
        val ADHAN_VOICE = stringPreferencesKey("adhan_voice")
        val ADHAN_FAJR_VOICE = stringPreferencesKey("adhan_fajr_voice")
        val ADHAN_DISTINCT_FAJR = booleanPreferencesKey("adhan_distinct_fajr")
        val ADHAN_VOLUME = intPreferencesKey("adhan_volume")
        val ADHAN_MUTED = booleanPreferencesKey("adhan_muted")

        val QURAN_FONT_SIZE = floatPreferencesKey("quran_font_size")
        val QURAN_LINE_SPACING = floatPreferencesKey("quran_line_spacing")
        val QURAN_THEME = stringPreferencesKey("quran_theme")
        val QURAN_KEEP_SCREEN_ON = booleanPreferencesKey("quran_keep_screen_on")
        val QURAN_PAGE_VIEW = booleanPreferencesKey("quran_page_view")
        val QURAN_LAST_SURAH = intPreferencesKey("quran_last_surah")
        val QURAN_LAST_AYAH = intPreferencesKey("quran_last_ayah")
        val QURAN_RECITER = stringPreferencesKey("quran_reciter")
        val QURAN_VERIFIED = booleanPreferencesKey("quran_verified")

        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val QURAN_SHOW_TRANSLATION = booleanPreferencesKey("quran_show_translation")
        val QURAN_TRANSLATION_EDITION = stringPreferencesKey("quran_translation_edition")
        val QURAN_TRANSLATION_NAME = stringPreferencesKey("quran_translation_name")
        val TASBIH_COUNT = intPreferencesKey("tasbih_count")
        val TASBIH_TARGET = intPreferencesKey("tasbih_target")
        val TASBIH_PHRASE_INDEX = intPreferencesKey("tasbih_phrase_index")
        val TASBIH_OVERLAY_SCALE = floatPreferencesKey("tasbih_overlay_scale")
        val TASBIH_OVERLAY_X = intPreferencesKey("tasbih_overlay_x")
        val TASBIH_OVERLAY_Y = intPreferencesKey("tasbih_overlay_y")
        val ADHKAR_MORNING_REMINDER = booleanPreferencesKey("adhkar_morning_reminder")
        val ADHKAR_EVENING_REMINDER = booleanPreferencesKey("adhkar_evening_reminder")
        val MUSHAF_LAST_PAGE = intPreferencesKey("mushaf_last_page")
        val AUDIO_SHOW_AYAHS = booleanPreferencesKey("audio_show_ayahs")

        fun offsetKey(prayer: PrayerType) = intPreferencesKey("offset_${prayer.name}")
        fun adhanModeKey(prayer: PrayerType) = stringPreferencesKey("adhan_mode_${prayer.name}")
        fun adhanVoiceKey(prayer: PrayerType) = stringPreferencesKey("adhan_voice_${prayer.name}")
    }

    val locationFlow: Flow<SavedLocation?> = context.noorDataStore.data.map { p ->
        val city = p[Keys.LOCATION_CITY] ?: return@map null
        val lat = p[Keys.LOCATION_LAT] ?: return@map null
        val lon = p[Keys.LOCATION_LON] ?: return@map null
        SavedLocation(
            cityName = city,
            countryName = p[Keys.LOCATION_COUNTRY].orEmpty(),
            countryCode = p[Keys.LOCATION_COUNTRY_CODE].orEmpty(),
            latitude = lat,
            longitude = lon,
            timeZoneId = p[Keys.LOCATION_TZ] ?: "UTC",
            isFromGps = p[Keys.LOCATION_IS_GPS] ?: false,
            updatedAtMillis = p[Keys.LOCATION_UPDATED_AT] ?: 0L
        )
    }

    val isLocationOnboarded: Flow<Boolean> = context.noorDataStore.data.map {
        it[Keys.LOCATION_ONBOARDED] ?: false
    }

    val calculationConfigFlow: Flow<CalculationConfig> = context.noorDataStore.data.map { p ->
        val offsets = PrayerType.entries.associateWith { p[Keys.offsetKey(it)] ?: 0 }
        CalculationConfig(
            method = p[Keys.CALC_METHOD]?.let { runCatching { CalcMethodOption.valueOf(it) }.getOrNull() }
                ?: CalcMethodOption.AUTO,
            madhab = p[Keys.ASR_MADHAB]?.let { runCatching { MadhabOption.valueOf(it) }.getOrNull() }
                ?: MadhabOption.SHAFI,
            highLat = p[Keys.HIGH_LAT]?.let { runCatching { HighLatOption.valueOf(it) }.getOrNull() }
                ?: HighLatOption.MIDDLE_OF_THE_NIGHT,
            offsetsMinutes = offsets,
            use24Hour = p[Keys.USE_24H] ?: false,
            useEasternDigits = p[Keys.USE_EASTERN_DIGITS] ?: true,
            hijriDayAdjustment = p[Keys.HIJRI_ADJ] ?: 0,
            ramadanMode = p[Keys.RAMADAN_MODE] ?: false
        )
    }

    val adhanSettingsFlow: Flow<AdhanSettings> = context.noorDataStore.data.map { p ->
        val modes = PrayerType.entries.associateWith { type ->
            val defaultMode = if (type.supportsAdhan) AdhanMode.FULL_ADHAN else AdhanMode.OFF
            p[Keys.adhanModeKey(type)]?.let { runCatching { AdhanMode.valueOf(it) }.getOrNull() }
                ?: defaultMode
        }
        val perPrayerVoices = PrayerType.entries
            .filter { it.supportsAdhan }
            .mapNotNull { type ->
                val raw = p[Keys.adhanVoiceKey(type)]
                if (!raw.isNullOrBlank()) type to MuezzinVoice.fromId(raw).id else null
            }
            .toMap()
        AdhanSettings(
            modes = modes,
            prePrayerReminderMinutes = p[Keys.ADHAN_PRE_REMINDER] ?: 0,
            muezzinVoiceId = MuezzinVoice.fromId(p[Keys.ADHAN_VOICE]).id,
            fajrMuezzinVoiceId = p[Keys.ADHAN_FAJR_VOICE]?.let { MuezzinVoice.fromId(it).id }
                ?: MuezzinVoice.FAJR_MAKKAH.id,
            perPrayerMuezzinIds = perPrayerVoices,
            distinctFajrAdhan = p[Keys.ADHAN_DISTINCT_FAJR] ?: true,
            volumePercent = p[Keys.ADHAN_VOLUME] ?: 85,
            isMuted = p[Keys.ADHAN_MUTED] ?: false
        )
    }

    val quranPrefsFlow: Flow<QuranPreferences> = context.noorDataStore.data.map { p ->
        QuranPreferences(
            fontSizeSp = (p[Keys.QURAN_FONT_SIZE] ?: 36f).coerceIn(26f, 60f),
            lineSpacingMultiplier = (p[Keys.QURAN_LINE_SPACING] ?: 1.8f).coerceIn(1.5f, 2.6f),
            readingTheme = p[Keys.QURAN_THEME]?.let { runCatching { QuranReadingTheme.valueOf(it) }.getOrNull() }
                ?: QuranReadingTheme.LIGHT,
            keepScreenOn = p[Keys.QURAN_KEEP_SCREEN_ON] ?: true,
            pageViewMode = p[Keys.QURAN_PAGE_VIEW] ?: false,
            lastReadSurahNumber = p[Keys.QURAN_LAST_SURAH] ?: 1,
            lastReadAyahInSurah = p[Keys.QURAN_LAST_AYAH] ?: 1,
            selectedReciterEdition = p[Keys.QURAN_RECITER] ?: "ar.alafasy",
            showTranslation = p[Keys.QURAN_SHOW_TRANSLATION] ?: false,
            selectedTranslationEdition = p[Keys.QURAN_TRANSLATION_EDITION].orEmpty(),
            selectedTranslationName = p[Keys.QURAN_TRANSLATION_NAME].orEmpty()
        )
    }

    val quranVerifiedFlow: Flow<Boolean> = context.noorDataStore.data.map {
        it[Keys.QURAN_VERIFIED] ?: false
    }

    val appLanguageFlow: Flow<String> = context.noorDataStore.data.map {
        val raw = it[Keys.APP_LANGUAGE]
        com.example.domain.model.AppLanguage.resolveEffectiveTag(raw.orEmpty())
    }

    suspend fun snapshotAppLanguage(): String {
        val raw = context.noorDataStore.data.first()[Keys.APP_LANGUAGE]
        return com.example.domain.model.AppLanguage.resolveEffectiveTag(raw.orEmpty())
    }

    val appThemeModeFlow: Flow<AppThemeMode> = context.noorDataStore.data.map { p ->
        p[Keys.APP_THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
            ?: AppThemeMode.LIGHT
    }

    val tasbihStateFlow: Flow<Triple<Int, Int, Int>> = context.noorDataStore.data.map { p ->
        Triple(
            p[Keys.TASBIH_COUNT] ?: 0,
            p[Keys.TASBIH_TARGET] ?: 33,
            p[Keys.TASBIH_PHRASE_INDEX] ?: 0
        )
    }

    val tasbihOverlayPrefsFlow: Flow<Triple<Float, Int, Int>> = context.noorDataStore.data.map { p ->
        Triple(
            (p[Keys.TASBIH_OVERLAY_SCALE] ?: 1.0f).coerceIn(0.65f, 1.5f),
            p[Keys.TASBIH_OVERLAY_X] ?: 40,
            p[Keys.TASBIH_OVERLAY_Y] ?: 260
        )
    }

    val adhkarRemindersFlow: Flow<Pair<Boolean, Boolean>> = context.noorDataStore.data.map { p ->
        (p[Keys.ADHKAR_MORNING_REMINDER] ?: false) to (p[Keys.ADHKAR_EVENING_REMINDER] ?: false)
    }

    val lastMushafPageFlow: Flow<Int> = context.noorDataStore.data.map { p ->
        (p[Keys.MUSHAF_LAST_PAGE] ?: 1).coerceIn(1, 604)
    }

    val audioShowAyahsFlow: Flow<Boolean> = context.noorDataStore.data.map { p ->
        p[Keys.AUDIO_SHOW_AYAHS] ?: false
    }

    suspend fun saveLocation(location: SavedLocation) {
        context.noorDataStore.edit { p ->
            p[Keys.LOCATION_CITY] = location.cityName
            p[Keys.LOCATION_COUNTRY] = location.countryName
            p[Keys.LOCATION_COUNTRY_CODE] = location.countryCode
            p[Keys.LOCATION_LAT] = location.latitude
            p[Keys.LOCATION_LON] = location.longitude
            p[Keys.LOCATION_TZ] = location.timeZoneId
            p[Keys.LOCATION_IS_GPS] = location.isFromGps
            p[Keys.LOCATION_UPDATED_AT] = location.updatedAtMillis
            p[Keys.LOCATION_ONBOARDED] = true
        }
    }

    suspend fun markLocationOnboarded() {
        context.noorDataStore.edit { it[Keys.LOCATION_ONBOARDED] = true }
    }

    suspend fun updateCalculationMethod(method: CalcMethodOption) {
        context.noorDataStore.edit { it[Keys.CALC_METHOD] = method.name }
    }

    suspend fun updateMadhab(madhab: MadhabOption) {
        context.noorDataStore.edit { it[Keys.ASR_MADHAB] = madhab.name }
    }

    suspend fun updateHighLat(option: HighLatOption) {
        context.noorDataStore.edit { it[Keys.HIGH_LAT] = option.name }
    }

    suspend fun updateOffset(prayer: PrayerType, minutes: Int) {
        context.noorDataStore.edit { it[Keys.offsetKey(prayer)] = minutes.coerceIn(-30, 30) }
    }

    suspend fun updateUse24Hour(use24: Boolean) {
        context.noorDataStore.edit { it[Keys.USE_24H] = use24 }
    }

    suspend fun updateUseEasternDigits(eastern: Boolean) {
        context.noorDataStore.edit { it[Keys.USE_EASTERN_DIGITS] = eastern }
    }

    suspend fun updateHijriAdjustment(days: Int) {
        context.noorDataStore.edit { it[Keys.HIJRI_ADJ] = days.coerceIn(-3, 3) }
    }

    suspend fun updateRamadanMode(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.RAMADAN_MODE] = enabled }
    }

    suspend fun updateAdhanMode(prayer: PrayerType, mode: AdhanMode) {
        context.noorDataStore.edit { it[Keys.adhanModeKey(prayer)] = mode.name }
    }

    suspend fun updatePrePrayerReminder(minutes: Int) {
        context.noorDataStore.edit { it[Keys.ADHAN_PRE_REMINDER] = minutes.coerceIn(0, 60) }
    }

    suspend fun updateMuezzinVoice(voiceId: String) {
        context.noorDataStore.edit { it[Keys.ADHAN_VOICE] = voiceId }
    }

    suspend fun updateFajrMuezzinVoice(voiceId: String) {
        context.noorDataStore.edit { it[Keys.ADHAN_FAJR_VOICE] = voiceId }
    }

    suspend fun updatePrayerMuezzinVoice(prayer: PrayerType, voiceId: String?) {
        context.noorDataStore.edit { prefs ->
            val key = Keys.adhanVoiceKey(prayer)
            if (voiceId.isNullOrBlank()) {
                prefs.remove(key)
            } else {
                prefs[key] = voiceId
            }
        }
    }

    suspend fun updateDistinctFajrAdhan(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.ADHAN_DISTINCT_FAJR] = enabled }
    }

    suspend fun updateAdhanVolume(percent: Int) {
        context.noorDataStore.edit { it[Keys.ADHAN_VOLUME] = percent.coerceIn(10, 100) }
    }

    suspend fun updateAdhanMuted(muted: Boolean) {
        context.noorDataStore.edit { it[Keys.ADHAN_MUTED] = muted }
    }

    suspend fun updateQuranFontSize(sizeSp: Float) {
        context.noorDataStore.edit { it[Keys.QURAN_FONT_SIZE] = sizeSp.coerceIn(26f, 60f) }
    }

    suspend fun updateQuranLineSpacing(multiplier: Float) {
        context.noorDataStore.edit { it[Keys.QURAN_LINE_SPACING] = multiplier.coerceIn(1.5f, 2.6f) }
    }

    suspend fun updateQuranTheme(theme: QuranReadingTheme) {
        context.noorDataStore.edit { it[Keys.QURAN_THEME] = theme.name }
    }

    suspend fun updateQuranKeepScreenOn(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.QURAN_KEEP_SCREEN_ON] = enabled }
    }

    suspend fun updateQuranPageView(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.QURAN_PAGE_VIEW] = enabled }
    }

    suspend fun updateLastRead(surahNumber: Int, ayahInSurah: Int) {
        context.noorDataStore.edit {
            it[Keys.QURAN_LAST_SURAH] = surahNumber
            it[Keys.QURAN_LAST_AYAH] = ayahInSurah
        }
    }

    suspend fun updateSelectedReciter(edition: String) {
        context.noorDataStore.edit { it[Keys.QURAN_RECITER] = edition }
    }

    suspend fun markQuranVerified(verified: Boolean) {
        context.noorDataStore.edit { it[Keys.QURAN_VERIFIED] = verified }
    }

    suspend fun updateAppThemeMode(mode: AppThemeMode) {
        context.noorDataStore.edit { it[Keys.APP_THEME_MODE] = mode.name }
    }

    suspend fun updateAppLanguage(languageTag: String) {
        context.noorDataStore.edit { it[Keys.APP_LANGUAGE] = languageTag }
    }

    suspend fun updateQuranTranslation(enabled: Boolean, edition: String = "", translatorName: String = "") {
        context.noorDataStore.edit {
            it[Keys.QURAN_SHOW_TRANSLATION] = enabled
            if (edition.isNotBlank()) it[Keys.QURAN_TRANSLATION_EDITION] = edition
            if (translatorName.isNotBlank()) it[Keys.QURAN_TRANSLATION_NAME] = translatorName
        }
    }

    suspend fun saveTasbihState(count: Int, target: Int, phraseIndex: Int) {
        context.noorDataStore.edit {
            it[Keys.TASBIH_COUNT] = count
            it[Keys.TASBIH_TARGET] = target
            it[Keys.TASBIH_PHRASE_INDEX] = phraseIndex
        }
    }

    suspend fun saveTasbihOverlayPrefs(scale: Float, x: Int, y: Int) {
        context.noorDataStore.edit {
            it[Keys.TASBIH_OVERLAY_SCALE] = scale.coerceIn(0.65f, 1.5f)
            it[Keys.TASBIH_OVERLAY_X] = x
            it[Keys.TASBIH_OVERLAY_Y] = y
        }
    }

    suspend fun snapshotTasbihState(): Triple<Int, Int, Int> = tasbihStateFlow.first()
    suspend fun snapshotTasbihOverlayPrefs(): Triple<Float, Int, Int> = tasbihOverlayPrefsFlow.first()

    suspend fun updateAdhkarMorningReminder(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.ADHKAR_MORNING_REMINDER] = enabled }
    }

    suspend fun updateAdhkarEveningReminder(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.ADHKAR_EVENING_REMINDER] = enabled }
    }

    suspend fun saveLastMushafPage(page: Int) {
        context.noorDataStore.edit { it[Keys.MUSHAF_LAST_PAGE] = page.coerceIn(1, 604) }
    }

    suspend fun updateAudioShowAyahs(show: Boolean) {
        context.noorDataStore.edit { it[Keys.AUDIO_SHOW_AYAHS] = show }
    }

    suspend fun snapshotLocation(): SavedLocation? = locationFlow.first()
    suspend fun snapshotCalcConfig(): CalculationConfig = calculationConfigFlow.first()
    suspend fun snapshotAdhanSettings(): AdhanSettings = adhanSettingsFlow.first()
    suspend fun snapshotLanguage(): String = appLanguageFlow.first()
}
