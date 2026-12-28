package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.NoorApplication
import com.example.data.local.DownloadedSurahEntity
import com.example.data.repository.QuranRepository
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

class SurahAudioDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_EDITION = "edition"
        const val KEY_SURAH_NUMBER = "surah_number"
        const val KEY_PROGRESS = "progress"
    }

    private val client = OkHttpClient()

    override suspend fun doWork(): Result {
        val edition = inputData.getString(KEY_EDITION) ?: return Result.failure()
        val surahNumber = inputData.getInt(KEY_SURAH_NUMBER, -1)
        if (surahNumber !in 1..114) return Result.failure()

        val app = applicationContext as NoorApplication
        val dao = app.container.database.quranDao()
        val ayahs = dao.getAyahsBySurahOnce(surahNumber)
        if (ayahs.isEmpty()) return Result.retry()

        val dir = File(applicationContext.filesDir, "quran_audio/$edition").apply { mkdirs() }
        var totalBytes = 0L

        ayahs.forEachIndexed { index, ayah ->
            val target = File(dir, "${ayah.numberGlobal}.mp3")
            if (!target.exists() || target.length() < 1000L) {
                val primaryUrl = "${QuranRepository.AUDIO_CDN_BASE}/$edition/${ayah.numberGlobal}.mp3"
                val fallbackUrl = "https://cdn.islamic.network/quran/audio/64/$edition/${ayah.numberGlobal}.mp3"
                val downloaded = downloadFile(primaryUrl, target) || downloadFile(fallbackUrl, target)
                if (!downloaded) return Result.retry()
                delay(120L) // Respect CDN rate limits
            }
            totalBytes += target.length()
            val progress = (((index + 1) * 100) / ayahs.size).coerceIn(0, 100)
            setProgress(workDataOf(KEY_PROGRESS to progress))
        }

        dao.insertDownloadedSurah(
            DownloadedSurahEntity(
                id = "${edition}_$surahNumber",
                edition = edition,
                surahNumber = surahNumber,
                ayahCount = ayahs.size,
                sizeBytes = totalBytes
            )
        )
        return Result.success()
    }

    private fun downloadFile(url: String, target: File): Boolean {
        return runCatching {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return false
                val body = response.body ?: return false
                target.outputStream().use { output ->
                    body.byteStream().copyTo(output)
                }
                target.length() > 500L
            }
        }.getOrDefault(false)
    }
}
