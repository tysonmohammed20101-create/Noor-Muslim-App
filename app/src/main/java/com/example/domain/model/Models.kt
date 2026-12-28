package com.example.domain.model

import androidx.annotation.RawRes
import androidx.annotation.StringRes
import com.example.R

enum class PrayerType(
    @StringRes val labelRes: Int,
    val supportsAdhan: Boolean = true
) {
    FAJR(R.string.prayer_fajr, true),
    SUNRISE(R.string.prayer_sunrise, false),
    DHUHR(R.string.prayer_dhuhr, true),
    ASR(R.string.prayer_asr, true),
    MAGHRIB(R.string.prayer_maghrib, true),
    ISHA(R.string.prayer_isha, true)
}

enum class AdhanMode(@StringRes val labelRes: Int) {
    FULL_ADHAN(R.string.adhan_mode_full),
    SHORT_ALERT(R.string.adhan_mode_short),
    SILENT(R.string.adhan_mode_silent),
    OFF(R.string.adhan_mode_off)
}

enum class CalcMethodOption(val displayName: String, val authorityNote: String) {
    AUTO("تلقائي حسب الدولة", "يطابق الجهة الرسمية المحلية"),
    EGYPTIAN("الهيئة المصرية العامة للمساحة", "مصر والسودان وأجزاء من إفريقيا"),
    UMM_AL_QURA("جامعة أم القرى", "المملكة العربية السعودية ومنطقة الخليج"),
    ISNA("الجمعية الإسلامية لأمريكا الشمالية", "الولايات المتحدة وكندا"),
    MUSLIM_WORLD_LEAGUE("رابطة العالم الإسلامي", "المعيار العالمي الافتراضي"),
    KARACHI("جامعة العلوم الإسلامية بكراتشي", "باكستان والهند وبنغلاديش"),
    DUBAI("دبي", "الإمارات العربية المتحدة"),
    KUWAIT("الكويت", "دولة الكويت"),
    QATAR("قطر", "دولة قطر"),
    TURKEY("رئاسة الشؤون الدينية (تركيا)", "تركيا"),
    SINGAPORE("المجلس الإسلامي في سنغافورة", "سنغافورة وماليزيا وإندونيسيا"),
    MOON_SIGHTING("لجنة رصد الهلال", "بريطانيا والمناطق ذات خطوط العرض العليا")
}

enum class MadhabOption(@StringRes val labelRes: Int) {
    SHAFI(R.string.madhab_shafi),
    HANAFI(R.string.madhab_hanafi)
}

enum class HighLatOption(val displayName: String) {
    MIDDLE_OF_THE_NIGHT("منتصف الليل"),
    SEVENTH_OF_THE_NIGHT("سُبع الليل"),
    TWILIGHT_ANGLE("زاوية الشفق")
}

enum class MuezzinVoice(
    val id: String,
    val displayName: String,
    @RawRes val rawResId: Int,
    val isFajrOnly: Boolean = false
) {
    MUHAMMAD_REFAAT(
        id = "muhammad_refaat",
        displayName = "الشيخ محمد رفعت",
        rawResId = R.raw.adhan_muhammad_refaat
    ),
    ABDUL_BASIT(
        id = "abdul_basit",
        displayName = "الشيخ عبد الباسط عبد الصمد",
        rawResId = R.raw.adhan_abdul_basit
    ),
    MINSHAWI(
        id = "minshawi",
        displayName = "الشيخ محمد صديق المنشاوي",
        rawResId = R.raw.adhan_minshawi
    ),
    MAKKAH_HARAM(
        id = "makkah_haram",
        displayName = "أذان الحرم المكي",
        rawResId = R.raw.adhan_makkah_haram
    ),
    MADINAH_HARAM(
        id = "madinah_haram",
        displayName = "أذان المسجد النبوي",
        rawResId = R.raw.adhan_madinah_haram
    ),
    FAJR_MAKKAH(
        id = "fajr_makkah",
        displayName = "أذان الفجر",
        rawResId = R.raw.adhan_fajr_makkah,
        isFajrOnly = true
    );

    companion object {
        val standardVoices: List<MuezzinVoice>
            get() = entries.filter { !it.isFajrOnly }

        val fajrVoices: List<MuezzinVoice>
            get() = listOf(FAJR_MAKKAH) + standardVoices

        fun fromId(id: String?): MuezzinVoice {
            return when (id) {
                "makkah_traditional" -> MAKKAH_HARAM
                "madinah_calm" -> MADINAH_HARAM
                "aqsa_resonant" -> MAKKAH_HARAM
                "fajr_dawn_special" -> FAJR_MAKKAH
                else -> entries.firstOrNull { it.id == id } ?: MAKKAH_HARAM
            }
        }
    }
}

