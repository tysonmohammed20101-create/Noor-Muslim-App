package com.example.data.remote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class MushafSurahMeta(
    val number: Int,
    val nameArabic: String,
    val revelationType: String,
    val numberOfAyahs: Int,
    val startPage: Int
)

data class MushafJuzMeta(
    val number: Int,
    val startSurah: Int,
    val startPage: Int
)

enum class RecitationStyle {
    MURATTAL,
    MUJAWWAD
}

data class Mp3QuranReciter(
    val id: Int,
    val moshafId: Int,
    val name: String,
    val moshafName: String,
    val serverUrl: String,
    val surahList: Set<Int>,
    val style: RecitationStyle
)

data class AyahTimingSegment(
    val ayah: Int,
    val startTimeMs: Long,
    val endTimeMs: Long
)

data class ListeningAyahLine(
    val numberInSurah: Int,
    val textUthmani: String
)

/**
 * Manages the 604-page printed Madani Mushaf (King Fahd Complex Hafs typography),
 * exact Surah/Juz page mapping from api.alquran.cloud/v1/meta, offline page caching,
 * and mp3quran.net reciters list.
 */
class MushafRepository(
    private val context: Context,
    private val httpClient: OkHttpClient
) {
    private val pagesDir: File by lazy {
        File(context.filesDir, "mushaf_pages").apply { mkdirs() }
    }
    private val metaDir: File by lazy {
        File(context.filesDir, "mushaf_meta").apply { mkdirs() }
    }
    private val reciterAudioDir: File by lazy {
        File(context.filesDir, "reciter_audio").apply { mkdirs() }
    }

    companion object {
        const val TOTAL_PAGES = 604
        const val META_URL = "https://api.alquran.cloud/v1/meta"
        const val MP3QURAN_RECITERS_URL = "https://www.mp3quran.net/api/v3/reciters?language=ar"

        const val AYAT_TIMING_READS_URL = "https://www.mp3quran.net/api/v3/ayat_timing/reads"
        const val AYAT_TIMING_SURAH_URL = "https://www.mp3quran.net/api/v3/ayat_timing"

        // Exact order of featured reciters (verified IDs from mp3quran.net API v3)
        private val FEATURED_RECITER_IDS = listOf(
            112, // محمد صديق المنشاوي
            118, // محمود خليل الحصري
            121, // محمود علي البنا
            125, // مصطفى إسماعيل
            51,  // عبدالباسط عبدالصمد
            241, // محمد رفعت
            92,  // ياسر الدوسري
            123, // مشاري العفاسي
            102, // ماهر المعيقلي
            54,  // عبدالرحمن السديس
            253, // إسلام صبحي
            203  // أحمد عامر
        )

        fun normalizeFolderUrl(url: String): String =
            url.replace("http://", "https://").trim().trimEnd('/')

        fun bundledAssetPath(page: Int): String =
            String.format(Locale.US, "mushaf_pages/page%03d.webp", page.coerceIn(1, TOTAL_PAGES))

        fun pageImageUrl(page: Int): String {
            val p = page.coerceIn(1, TOTAL_PAGES)
            return String.format(Locale.US, "https://files.quran.app/hafs/madani/width_1024/page%03d.png", p)
        }

        fun surahAudioUrl(serverUrl: String, surahNumber: Int): String {
            val base = if (serverUrl.endsWith("/")) serverUrl else "$serverUrl/"
            return base + String.format(Locale.US, "%03d.mp3", surahNumber.coerceIn(1, 114))
        }
    }

    @Volatile
    private var cachedBundledAvailable: Boolean? = null

    fun hasBundledPages(): Boolean {
        cachedBundledAvailable?.let { return it }
        val available = runCatching {
            context.assets.open(bundledAssetPath(1)).use { true }
        }.getOrDefault(false)
        cachedBundledAvailable = available
        return available
    }

    fun localPageFile(page: Int): File =
        File(pagesDir, String.format(Locale.US, "page%03d.png", page.coerceIn(1, TOTAL_PAGES)))

    fun countDownloadedPages(): Int {
        if (hasBundledPages()) return TOTAL_PAGES
        return pagesDir.listFiles { f -> f.name.endsWith(".png") && f.length() > 1000L }?.size ?: 0
    }

    fun modelForPage(page: Int): Any {
        if (hasBundledPages()) {
            return "file:///android_asset/${bundledAssetPath(page)}"
        }
        val local = localPageFile(page)
        return if (local.exists() && local.length() > 1000L) local else pageImageUrl(page)
    }

    suspend fun downloadPage(page: Int): Boolean = withContext(Dispatchers.IO) {
        val target = localPageFile(page)
        if (target.exists() && target.length() > 1000L) return@withContext true
        val tmp = File(pagesDir, "${target.name}.tmp")
        runCatching {
            val req = Request.Builder().url(pageImageUrl(page)).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body ?: error("Empty body")
                tmp.outputStream().use { out -> body.byteStream().copyTo(out) }
            }
            if (tmp.length() > 1000L) {
                tmp.renameTo(target)
                true
            } else {
                tmp.delete()
                false
            }
        }.getOrElse {
            tmp.delete()
            false
        }
    }

    fun localSurahAudioFile(reciterId: Int, moshafId: Int, surahNumber: Int): File {
        val dir = File(reciterAudioDir, "${reciterId}_${moshafId}").apply { mkdirs() }
        return File(dir, String.format(Locale.US, "%03d.mp3", surahNumber.coerceIn(1, 114)))
    }

    fun isSurahAudioDownloaded(reciterId: Int, moshafId: Int, surahNumber: Int): Boolean {
        val f = localSurahAudioFile(reciterId, moshafId, surahNumber)
        return f.exists() && f.length() > 4096L
    }

    fun downloadedSurahsForReciter(reciterId: Int, moshafId: Int): Set<Int> {
        val dir = File(reciterAudioDir, "${reciterId}_${moshafId}")
        if (!dir.exists()) return emptySet()
        return dir.listFiles { f -> f.name.endsWith(".mp3") && f.length() > 4096L }
            ?.mapNotNull { it.nameWithoutExtension.toIntOrNull() }
            ?.toSet()
            .orEmpty()
    }

    suspend fun downloadSurahAudio(reciter: Mp3QuranReciter, surahNumber: Int): Result<File> =
        withContext(Dispatchers.IO) {
            val target = localSurahAudioFile(reciter.id, reciter.moshafId, surahNumber)
            if (target.exists() && target.length() > 4096L) return@withContext Result.success(target)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            runCatching {
                val url = surahAudioUrl(reciter.serverUrl, surahNumber)
                val req = Request.Builder().url(url).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body ?: error("Empty body")
                    tmp.outputStream().use { out -> body.byteStream().copyTo(out) }
                }
                if (tmp.length() <= 4096L) error("Incomplete audio")
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
                target
            }.onFailure {
                tmp.delete()
            }
        }

    fun deleteSurahAudio(reciterId: Int, moshafId: Int, surahNumber: Int): Boolean {
        val f = localSurahAudioFile(reciterId, moshafId, surahNumber)
        return if (f.exists()) f.delete() else true
    }

    suspend fun loadMushafMeta(forceRefresh: Boolean = false): Result<Pair<List<MushafSurahMeta>, List<MushafJuzMeta>>> =
        withContext(Dispatchers.IO) {
            val cacheFile = File(metaDir, "quran_meta.json")
            val readCache: () -> Pair<List<MushafSurahMeta>, List<MushafJuzMeta>>? = {
                if (cacheFile.exists() && cacheFile.length() > 100L) {
                    runCatching { parseMeta(cacheFile.readText(Charsets.UTF_8)) }.getOrNull()
                } else null
            }

            val readBundledAsset: () -> Pair<List<MushafSurahMeta>, List<MushafJuzMeta>>? = {
                runCatching {
                    val raw = context.assets.open("quran_meta.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
                    parseMeta(raw)
                }.getOrNull()
            }

            if (!forceRefresh) {
                readCache()?.let { return@withContext Result.success(it) }
                readBundledAsset()?.let { return@withContext Result.success(it) }
            }

            runCatching {
                val req = Request.Builder().url(META_URL).build()
                val raw = httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    resp.body?.string().orEmpty()
                }
                val parsed = parseMeta(raw)
                if (parsed.first.size == 114) {
                    cacheFile.writeText(raw, Charsets.UTF_8)
                }
                parsed
            }.recoverCatching { err ->
                readCache()?.let { return@recoverCatching it }
                readBundledAsset()?.let { return@recoverCatching it }
                throw err
            }
        }

    /**
     * Fetches and caches mp3quran's authoritative list of reads that have verified ayah timings.
     * Returns a map of normalized folderUrl -> timing readId.
     */
    suspend fun loadAyatTimingReads(forceRefresh: Boolean = false): Map<String, Int> =
        withContext(Dispatchers.IO) {
            val cacheFile = File(metaDir, "ayat_timing_reads.json")
            val readCache: () -> Map<String, Int>? = {
                if (cacheFile.exists() && cacheFile.length() > 10L) {
                    runCatching { parseAyatTimingReads(cacheFile.readText(Charsets.UTF_8)) }.getOrNull()
                } else null
            }
            if (!forceRefresh) {
                readCache()?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
            }
            runCatching {
                val req = Request.Builder().url(AYAT_TIMING_READS_URL).build()
                val raw = httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    resp.body?.string().orEmpty()
                }
                val map = parseAyatTimingReads(raw)
                if (map.isNotEmpty()) {
                    cacheFile.writeText(raw, Charsets.UTF_8)
                }
                map
            }.getOrElse {
                readCache().orEmpty()
            }
        }

    /**
     * Fetches verified per-ayah timing segments for a specific (readId, surahNumber).
     * Returns emptyList() when timing is unavailable — caller must NEVER guess timing.
     */
    suspend fun loadAyatTimingForSurah(readId: Int, surahNumber: Int): List<AyahTimingSegment> =
        withContext(Dispatchers.IO) {
            val s = surahNumber.coerceIn(1, 114)
            val cacheFile = File(metaDir, "timing_${readId}_$s.json")
            if (cacheFile.exists() && cacheFile.length() > 5L) {
                runCatching { parseAyatTimingSegments(cacheFile.readText(Charsets.UTF_8)) }
                    .getOrNull()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { return@withContext it }
            }
            runCatching {
                val url = "$AYAT_TIMING_SURAH_URL?surah=$s&read=$readId"
                val req = Request.Builder().url(url).build()
                val raw = httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext emptyList()
                    resp.body?.string().orEmpty()
                }
                val segments = parseAyatTimingSegments(raw)
                if (segments.isNotEmpty()) {
                    cacheFile.writeText(raw, Charsets.UTF_8)
                }
                segments
            }.getOrDefault(emptyList())
        }

    /**
     * Returns exact Uthmani ayahs for listening ayah-by-ayah display.
     * Uses cached local Room/file data first, otherwise fetches from api.alquran.cloud without altering text.
     */
    suspend fun loadSurahUthmaniAyahs(surahNumber: Int): Result<List<ListeningAyahLine>> =
        withContext(Dispatchers.IO) {
            val s = surahNumber.coerceIn(1, 114)
            val cacheFile = File(metaDir, "surah_${s}_uthmani.json")
            val readCache: () -> List<ListeningAyahLine>? = {
                if (cacheFile.exists() && cacheFile.length() > 20L) {
                    runCatching { parseSurahUthmaniAyahs(cacheFile.readText(Charsets.UTF_8)) }
                        .getOrNull()
                        ?.takeIf { it.isNotEmpty() }
                } else null
            }
            readCache()?.let { return@withContext Result.success(it) }

            runCatching {
                val req = Request.Builder()
                    .url("https://api.alquran.cloud/v1/surah/$s/quran-uthmani")
                    .build()
                val raw = httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    resp.body?.string().orEmpty()
                }
                val ayahs = parseSurahUthmaniAyahs(raw)
                if (ayahs.isNotEmpty()) {
                    cacheFile.writeText(raw, Charsets.UTF_8)
                }
                ayahs
            }.recoverCatching { err ->
                readCache()?.let { return@recoverCatching it }
                throw err
            }
        }

    suspend fun loadMp3QuranReciters(forceRefresh: Boolean = false): Result<List<Mp3QuranReciter>> =
        withContext(Dispatchers.IO) {
            val cacheFile = File(metaDir, "mp3quran_reciters.json")
            val readCache: () -> List<Mp3QuranReciter>? = {
                if (cacheFile.exists() && cacheFile.length() > 100L) {
                    runCatching { parseMp3QuranReciters(cacheFile.readText(Charsets.UTF_8)) }.getOrNull()
                } else null
            }

            if (!forceRefresh) {
                readCache()?.takeIf { it.isNotEmpty() }?.let { return@withContext Result.success(it) }
            }

            runCatching {
                val req = Request.Builder().url(MP3QURAN_RECITERS_URL).build()
                val raw = httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    resp.body?.string().orEmpty()
                }
                val list = parseMp3QuranReciters(raw)
                if (list.isNotEmpty()) {
                    cacheFile.writeText(raw, Charsets.UTF_8)
                }
                list
            }.recoverCatching { err ->
                readCache()?.takeIf { it.isNotEmpty() }?.let { return@recoverCatching it }
                throw err
            }
        }

    private fun parseMeta(raw: String): Pair<List<MushafSurahMeta>, List<MushafJuzMeta>> {
        val data = JSONObject(raw).getJSONObject("data")
        val pagesArr = data.getJSONObject("pages").getJSONArray("references")
        val pageRefs = (0 until pagesArr.length()).map { i ->
            val obj = pagesArr.getJSONObject(i)
            (i + 1) to (obj.getInt("surah") to obj.getInt("ayah"))
        }

        fun findPageFor(surah: Int, ayah: Int): Int {
            var matched = 1
            for ((pageNum, ref) in pageRefs) {
                val (s, a) = ref
                if (s < surah || (s == surah && a <= ayah)) {
                    matched = pageNum
                } else {
                    break
                }
            }
            return matched.coerceIn(1, TOTAL_PAGES)
        }

        val surahsArr = data.getJSONObject("surahs").getJSONArray("references")
        val surahs = buildList {
            for (i in 0 until surahsArr.length()) {
                val obj = surahsArr.getJSONObject(i)
                val num = obj.getInt("number")
                add(
                    MushafSurahMeta(
                        number = num,
                        nameArabic = obj.getString("name"),
                        revelationType = if (obj.getString("revelationType").equals("Meccan", true)) "مكية" else "مدنية",
                        numberOfAyahs = obj.getInt("numberOfAyahs"),
                        startPage = findPageFor(num, 1)
                    )
                )
            }
        }

        val juzsArr = data.getJSONObject("juzs").getJSONArray("references")
        val juzs = buildList {
            for (i in 0 until juzsArr.length()) {
                val obj = juzsArr.getJSONObject(i)
                val s = obj.getInt("surah")
                val a = obj.getInt("ayah")
                add(
                    MushafJuzMeta(
                        number = i + 1,
                        startSurah = s,
                        startPage = findPageFor(s, a)
                    )
                )
            }
        }
        return surahs to juzs
    }

    internal fun parseMp3QuranReciters(raw: String): List<Mp3QuranReciter> {
        val root = JSONObject(raw)
        val arr = root.optJSONArray("reciters") ?: return emptyList()
        val featuredIndex = FEATURED_RECITER_IDS.withIndex().associate { (idx, id) -> id to idx }
        val parsed = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optInt("id", -1)
                if (id !in featuredIndex) continue
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val moshafArr = obj.optJSONArray("moshaf") ?: continue

                val byStyle = mutableMapOf<RecitationStyle, MutableList<Pair<JSONObject, Set<Int>>>>()
                for (j in 0 until moshafArr.length()) {
                    val m = moshafArr.optJSONObject(j) ?: continue
                    val moshafName = m.optString("name").trim()
                    val server = m.optString("server").replace("http://", "https://").trim()
                    if (server.isEmpty()) continue

                    // Classify strictly by the official moshaf name — never mix Murattal into Mujawwad
                    val style = when {
                        moshafName.contains("مجود") -> RecitationStyle.MUJAWWAD
                        moshafName.contains("مرتل") -> RecitationStyle.MURATTAL
                        else -> continue
                    }

                    val surahs = m.optString("surah_list")
                        .split(",")
                        .mapNotNull { it.trim().toIntOrNull() }
                        .filter { it in 1..114 }
                        .toSet()
                    if (surahs.isEmpty()) continue

                    byStyle.getOrPut(style) { mutableListOf() }.add(m to surahs)
                }

                // For each available style, prefer Hafs an Asim, then highest surah coverage
                for (style in RecitationStyle.entries) {
                    val candidates = byStyle[style] ?: continue
                    val (bestMoshaf, bestSurahs) = candidates.sortedWith(
                        compareByDescending<Pair<JSONObject, Set<Int>>> { (m, _) ->
                            if (m.optString("name").contains("حفص")) 1 else 0
                        }.thenByDescending { (_, s) ->
                            s.size
                        }
                    ).first()

                    val moshafId = bestMoshaf.optInt("id", id)
                    val server = bestMoshaf.optString("server").replace("http://", "https://").trim()
                    val moshafName = bestMoshaf.optString("name").trim()
                    add(
                        Mp3QuranReciter(
                            id = id,
                            moshafId = moshafId,
                            name = name,
                            moshafName = moshafName,
                            serverUrl = server,
                            surahList = bestSurahs,
                            style = style
                        )
                    )
                }
            }
        }
        return parsed.sortedWith(
            compareBy<Mp3QuranReciter> { featuredIndex[it.id] ?: Int.MAX_VALUE }
                .thenBy { it.style.ordinal }
        )
    }

    private fun parseAyatTimingReads(raw: String): Map<String, Int> {
        val trimmed = raw.trim()
        val arr = if (trimmed.startsWith("[")) {
            org.json.JSONArray(trimmed)
        } else {
            JSONObject(trimmed).optJSONArray("reads") ?: return emptyMap()
        }
        val out = mutableMapOf<String, Int>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optInt("id", -1)
            val folder = obj.optString("folder_url").trim()
            if (id > 0 && folder.isNotEmpty()) {
                out[normalizeFolderUrl(folder)] = id
            }
        }
        return out
    }

    private fun parseAyatTimingSegments(raw: String): List<AyahTimingSegment> {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val arr = org.json.JSONArray(trimmed)
        val out = ArrayList<AyahTimingSegment>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val ayah = obj.optInt("ayah", -1)
            val start = obj.optLong("start_time", -1L)
            val end = obj.optLong("end_time", -1L)
            if (ayah >= 1 && start >= 0L && end > start) {
                out.add(AyahTimingSegment(ayah = ayah, startTimeMs = start, endTimeMs = end))
            }
        }
        return out.sortedBy { it.startTimeMs }
    }

    private fun parseSurahUthmaniAyahs(raw: String): List<ListeningAyahLine> {
        val data = JSONObject(raw).optJSONObject("data") ?: return emptyList()
        val arr = data.optJSONArray("ayahs") ?: return emptyList()
        val out = ArrayList<ListeningAyahLine>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val num = obj.optInt("numberInSurah", -1)
            val text = obj.optString("text")
            if (num >= 1 && text.isNotEmpty()) {
                out.add(ListeningAyahLine(numberInSurah = num, textUthmani = text))
            }
        }
        return out
    }
}
