package com.example.data.repository

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.local.AyahEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadedSurahEntity
import com.example.data.local.QuranDao
import com.example.data.local.ReciterEntity
import com.example.data.local.SurahEntity
import com.example.data.preferences.SettingsDataStore
import com.example.data.remote.AlQuranApiService
import com.example.domain.quran.ArabicTextNormalizer
import com.example.worker.SurahAudioDownloadWorker
import com.example.R
import com.example.data.remote.EditionDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

sealed interface QuranDownloadResult {
    data class Verified(val surahCount: Int, val ayahCount: Int) : QuranDownloadResult
    data class Error(val message: String) : QuranDownloadResult
}

class QuranRepository(
    private val context: Context,
    private val api: AlQuranApiService,
    private val dao: QuranDao,
    private val settings: SettingsDataStore
) {
    companion object {
        const val EXPECTED_SURAH_COUNT = 114
        const val EXPECTED_AYAH_COUNT = 6236
        const val AUDIO_CDN_BASE = "https://cdn.islamic.network/quran/audio/128"
    }

    val surahsFlow: Flow<List<SurahEntity>> = dao.observeSurahs()
    val juzNumbersFlow: Flow<List<Int>> = dao.observeJuzNumbers()
    val bookmarksFlow: Flow<List<BookmarkEntity>> = dao.observeBookmarks()
    val recitersFlow: Flow<List<ReciterEntity>> = dao.observeReciters()
    val downloadedSurahsFlow: Flow<List<DownloadedSurahEntity>> = dao.observeDownloadedSurahs()

    fun observeAyahsBySurah(surahNumber: Int): Flow<List<AyahEntity>> =
        dao.observeAyahsBySurah(surahNumber)

    fun observeAyahsByJuz(juzNumber: Int): Flow<List<AyahEntity>> =
        dao.observeAyahsByJuz(juzNumber)

    fun observeAyahsByPage(pageNumber: Int): Flow<List<AyahEntity>> =
        dao.observeAyahsByPage(pageNumber)

    suspend fun getAyahsBySurahOnce(surahNumber: Int): List<AyahEntity> =
        dao.getAyahsBySurahOnce(surahNumber)

    suspend fun downloadFullQuran(
        onProgress: (Int) -> Unit = {}
    ): QuranDownloadResult = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(15)
            val response = api.getFullQuran("quran-uthmani")
            if (response.code != 200 || response.data.surahs.isEmpty()) {
                return@withContext QuranDownloadResult.Error(context.getString(R.string.error_quran_download))
            }
            onProgress(45)
            val surahEntities = response.data.surahs.map { s ->
                SurahEntity(
                    number = s.number,
                    nameArabic = s.name,
                    englishName = s.englishName,
                    englishNameTranslation = s.englishNameTranslation,
                    revelationType = if (s.revelationType.equals("Meccan", true)) {
                        context.getString(R.string.meccan)
                    } else {
                        context.getString(R.string.medinan)
                    },
                    numberOfAyahs = s.ayahs.size
                )
            }
            val ayahEntities = response.data.surahs.flatMap { s ->
                s.ayahs.map { a ->
                    AyahEntity(
                        numberGlobal = a.number,
                        surahNumber = s.number,
                        numberInSurah = a.numberInSurah,
                        textUthmani = a.text,
                        textNormalized = ArabicTextNormalizer.normalizeForSearch(a.text),
                        juz = a.juz,
                        page = a.page,
                        hizbQuarter = a.hizbQuarter
                    )
                }
            }

            if (surahEntities.size != EXPECTED_SURAH_COUNT || ayahEntities.size != EXPECTED_AYAH_COUNT) {
                return@withContext QuranDownloadResult.Error(
                    context.getString(R.string.error_quran_integrity, surahEntities.size, ayahEntities.size)
                )
            }

            onProgress(70)
            dao.insertSurahs(surahEntities)
            ayahEntities.chunked(500).forEach { batch ->
                dao.insertAyahs(batch)
            }
            settings.markQuranVerified(true)
            onProgress(100)
            QuranDownloadResult.Verified(surahEntities.size, ayahEntities.size)
        }.getOrElse {
            QuranDownloadResult.Error(context.getString(R.string.error_network))
        }
    }

    suspend fun fetchTranslationEditions(): Result<List<EditionDto>> = withContext(Dispatchers.IO) {
        runCatching {
            val response = api.getEditions(format = "text", type = "translation")
            response.data.filter { it.format.equals("text", true) && it.type.equals("translation", true) }
        }
    }

    suspend fun fetchAndCacheSurahTranslation(
        surahNumber: Int,
        edition: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val response = api.getSurah(surahNumber, edition)
            if (response.code != 200 || response.data.ayahs.isEmpty()) {
                error("Empty translation response")
            }
            response.data.ayahs.forEach { dto ->
                dao.updateTranslation(dto.number, dto.text, edition)
            }
        }
    }

    suspend fun refreshReciters(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val response = api.getAudioEditions()
            val entities = response.data
                .filter { it.format.equals("audio", ignoreCase = true) && it.language.equals("ar", ignoreCase = true) }
                .map { dto ->
                    ReciterEntity(
                        identifier = dto.identifier,
                        language = dto.language,
                        name = dto.name,
                        englishName = dto.name,
                        format = dto.format,
                        type = dto.type
                    )
                }
            dao.insertReciters(entities)
            entities.size
        }
    }

    suspend fun searchAyahs(query: String): List<AyahEntity> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        val normalized = ArabicTextNormalizer.normalizeForSearch(trimmed)
        dao.searchAyahs(query = normalized, rawQuery = trimmed)
    }

    suspend fun toggleBookmark(ayah: AyahEntity, surahName: String, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) {
            dao.deleteBookmark(ayah.numberGlobal)
        } else {
            dao.upsertBookmark(
                BookmarkEntity(
                    numberGlobal = ayah.numberGlobal,
                    surahNumber = ayah.surahNumber,
                    numberInSurah = ayah.numberInSurah,
                    surahName = surahName,
                    snippet = ayah.textUthmani.take(90)
                )
            )
        }
    }

    suspend fun deleteBookmark(numberGlobal: Int) {
        dao.deleteBookmark(numberGlobal)
    }

    fun getAyahAudioUrl(edition: String, globalAyahNumber: Int): String {
        val localFile = File(context.filesDir, "quran_audio/$edition/$globalAyahNumber.mp3")
        return if (localFile.exists() && localFile.length() > 1000L) {
            localFile.toURI().toString()
        } else {
            "$AUDIO_CDN_BASE/$edition/$globalAyahNumber.mp3"
        }
    }

    fun getFallbackAyahAudioUrl(edition: String, globalAyahNumber: Int): String =
        "https://cdn.islamic.network/quran/audio/64/$edition/$globalAyahNumber.mp3"

    suspend fun resolveSurahAudioUrls(
        surahNumber: Int,
        edition: String
    ): Map<Int, String> = withContext(Dispatchers.IO) {
        runCatching {
            val response = api.getSurah(surahNumber, edition)
            response.data.ayahs.associate { dto ->
                val localFile = File(context.filesDir, "quran_audio/$edition/${dto.number}.mp3")
                val resolved = when {
                    localFile.exists() && localFile.length() > 1000L -> localFile.toURI().toString()
                    !dto.audio.isNullOrBlank() -> dto.audio
                    !dto.audioSecondary.isNullOrEmpty() -> dto.audioSecondary.first()
                    else -> getFallbackAyahAudioUrl(edition, dto.number)
                }
                dto.number to resolved
            }
        }.getOrDefault(emptyMap())
    }

    fun enqueueSurahAudioDownload(edition: String, surahNumber: Int) {
        val request = OneTimeWorkRequestBuilder<SurahAudioDownloadWorker>()
            .addTag("surah_download_${edition}_$surahNumber")
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setInputData(
                workDataOf(
                    SurahAudioDownloadWorker.KEY_EDITION to edition,
                    SurahAudioDownloadWorker.KEY_SURAH_NUMBER to surahNumber
                )
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "download_surah_${edition}_$surahNumber",
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    suspend fun deleteDownloadedSurah(edition: String, surahNumber: Int) = withContext(Dispatchers.IO) {
        val ayahs = dao.getAyahsBySurahOnce(surahNumber)
        ayahs.forEach { ayah ->
            val file = File(context.filesDir, "quran_audio/$edition/${ayah.numberGlobal}.mp3")
            if (file.exists()) file.delete()
        }
        dao.deleteDownloadedSurah("${edition}_$surahNumber")
    }
}