enum class QuranReadingTheme(@StringRes val labelRes: Int) {
    LIGHT(R.string.quran_theme_light),
    SEPIA(R.string.quran_theme_sepia),
    DARK(R.string.quran_theme_dark)
}

enum class AppThemeMode(val displayName: String) {
    LIGHT("فاتح"),
    DARK("داكن"),
    SYSTEM("تلقائي")
}

data class SavedLocation(
    val cityName: String,
    val countryName: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val isFromGps: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class CityOption(
    val cityName: String,
    val countryName: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

data class PrayerMoment(
    val type: PrayerType,
    val epochMillis: Long
)

data class DayPrayerSchedule(
    val dateMillis: Long,
    val timeZoneId: String,
    val prayers: List<PrayerMoment>,
    val imsakMillis: Long,
    val nextPrayer: PrayerMoment?,
    val isNextPrayerTomorrow: Boolean,
    val activePeriod: PrayerType,
    val methodUsed: CalcMethodOption,
    val hijriDay: Int,
    val hijriMonthName: String,
    val hijriYear: Int
)

data class AdhanSettings(
    val modes: Map<PrayerType, AdhanMode> = mapOf(
        PrayerType.FAJR to AdhanMode.FULL_ADHAN,
        PrayerType.SUNRISE to AdhanMode.OFF,
        PrayerType.DHUHR to AdhanMode.FULL_ADHAN,
        PrayerType.ASR to AdhanMode.FULL_ADHAN,
        PrayerType.MAGHRIB to AdhanMode.FULL_ADHAN,
        PrayerType.ISHA to AdhanMode.FULL_ADHAN
    ),
    val prePrayerReminderMinutes: Int = 0,
    val muezzinVoiceId: String = MuezzinVoice.MAKKAH_HARAM.id,
    val fajrMuezzinVoiceId: String = MuezzinVoice.FAJR_MAKKAH.id,
    val perPrayerMuezzinIds: Map<PrayerType, String> = emptyMap(),
    val distinctFajrAdhan: Boolean = true,
    val volumePercent: Int = 85,
    val isMuted: Boolean = false
) {
    fun resolveVoiceFor(prayer: PrayerType): MuezzinVoice {
        val override = perPrayerMuezzinIds[prayer]
        if (!override.isNullOrBlank()) return MuezzinVoice.fromId(override)
        return if (prayer == PrayerType.FAJR && distinctFajrAdhan) {
            MuezzinVoice.fromId(fajrMuezzinVoiceId)
        } else {
            MuezzinVoice.fromId(muezzinVoiceId)
        }
    }
}

data class CalculationConfig(
    val method: CalcMethodOption = CalcMethodOption.AUTO,
    val madhab: MadhabOption = MadhabOption.SHAFI,
    val highLat: HighLatOption = HighLatOption.MIDDLE_OF_THE_NIGHT,
    val offsetsMinutes: Map<PrayerType, Int> = emptyMap(),
    val use24Hour: Boolean = false,
    val useEasternDigits: Boolean = true,
    val hijriDayAdjustment: Int = 0,
    val ramadanMode: Boolean = false
)

data class QuranPreferences(
    val fontSizeSp: Float = 36f,
    val lineSpacingMultiplier: Float = 1.8f,
    val readingTheme: QuranReadingTheme = QuranReadingTheme.LIGHT,
    val keepScreenOn: Boolean = true,
    val pageViewMode: Boolean = false,
    val lastReadSurahNumber: Int = 1,
    val lastReadAyahInSurah: Int = 1,
    val selectedReciterEdition: String = "ar.alafasy",
    val showTranslation: Boolean = false,
    val selectedTranslationEdition: String = "",
    val selectedTranslationName: String = ""
)

data class AdhkarItem(
    val id: String,
    val title: String,
    val arabic: String,
    val benefit: String,
    val reference: String,
    val targetCount: Int,
    val isMorning: Boolean,
    val isEvening: Boolean
)
