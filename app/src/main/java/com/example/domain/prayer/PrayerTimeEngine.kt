package com.example.domain.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.example.domain.model.CalcMethodOption
import com.example.domain.model.CalculationConfig
import com.example.domain.model.DayPrayerSchedule
import com.example.domain.model.HighLatOption
import com.example.domain.model.MadhabOption
import com.example.domain.model.PrayerMoment
import com.example.domain.model.PrayerType
import com.example.domain.model.SavedLocation
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor

object PrayerTimeEngine {

    private val hijriMonthsArabic = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val gregorianMonthsArabic = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val weekdaysArabic = mapOf(
        Calendar.SUNDAY to "الأحد",
        Calendar.MONDAY to "الإثنين",
        Calendar.TUESDAY to "الثلاثاء",
        Calendar.WEDNESDAY to "الأربعاء",
        Calendar.THURSDAY to "الخميس",
        Calendar.FRIDAY to "الجمعة",
        Calendar.SATURDAY to "السبت"
    )

    /**
     * يحوّل الأرقام الإنجليزية (0-9) إلى عربية شرقية (٠-٩) عند تفعيل الخيار.
     */
    fun formatDigits(input: String, useEasternDigits: Boolean): String {
        if (!useEasternDigits) return input
        val eastern = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(eastern[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun formatNumber(number: Number, useEasternDigits: Boolean): String =
        formatDigits(number.toString(), useEasternDigits)

    fun formatGregorianArabicDate(
        epochMillis: Long,
        timeZoneId: String,
        useEasternDigits: Boolean
    ): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
            timeInMillis = epochMillis
        }
        val dayName = weekdaysArabic[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
        val dayNum = cal.get(Calendar.DAY_OF_MONTH)
        val monthName = gregorianMonthsArabic[cal.get(Calendar.MONTH).coerceIn(0, 11)]
        val year = cal.get(Calendar.YEAR)
        return formatDigits("$dayName، $dayNum $monthName $year", useEasternDigits)
    }

    fun formatHijriArabicDate(
        hijriDay: Int,
        hijriMonthName: String,
        hijriYear: Int,
        useEasternDigits: Boolean
    ): String = formatDigits("$hijriDay $hijriMonthName $hijriYear هـ", useEasternDigits)

    fun resolveMethodForCountry(countryCode: String): CalcMethodOption {
        return when (countryCode.uppercase(Locale.ROOT)) {
            "EG", "SD" -> CalcMethodOption.EGYPTIAN
            "SA", "YE", "BH", "OM" -> CalcMethodOption.UMM_AL_QURA
            "US", "CA" -> CalcMethodOption.ISNA
            "PK", "IN", "BD", "AF" -> CalcMethodOption.KARACHI
            "AE" -> CalcMethodOption.DUBAI
            "KW" -> CalcMethodOption.KUWAIT
            "QA" -> CalcMethodOption.QATAR
            "TR" -> CalcMethodOption.TURKEY
            "SG", "MY", "ID", "BN" -> CalcMethodOption.SINGAPORE
            "GB" -> CalcMethodOption.MOON_SIGHTING
            else -> CalcMethodOption.MUSLIM_WORLD_LEAGUE
        }
    }

    private fun toAdhanParameters(
        methodOption: CalcMethodOption,
        config: CalculationConfig
    ): CalculationParameters {
        val params = when (methodOption) {
            CalcMethodOption.EGYPTIAN -> CalculationMethod.EGYPTIAN.parameters
            CalcMethodOption.UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA.parameters
            CalcMethodOption.ISNA -> CalculationMethod.NORTH_AMERICA.parameters
            CalcMethodOption.MUSLIM_WORLD_LEAGUE, CalcMethodOption.AUTO -> CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
            CalcMethodOption.KARACHI -> CalculationMethod.KARACHI.parameters
            CalcMethodOption.DUBAI -> CalculationMethod.DUBAI.parameters
            CalcMethodOption.KUWAIT -> CalculationMethod.KUWAIT.parameters
            CalcMethodOption.QATAR -> CalculationMethod.QATAR.parameters
            CalcMethodOption.TURKEY -> CalculationMethod.OTHER.parameters.apply {
                fajrAngle = 18.0
                ishaAngle = 17.0
            }
            CalcMethodOption.SINGAPORE -> CalculationMethod.SINGAPORE.parameters
            CalcMethodOption.MOON_SIGHTING -> CalculationMethod.MOON_SIGHTING_COMMITTEE.parameters
        }
        params.madhab = when (config.madhab) {
            MadhabOption.SHAFI -> Madhab.SHAFI
            MadhabOption.HANAFI -> Madhab.HANAFI
        }
        params.highLatitudeRule = when (config.highLat) {
            HighLatOption.MIDDLE_OF_THE_NIGHT -> HighLatitudeRule.MIDDLE_OF_THE_NIGHT
            HighLatOption.SEVENTH_OF_THE_NIGHT -> HighLatitudeRule.SEVENTH_OF_THE_NIGHT
            HighLatOption.TWILIGHT_ANGLE -> HighLatitudeRule.TWILIGHT_ANGLE
        }
        params.adjustments.fajr = config.offsetsMinutes[PrayerType.FAJR] ?: 0
        params.adjustments.sunrise = config.offsetsMinutes[PrayerType.SUNRISE] ?: 0
        params.adjustments.dhuhr = config.offsetsMinutes[PrayerType.DHUHR] ?: 0
        params.adjustments.asr = config.offsetsMinutes[PrayerType.ASR] ?: 0
        params.adjustments.maghrib = config.offsetsMinutes[PrayerType.MAGHRIB] ?: 0
        params.adjustments.isha = config.offsetsMinutes[PrayerType.ISHA] ?: 0
        return params
    }

    fun calculateSchedule(
        location: SavedLocation,
        config: CalculationConfig,
        nowMillis: Long = System.currentTimeMillis()
    ): DayPrayerSchedule {
        val tz = TimeZone.getTimeZone(location.timeZoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val resolvedMethod = if (config.method == CalcMethodOption.AUTO) {
            resolveMethodForCountry(location.countryCode)
        } else {
            config.method
        }
        val todayMoments = computeDayMoments(
            lat = location.latitude,
            lon = location.longitude,
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            methodOption = resolvedMethod,
            config = config
        )

        val upcomingToday = todayMoments.firstOrNull { it.epochMillis > nowMillis }
        val isTomorrow: Boolean
        val nextPrayer: PrayerMoment?
        if (upcomingToday != null) {
            nextPrayer = upcomingToday
            isTomorrow = false
        } else {
            val tomorrowCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
            val tomorrowMoments = computeDayMoments(
                lat = location.latitude,
                lon = location.longitude,
                year = tomorrowCal.get(Calendar.YEAR),
                month = tomorrowCal.get(Calendar.MONTH) + 1,
                day = tomorrowCal.get(Calendar.DAY_OF_MONTH),
                methodOption = resolvedMethod,
                config = config
            )
            nextPrayer = tomorrowMoments.firstOrNull()
            isTomorrow = true
        }

        val activePeriod = todayMoments.lastOrNull { it.epochMillis <= nowMillis }?.type
            ?: PrayerType.ISHA

        val fajrMillis = todayMoments.first { it.type == PrayerType.FAJR }.epochMillis
        val imsakMillis = fajrMillis - (10 * 60 * 1000L)

        val hijri = gregorianToHijri(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            adjustmentDays = config.hijriDayAdjustment
        )

        return DayPrayerSchedule(
            dateMillis = nowMillis,
            timeZoneId = location.timeZoneId,
            prayers = todayMoments,
            imsakMillis = imsakMillis,
            nextPrayer = nextPrayer,
            isNextPrayerTomorrow = isTomorrow,
            activePeriod = activePeriod,
            methodUsed = resolvedMethod,
            hijriDay = hijri.first,
            hijriMonthName = hijriMonthsArabic[(hijri.second - 1).coerceIn(0, 11)],
            hijriYear = hijri.third
        )
    }

    fun calculateMonthlyTimetable(
        location: SavedLocation,
        config: CalculationConfig,
        year: Int,
        monthOneBased: Int
    ): List<Pair<Int, List<PrayerMoment>>> {
        val tz = TimeZone.getTimeZone(location.timeZoneId)
        val cal = Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthOneBased - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val resolvedMethod = if (config.method == CalcMethodOption.AUTO) {
            resolveMethodForCountry(location.countryCode)
        } else {
            config.method
        }
        return (1..daysInMonth).map { day ->
            day to computeDayMoments(
                lat = location.latitude,
                lon = location.longitude,
                year = year,
                month = monthOneBased,
                day = day,
                methodOption = resolvedMethod,
                config = config
            )
        }
    }

    private fun computeDayMoments(
        lat: Double,
        lon: Double,
        year: Int,
        month: Int,
        day: Int,
        methodOption: CalcMethodOption,
        config: CalculationConfig
    ): List<PrayerMoment> {
        val coords = Coordinates(lat, lon)
        val date = DateComponents(year, month, day)
        val params = toAdhanParameters(methodOption, config)
        val pt = PrayerTimes(coords, date, params)
        val fallbackDhuhr = pt.dhuhr?.time ?: Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val fajrTime = pt.fajr?.time ?: (fallbackDhuhr - 6 * 3600_000L)
        val sunriseTime = pt.sunrise?.time ?: (fallbackDhuhr - 4 * 3600_000L)
        val asrTime = pt.asr?.time ?: (fallbackDhuhr + 3 * 3600_000L)
        val maghribTime = pt.maghrib?.time ?: (fallbackDhuhr + 6 * 3600_000L)
        val ishaTime = pt.isha?.time ?: (fallbackDhuhr + 7 * 3600_000L)
        return listOf(
            PrayerMoment(PrayerType.FAJR, fajrTime),
            PrayerMoment(PrayerType.SUNRISE, sunriseTime),
            PrayerMoment(PrayerType.DHUHR, fallbackDhuhr),
            PrayerMoment(PrayerType.ASR, asrTime),
            PrayerMoment(PrayerType.MAGHRIB, maghribTime),
            PrayerMoment(PrayerType.ISHA, ishaTime)
        )
    }

    fun formatTime(
        epochMillis: Long,
        timeZoneId: String,
        use24Hour: Boolean,
        useEasternDigits: Boolean = true,
        compactNoSuffix: Boolean = false
    ): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
            timeInMillis = epochMillis
        }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        val raw = if (use24Hour || compactNoSuffix) {
            String.format(Locale.US, "%02d:%02d", hour24, min)
        } else {
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            val suffix = if (hour24 < 12) "ص" else "م"
            String.format(Locale.US, "%d:%02d %s", hour12, min, suffix)
        }
        return formatDigits(raw, useEasternDigits)
    }

    fun formatCountdown(remainingMillis: Long, useEasternDigits: Boolean = true): String {
        val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val raw = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        return formatDigits(raw, useEasternDigits)
    }

    fun gregorianToHijri(
        year: Int,
        month: Int,
        day: Int,
        adjustmentDays: Int = 0
    ): Triple<Int, Int, Int> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day + adjustmentDays)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)

        val jd = ((1461 * (y + 4800 + (m - 14) / 12)) / 4) +
            ((367 * (m - 2 - 12 * ((m - 14) / 12))) / 12) -
            ((3 * ((y + 4900 + (m - 14) / 12) / 100)) / 4) + d - 32075

        val l = jd - 1948440 + 10632
        val n = floor((l - 1) / 10631.0).toInt()
        var rem = l - 10631 * n + 354
        val j = (floor((10985 - rem) / 5316.0).toInt()) * (floor((50 * rem) / 17719.0).toInt()) +
            (floor(rem / 5670.0).toInt()) * (floor((43 * rem) / 15238.0).toInt())
        rem = rem - (floor((30 - j) / 15.0).toInt()) * (floor((17719 * j) / 50.0).toInt()) -
            (floor(j / 16.0).toInt()) * (floor((15238 * j) / 43.0).toInt()) + 29
        val hMonth = floor((24 * rem) / 709.0).toInt().coerceIn(1, 12)
        val hDay = (rem - floor((709 * hMonth) / 24.0).toInt()).coerceIn(1, 30)
        val hYear = 30 * n + j - 30
        return Triple(hDay, hMonth, hYear)
    }
}
