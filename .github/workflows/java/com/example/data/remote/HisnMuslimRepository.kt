package com.example.data.remote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File

data class HisnChapter(
    val id: Int,
    val title: String,
    val audioUrl: String
)

data class HisnDhikr(
    val id: Int,
    val text: String,
    val repeat: Int,
    val audioUrl: String
)

enum class AdhkarSplitMode {
    ALL,
    MORNING_ONLY,
    EVENING_ONLY
}

data class AdhkarPreset(
    val titleRes: Int,
    val chapterIds: List<Int>,
    val splitMode: AdhkarSplitMode = AdhkarSplitMode.ALL,
    val showAllChaptersInitially: Boolean = false
)

/**
 * Fetches verbatim Arabic Adhkar from Hisn al-Muslim API (hisnmuslim.com)
 * and caches responses locally for offline access. Zero hardcoded/modified texts.
 */
class HisnMuslimRepository(
    private val context: Context,
    private val httpClient: OkHttpClient
) {
    private val cacheDir: File by lazy {
        File(context.filesDir, "hisn_cache").apply { mkdirs() }
    }

    companion object {
        const val INDEX_URL = "https://www.hisnmuslim.com/api/ar/husn_ar.json"
        fun chapterUrl(id: Int) = "https://www.hisnmuslim.com/api/ar/$id.json"

        // Verified chapter IDs from husn_ar.json
        const val ID_MORNING_EVENING = 27
        const val ID_SLEEP = 28
        const val ID_WAKEUP = 1
        const val ID_AFTER_PRAYER = 25
        val IDS_MOSQUE = listOf(12, 13, 14)
        val IDS_TRAVEL = listOf(96, 102, 105)
        val IDS_FOOD = listOf(69, 70, 71, 72, 74)
    }

    suspend fun getChapters(forceRefresh: Boolean = false): Result<Pair<List<HisnChapter>, Boolean>> =
        withContext(Dispatchers.IO) {
            val cacheFile = File(cacheDir, "husn_ar.json")
            val readCache: () -> List<HisnChapter>? = {
                if (cacheFile.exists() && cacheFile.length() > 50L) {
                    runCatching { parseIndex(cacheFile.readText(Charsets.UTF_8)) }.getOrNull()
                } else null
            }

            if (!forceRefresh) {
                readCache()?.takeIf { it.isNotEmpty() }?.let {
                    return@withContext Result.success(it to true)
                }
            }

            runCatching {
                val raw = fetchUtf8(INDEX_URL)
                val chapters = parseIndex(raw)
                if (chapters.isEmpty()) error("Empty Hisn index")
                cacheFile.writeText(raw, Charsets.UTF_8)
                chapters to false
            }.recoverCatching { err ->
                readCache()?.takeIf { it.isNotEmpty() }?.let { return@recoverCatching it to true }
                throw err
            }
        }

    suspend fun getChapterItems(
        chapterId: Int,
        splitMode: AdhkarSplitMode = AdhkarSplitMode.ALL,
        forceRefresh: Boolean = false
    ): Result<Triple<String, List<HisnDhikr>, Boolean>> = withContext(Dispatchers.IO) {
        val cacheFile = File(cacheDir, "chapter_$chapterId.json")
        val readCache: () -> Pair<String, List<HisnDhikr>>? = {
            if (cacheFile.exists() && cacheFile.length() > 20L) {
                runCatching { parseChapter(cacheFile.readText(Charsets.UTF_8)) }.getOrNull()
            } else null
        }

        val loaded: Pair<Pair<String, List<HisnDhikr>>, Boolean> = when {
            !forceRefresh && readCache() != null -> (readCache()!! to true)
            else -> {
                val network = runCatching {
                    val raw = fetchUtf8(chapterUrl(chapterId))
                    val parsed = parseChapter(raw)
                    if (parsed.second.isEmpty()) error("Empty chapter $chapterId")
                    cacheFile.writeText(raw, Charsets.UTF_8)
                    parsed to false
                }
                network.getOrElse { err ->
                    val fallback = readCache()
                    if (fallback != null) fallback to true
                    else return@withContext Result.failure(err)
                }
            }
        }

        val (title, items) = loaded.first
        val isFromCache = loaded.second
        val filtered = when (splitMode) {
            AdhkarSplitMode.ALL -> items
            AdhkarSplitMode.MORNING_ONLY -> items.filter { belongsToMorning(it.text) }
            AdhkarSplitMode.EVENING_ONLY -> items.filter { belongsToEvening(it.text) }
        }
        Result.success(Triple(title, filtered, isFromCache))
    }

    /**
     * Filters chapter 27 items for Morning Adhkar strictly by the wording of each dhikr
     * without altering a single character of the Arabic text.
     */
    private fun belongsToMorning(rawText: String): Boolean {
        val plain = stripDiacritics(rawText)
        val hasEveningOnly = listOf("امسينا", "امسى", "اذا امسى", "حين تمسون", "اللهم بك امسينا").any { plain.contains(it) }
        val hasMorning = listOf("اصبحنا", "اصبح", "اذا اصبح", "حين تصبحون", "اللهم بك اصبحنا").any { plain.contains(it) }
        return if (hasEveningOnly && !hasMorning) false else true
    }

    /**
     * Filters chapter 27 items for Evening Adhkar strictly by the wording of each dhikr
     * without altering a single character of the Arabic text.
     */
    private fun belongsToEvening(rawText: String): Boolean {
        val plain = stripDiacritics(rawText)
        val hasMorningOnly = listOf("اصبحنا", "اصبح", "اذا اصبح", "حين تصبحون", "اللهم بك اصبحنا").any { plain.contains(it) }
        val hasEvening = listOf("امسينا", "امسى", "اذا امسى", "حين تمسون", "اللهم بك امسينا").any { plain.contains(it) }
        return if (hasMorningOnly && !hasEvening) false else true
    }

    private fun stripDiacritics(s: String): String {
        return s.replace(Regex("[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED]"), "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ى', 'ي')
    }

    private fun fetchUtf8(url: String): String {
        val req = Request.Builder().url(url).build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            return body.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
        }
    }

    private fun parseIndex(rawJson: String): List<HisnChapter> {
        val cleaned = rawJson.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
        val root = JSONObject(cleaned)
        val key = if (root.has("العربية")) "العربية" else root.keys().asSequence().firstOrNull() ?: return emptyList()
        val arr = root.optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optInt("ID", -1)
                val title = obj.optString("TITLE").trim()
                val audio = obj.optString("AUDIO_URL").replace("http://", "https://")
                if (id > 0 && title.isNotEmpty()) {
                    add(HisnChapter(id = id, title = title, audioUrl = audio))
                }
            }
        }
    }

    private fun parseChapter(rawJson: String): Pair<String, List<HisnDhikr>> {
        val cleaned = rawJson.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
        val root = JSONObject(cleaned)
        val title = root.keys().asSequence().firstOrNull() ?: return "" to emptyList()
        val arr = root.optJSONArray(title) ?: return title to emptyList()
        val list = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val text = obj.optString("ARABIC_TEXT").trim()
                if (text.isEmpty()) continue
                add(
                    HisnDhikr(
                        id = obj.optInt("ID", i + 1),
                        text = text,
                        repeat = obj.optInt("REPEAT", 1).coerceAtLeast(1),
                        audioUrl = obj.optString("AUDIO").replace("http://", "https://")
                    )
                )
            }
        }
        return title to list
    }
}
