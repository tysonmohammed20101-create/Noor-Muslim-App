package com.example

import com.example.domain.model.AdhanMode
import com.example.domain.model.AdhanSettings
import com.example.domain.model.CalcMethodOption
import com.example.domain.model.CalculationConfig
import com.example.domain.model.MadhabOption
import com.example.domain.model.PrayerType
import com.example.domain.model.SavedLocation
import com.example.domain.prayer.PrayerTimeEngine
import com.example.domain.qibla.QiblaCalculator
import com.example.domain.quran.ArabicTextNormalizer
import com.example.domain.quran.QuranDisplayHelper
import com.example.service.AlarmScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class NoorDomainTest {

    private fun epochFor(year: Int, month: Int, day: Int, hour: Int, min: Int, tzId: String): Long {
        return Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply {
            set(year, month - 1, day, hour, min, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun countryMethodMappingMatchesOfficialAuthorities() {
        assertEquals(CalcMethodOption.EGYPTIAN, PrayerTimeEngine.resolveMethodForCountry("EG"))
        assertEquals(CalcMethodOption.UMM_AL_QURA, PrayerTimeEngine.resolveMethodForCountry("SA"))
        assertEquals(CalcMethodOption.ISNA, PrayerTimeEngine.resolveMethodForCountry("US"))
        assertEquals(CalcMethodOption.ISNA, PrayerTimeEngine.resolveMethodForCountry("CA"))
        assertEquals(CalcMethodOption.TURKEY, PrayerTimeEngine.resolveMethodForCountry("TR"))
        assertEquals(CalcMethodOption.SINGAPORE, PrayerTimeEngine.resolveMethodForCountry("ID"))
        assertEquals(CalcMethodOption.KARACHI, PrayerTimeEngine.resolveMethodForCountry("PK"))
        assertEquals(CalcMethodOption.MUSLIM_WORLD_LEAGUE, PrayerTimeEngine.resolveMethodForCountry("ZZ"))
    }

    @Test
    fun prayerOrderAndHanafiAsrAreCorrect() {
        val cairo = SavedLocation("Cairo", "Egypt", "EG", 30.0444, 31.2357, "Africa/Cairo")
        val now = epochFor(2026, 6, 15, 10, 0, "Africa/Cairo")

        val shafi = PrayerTimeEngine.calculateSchedule(cairo, CalculationConfig(madhab = MadhabOption.SHAFI), now)
        val hanafi = PrayerTimeEngine.calculateSchedule(cairo, CalculationConfig(madhab = MadhabOption.HANAFI), now)

        assertEquals(
            listOf(
                PrayerType.FAJR,
                PrayerType.SUNRISE,
                PrayerType.DHUHR,
                PrayerType.ASR,
                PrayerType.MAGHRIB,
                PrayerType.ISHA
            ),
            shafi.prayers.map { it.type }
        )

        val times = shafi.prayers.map { it.epochMillis }
        for (i in 0 until times.lastIndex) {
            assertTrue("Expected strictly increasing prayer times", times[i] < times[i + 1])
        }

        val shafiAsr = shafi.prayers.first { it.type == PrayerType.ASR }.epochMillis
        val hanafiAsr = hanafi.prayers.first { it.type == PrayerType.ASR }.epochMillis
        assertTrue("Hanafi Asr should be later than Shafi Asr", hanafiAsr > shafiAsr)
    }

    @Test
    fun highLatitudeAndDstCalculationAreValid() {
        val tromso = SavedLocation("Tromsø", "Norway", "NO", 69.6492, 18.9553, "Europe/Oslo")
        val summerNow = epochFor(2026, 6, 21, 12, 0, "Europe/Oslo")
        val summerSchedule = PrayerTimeEngine.calculateSchedule(tromso, CalculationConfig(), summerNow)
        assertEquals(6, summerSchedule.prayers.size)

        val nyc = SavedLocation("New York", "United States", "US", 40.7128, -74.0060, "America/New_York")
        val winterNow = epochFor(2026, 1, 15, 10, 0, "America/New_York")
        val dstNow = epochFor(2026, 7, 15, 10, 0, "America/New_York")
        val winterDhuhr = PrayerTimeEngine.formatTime(
            PrayerTimeEngine.calculateSchedule(nyc, CalculationConfig(), winterNow)
                .prayers.first { it.type == PrayerType.DHUHR }.epochMillis,
            nyc.timeZoneId,
            use24Hour = true,
            useEasternDigits = false
        )
        val dstDhuhr = PrayerTimeEngine.formatTime(
            PrayerTimeEngine.calculateSchedule(nyc, CalculationConfig(), dstNow)
                .prayers.first { it.type == PrayerType.DHUHR }.epochMillis,
            nyc.timeZoneId,
            use24Hour = true,
            useEasternDigits = false
        )
        val defaultEasternDhuhr = PrayerTimeEngine.formatTime(
            PrayerTimeEngine.calculateSchedule(nyc, CalculationConfig(), winterNow)
                .prayers.first { it.type == PrayerType.DHUHR }.epochMillis,
            nyc.timeZoneId,
            use24Hour = true
        )
        assertTrue(winterDhuhr.startsWith("12:"))
        assertTrue(defaultEasternDhuhr.startsWith("١٢:"))
        assertTrue(dstDhuhr.startsWith("12:") || dstDhuhr.startsWith("13:"))
    }

    @Test
    fun qiblaBearingAndDistanceVerifyMajorCities() {
        val londonBearing = QiblaCalculator.calculateBearingDegrees(51.5072, -0.1276)
        assertEquals(118.98, londonBearing, 1.5)

        val nycBearing = QiblaCalculator.calculateBearingDegrees(40.7128, -74.0060)
        assertEquals(58.48, nycBearing, 1.5)

        val jakartaBearing = QiblaCalculator.calculateBearingDegrees(-6.2088, 106.8456)
        assertEquals(295.15, jakartaBearing, 1.5)

        val londonDistance = QiblaCalculator.calculateDistanceKm(51.5072, -0.1276)
        assertEquals(4795.0, londonDistance, 80.0)

        // Wrap-around signed turn angle
        assertEquals(20.0, QiblaCalculator.signedTurnDelta(350.0, 10.0), 0.001)
        assertEquals(-20.0, QiblaCalculator.signedTurnDelta(10.0, 350.0), 0.001)
    }

    @Test
    fun alarmSchedulerSkipsSunriseAndOffPrayersAndAddsReminders() {
        val riyadh = SavedLocation("Riyadh", "Saudi Arabia", "SA", 24.7136, 46.6753, "Asia/Riyadh")
        val now = epochFor(2026, 4, 10, 8, 0, "Asia/Riyadh")
        val adhan = AdhanSettings(
            modes = mapOf(
                PrayerType.FAJR to AdhanMode.FULL_ADHAN,
                PrayerType.SUNRISE to AdhanMode.FULL_ADHAN, // Must still be ignored because supportsAdhan = false
                PrayerType.DHUHR to AdhanMode.SHORT_ALERT,
                PrayerType.ASR to AdhanMode.OFF,
                PrayerType.MAGHRIB to AdhanMode.FULL_ADHAN,
                PrayerType.ISHA to AdhanMode.SILENT
            ),
            prePrayerReminderMinutes = 15
        )

        val specs = AlarmScheduler.computeAlarmSpecs(riyadh, CalculationConfig(), adhan, now)
        assertFalse("Sunrise must never have an adhan alarm", specs.any { it.prayerType == PrayerType.SUNRISE })
        assertFalse("OFF prayers must not be scheduled", specs.any { it.prayerType == PrayerType.ASR })
        assertTrue("Reminders should be generated", specs.any { it.isPreReminder })
        assertTrue("All alarms must be in the future", specs.all { it.triggerAtMillis > now })
    }

    @Test
    fun arabicNormalizerMatchesWithAndWithoutDiacritics() {
        val uthmani = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        val plain = "بسم الله الرحمن الرحيم"
        assertEquals(
            ArabicTextNormalizer.normalizeForSearch(plain),
            ArabicTextNormalizer.normalizeForSearch(uthmani)
        )
    }

    @Test
    fun arabicDatesAndDigitStylesFormatCorrectly() {
        assertEquals("١٢٣٤٥٦٧٨٩٠", PrayerTimeEngine.formatDigits("1234567890", useEasternDigits = true))
        assertEquals("1234567890", PrayerTimeEngine.formatDigits("1234567890", useEasternDigits = false))

        val epoch = epochFor(2026, 6, 15, 10, 0, "Africa/Cairo")
        val easternDate = PrayerTimeEngine.formatGregorianArabicDate(epoch, "Africa/Cairo", true)
        val westernDate = PrayerTimeEngine.formatGregorianArabicDate(epoch, "Africa/Cairo", false)
        assertTrue(easternDate.contains("يونيو"))
        assertTrue(easternDate.contains("٢٠٢٦"))
        assertTrue(westernDate.contains("يونيو"))
        assertTrue(westernDate.contains("2026"))

        val hijri = PrayerTimeEngine.formatHijriArabicDate(1, "رمضان", 1447, true)
        assertEquals("١ رمضان ١٤٤٧ هـ", hijri)
        assertEquals("1 رمضان 1447 هـ", PrayerTimeEngine.formatHijriArabicDate(1, "رمضان", 1447, false))
    }

    @Test
    fun bismillahSeparationPreservesQuranTextWithoutDuplication() {
        // Surah 1: Bismillah IS Ayah 1 — no header, never stripped
        assertFalse(QuranDisplayHelper.shouldShowBismillahHeader(1))
        val fatiha1 = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        assertEquals(fatiha1, QuranDisplayHelper.stripLeadingBismillahForDisplay(1, 1, fatiha1))

        // Surah 9: No Bismillah header, never stripped
        assertFalse(QuranDisplayHelper.shouldShowBismillahHeader(9))
        val tawbah1 = "بَرَآءَةٌ مِّنَ ٱللَّهِ وَرَسُولِهِۦ"
        assertEquals(tawbah1, QuranDisplayHelper.stripLeadingBismillahForDisplay(9, 1, tawbah1))

        // Surah 2: Header shown, prepended Bismillah stripped cleanly preserving exact Uthmani marks
        assertTrue(QuranDisplayHelper.shouldShowBismillahHeader(2))
        val baqarah1WithBismillah = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ الٓمٓ"
        assertEquals("الٓمٓ", QuranDisplayHelper.stripLeadingBismillahForDisplay(2, 1, baqarah1WithBismillah))

        // Surah 2 Ayah 1 already without Bismillah: untouched
        assertEquals("الٓمٓ", QuranDisplayHelper.stripLeadingBismillahForDisplay(2, 1, "الٓمٓ"))

        // Surah 112 with leading UTF-8 BOM and variant marks
        val ikhlas1 = "\uFEFFبِسۡمِ ٱللَّهِ ٱلرَّحۡمَـٰنِ ٱلرَّحِيمِ قُلْ هُوَ ٱللَّهُ أَحَدٌ"
        assertEquals("قُلْ هُوَ ٱللَّهُ أَحَدٌ", QuranDisplayHelper.stripLeadingBismillahForDisplay(112, 1, ikhlas1))

        // Surah 27 Ayah 30 (middle of surah): untouched
        val naml30 = "إِنَّهُۥ مِن سُلَيْمَٰنَ وَإِنَّهُۥ بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        assertEquals(naml30, QuranDisplayHelper.stripLeadingBismillahForDisplay(27, 30, naml30))
    }
}
