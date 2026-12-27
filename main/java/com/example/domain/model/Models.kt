package com.example.domain.model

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
    val origin: String,
    val licenseNote: String
) {
    MAKKA(
        id = "makkah_traditional",
        displayName = "نغمة مكة الهادئة",
        origin = "نغمة المنبه المدمجة في النظام",
        licenseNote = "تستخدم نغمة النظام الافتراضية احترامًا لحقوق النشر؛ يمكنك استبدالها بتسجيل مرخص."
    ),
    MADINA(
        id = "madinah_calm",
        displayName = "نغمة المدينة الساكنة",
        origin = "نغمة الإشعار المدمجة في النظام",
        licenseNote = "تستخدم نغمة الإشعار الافتراضية حتى يُضاف تسجيل مرخص."
    ),
    AL_AQSA(
        id = "aqsa_resonant",
        displayName = "نغمة الأقصى الرنانة",
        origin = "نغمة الرنين المدمجة في النظام",
        licenseNote = "تستخدم نغمة الرنين الافتراضية في الجهاز وتقبل استبدالها بتسجيل مرخص."
    ),
    FAJR_DAWN(
        id = "fajr_dawn_special",
        displayName = "نغمة الفجر الخاصة",
        origin = "قناة منبه مستقلة للفجر",
        licenseNote = "مخصصة لصلاة الفجر وتميّزها عن بقية الصلوات؛ يمكن إضافة تسجيل مرخص لاحقًا."
    )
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
    val muezzinVoiceId: String = MuezzinVoice.MAKKA.id,
    val distinctFajrAdhan: Boolean = true,
    val volumePercent: Int = 85,
    val isMuted: Boolean = false
)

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
