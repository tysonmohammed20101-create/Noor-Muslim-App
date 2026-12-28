package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import android.content.res.Configuration
import com.example.service.AlarmScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 36])
class ExampleRobolectricTest {

  @Test
  fun `app name and notifications use Noor Al-Muslim`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Noor Al-Muslim", context.getString(R.string.app_name))

    val arConfig = Configuration(context.resources.configuration).apply {
      setLocale(Locale("ar"))
    }
    val arContext = context.createConfigurationContext(arConfig)
    assertEquals("نور المسلم", arContext.getString(R.string.app_name))
    assertTrue(
      "Expected floating tasbih notification title to include نور المسلم",
      arContext.getString(R.string.floating_tasbih_notif_title).contains("نور المسلم")
    )
    assertTrue(
      "Expected exact alarm check to succeed cleanly",
      AlarmScheduler.canScheduleExactAlarms(context) || android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
    )
  }

  @Test
  fun `quran display helper separates bismillah without altering text`() {
    // Surah 1 (Al-Fatihah): Bismillah IS Ayah 1, no extra header above it
    assertEquals(false, com.example.domain.quran.QuranDisplayHelper.shouldShowBismillahHeader(1))
    val fatihah1 = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
    assertEquals(fatihah1, com.example.domain.quran.QuranDisplayHelper.stripLeadingBismillahForDisplay(1, 1, fatihah1))

    // Surah 2 (Al-Baqarah): header shown, leading Bismillah stripped from Ayah 1 display only
    assertEquals(true, com.example.domain.quran.QuranDisplayHelper.shouldShowBismillahHeader(2))
    val baqarah1WithBismillah = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ الٓمٓ"
    assertEquals("الٓمٓ", com.example.domain.quran.QuranDisplayHelper.stripLeadingBismillahForDisplay(2, 1, baqarah1WithBismillah))

    // Surah 9 (At-Tawbah): no Bismillah header
    assertEquals(false, com.example.domain.quran.QuranDisplayHelper.shouldShowBismillahHeader(9))
    val tawbah1 = "بَرَآءَةٌ مِّنَ ٱللَّهِ وَرَسُولِهِ"
    assertEquals(tawbah1, com.example.domain.quran.QuranDisplayHelper.stripLeadingBismillahForDisplay(9, 1, tawbah1))
  }

  @Test
  fun `reciter parser classifies murattal and mujawwad strictly for featured reciters`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.remote.MushafRepository(context, okhttp3.OkHttpClient())
    val sampleJson = """
      {
        "reciters": [
          {
            "id": 999,
            "name": "قارئ غير مطلوب",
            "moshaf": [
              {"id": 9991, "name": "حفص عن عاصم - مرتل", "server": "https://example.com/x/", "surah_list": "1,2"}
            ]
          },
          {
            "id": 112,
            "name": "محمد صديق المنشاوي",
            "moshaf": [
              {"id": 114, "name": "حفص عن عاصم - المصحف المعلم", "server": "https://example.com/r3/", "surah_list": "1,2,3"},
              {"id": 113, "name": "حفص عن عاصم - المصحف المجود", "server": "https://example.com/r2/", "surah_list": "1,2"},
              {"id": 112, "name": "حفص عن عاصم - مرتل", "server": "https://example.com/r1/", "surah_list": "1,2,3,4"}
            ]
          },
          {
            "id": 241,
            "name": "محمد رفعت",
            "moshaf": [
              {"id": 241, "name": "حفص عن عاصم - مرتل", "server": "https://example.com/ref/", "surah_list": "1,2,3"}
            ]
          }
        ]
      }
    """.trimIndent()

    val parsed = repo.parseMp3QuranReciters(sampleJson)
    val murattal = parsed.filter { it.style == com.example.data.remote.RecitationStyle.MURATTAL }
    val mujawwad = parsed.filter { it.style == com.example.data.remote.RecitationStyle.MUJAWWAD }

    assertEquals(listOf(112, 241), murattal.map { it.id })
    assertEquals(listOf(112), mujawwad.map { it.id })
    assertEquals(113, mujawwad.first().moshafId)
    assertEquals(setOf(1, 2), mujawwad.first().surahList)
    assertEquals(setOf(1, 2, 3), murattal.last().surahList)
  }

  @Test
  fun `adhkar daily progress persists same day and resets next day`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = com.example.ui.screens.AdhkarDailyProgressStore(context)
    val day1 = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.MAY, 10, 8, 0, 0) }.timeInMillis
    val day1Later = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.MAY, 10, 21, 0, 0) }.timeInMillis
    val day2 = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.MAY, 11, 6, 0, 0) }.timeInMillis

    store.save("preset_morning", index = 3, finished = false, counts = mapOf("p_27_1" to 2, "p_27_2" to 1), nowMillis = day1)
    val loadedSameDay = store.load("preset_morning", nowMillis = day1Later)
    assertEquals(3, loadedSameDay.index)
    assertEquals(false, loadedSameDay.finished)
    assertEquals(mapOf("p_27_1" to 2, "p_27_2" to 1), loadedSameDay.counts)

    val loadedNextDay = store.load("preset_morning", nowMillis = day2)
    assertEquals(0, loadedNextDay.index)
    assertEquals(false, loadedNextDay.finished)
    assertTrue(loadedNextDay.counts.isEmpty())

    assertEquals("تقبّل الله منك، وبارك في لسانك ووقتك", context.getString(R.string.adhkar_finish_message))
    assertEquals("العودة للرئيسية", context.getString(R.string.adhkar_back_home))
    assertEquals("إعادة", context.getString(R.string.adhkar_restart))
  }

  @Test
  fun `minshawi muezzin is registered with bundled audio and correct label`() {
    val minshawi = com.example.domain.model.MuezzinVoice.fromId("minshawi")
    assertEquals(com.example.domain.model.MuezzinVoice.MINSHAWI, minshawi)
    assertEquals("الشيخ محمد صديق المنشاوي", minshawi.displayName)
    assertEquals(R.raw.adhan_minshawi, minshawi.rawResId)
    assertTrue(com.example.domain.model.MuezzinVoice.standardVoices.contains(minshawi))
    assertTrue(com.example.domain.model.MuezzinVoice.fajrVoices.contains(minshawi))
  }

  @Test
  fun `location helper formats city governorate country and detects travel`() {
    val cityGov = com.example.data.location.LocationHelper.buildCityAndGovernorate("طنطا", "محافظة الغربية")
    assertEquals("طنطا، محافظة الغربية", cityGov)

    val sameCityGov = com.example.data.location.LocationHelper.buildCityAndGovernorate("القاهرة", "القاهرة")
    assertEquals("القاهرة", sameCityGov)

    val cairo = com.example.domain.model.SavedLocation(
      cityName = cityGov,
      countryName = "مصر",
      countryCode = "EG",
      latitude = 30.7865,
      longitude = 31.0004,
      timeZoneId = "Africa/Cairo",
      isFromGps = true
    )
    assertEquals("طنطا، محافظة الغربية، مصر", com.example.data.location.LocationHelper.formatDisplayLabel(cairo))

    val nearby = cairo.copy(latitude = 30.7900, longitude = 31.0050)
    assertEquals(false, com.example.data.location.LocationHelper.hasSignificantTravel(cairo, nearby))

    val traveled = cairo.copy(latitude = 30.0444, longitude = 31.2357)
    assertEquals(true, com.example.data.location.LocationHelper.hasSignificantTravel(cairo, traveled))

    val tzChanged = cairo.copy(timeZoneId = "Asia/Riyadh")
    assertEquals(true, com.example.data.location.LocationHelper.hasSignificantTravel(cairo, tzChanged))
  }
}
