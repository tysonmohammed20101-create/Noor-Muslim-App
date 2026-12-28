package com.example.data.remote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class HadeethCategory(
    val id: String,
    val title: String,
    val count: Int
)

data class HadeethSummary(
    val id: String,
    val title: String
)

data class HadeethPage(
    val items: List<HadeethSummary>,
    val currentPage: Int,
    val lastPage: Int,
    val fromCache: Boolean
)

data class HadeethDetail(
    val id: String,
    val title: String,
    val hadeeth: String,
    val attribution: String,
    val grade: String,
    val explanation: String,
    val hints: List<String>,
    val reference: String
)

/**
 * Fetches verbatim Prophetic Hadiths from HadeethEnc API v1 (hadeethenc.com)
 * and caches categories, lists, details, and favorites locally for offline access.
 * Zero hardcoded or generated hadiths.
 */
class HadeethEncRepository(
    private val context: Context,
    private val httpClient: OkHttpClient
) {
    private val cacheDir: File by lazy {
        File(context.filesDir, "hadeeth_cache").apply { mkdirs() }
    }
    private val favoritesFile: File by lazy { File(cacheDir, "favorites.json") }

    companion object {
        private const val BASE = "https://hadeethenc.com/api/v1"
    }

    suspend fun getCategories(forceRefresh: Boolean = false): Result<Pair<List<HadeethCategory>, Boolean>> =
        withContext(Dispatchers.IO) {
            val cacheFile = File(cacheDir, "categories_ar.json")
            val readCache: () -> List<HadeethCategory>? = {
                if (cacheFile.exists() && cacheFile.length() > 10L) {
                    runCatching { parseCategories(cacheFile.readText(Charsets.UTF_8)) }.getOrNull()
                } else null
            }

            if (!forceRefresh) {
                readCache()?.takeIf { it.isNotEmpty() }?.let {
                    return@withContext Result.success(it to true)
                }
            }

            runCatching {
                val raw = fetchUtf8("$BASE/categories/roots/?language=ar")
                val list = parseCategories(raw)
                if (list.isEmpty()) error("Empty categories")
                cacheFile.writeText(raw, Charsets.UTF_8)
                list to false
            }.recoverCatching { err ->
                readCache()?.takeIf { it.isNotEmpty() }?.let { return@recoverCatching it to true }
                throw err
            }
        }

    suspend fun getHadithsByCategory(
        categoryId: String,
        page: Int = 1,
        perPage: Int = 20
    ): Result<HadeethPage> = withContext(Dispatchers.IO) {
        val cacheFile = File(cacheDir, "cat_${categoryId}_p$page.json")
        val readCache: () -> HadeethPage? = {
            if (cacheFile.exists() && cacheFile.length() > 10L) {
                runCatching { parseHadeethPage(cacheFile.readText(Charsets.UTF_8), true) }.getOrNull()
            } else null
        }

        runCatching {
            val raw = fetchUtf8("$BASE/hadeeths/list/?language=ar&category_id=$categoryId&page=$page&per_page=$perPage")
            cacheFile.writeText(raw, Charsets.UTF_8)
            parseHadeethPage(raw, false)
        }.recoverCatching { err ->
            readCache()?.let { return@recoverCatching it }
            throw err
        }
    }

    suspend fun getHadithDetail(id: String): Result<Pair<HadeethDetail, Boolean>> =
        withContext(Dispatchers.IO) {
            val cacheFile = File(cacheDir, "one_$id.json")
            val readCache: () -> HadeethDetail? = {
                if (cacheFile.exists() && cacheFile.length() > 10L) {
                    runCatching { parseDetail(cacheFile.readText(Charsets.UTF_8)) }.getOrNull()
                } else null
            }

            readCache()?.let { return@withContext Result.success(it to true) }

            runCatching {
                val raw = fetchUtf8("$BASE/hadeeths/one/?language=ar&id=$id")
                val detail = parseDetail(raw)
                cacheFile.writeText(raw, Charsets.UTF_8)
                detail to false
            }
        }

    suspend fun searchCachedTitles(query: String): List<HadeethSummary> = withContext(Dispatchers.IO) {
        val q = normalizeArabic(query.trim())
        if (q.length < 2) return@withContext emptyList()
        val seen = LinkedHashMap<String, HadeethSummary>()
        cacheDir.listFiles { f -> f.name.startsWith("cat_") && f.name.endsWith(".json") }
            ?.forEach { file ->
                runCatching {
                    val page = parseHadeethPage(file.readText(Charsets.UTF_8), true)
                    page.items.forEach { item ->
                        if (normalizeArabic(item.title).contains(q)) {
                            seen[item.id] = item
                        }
                    }
                }
            }
        seen.values.toList().take(80)
    }

    suspend fun loadFavorites(): List<HadeethDetail> = withContext(Dispatchers.IO) {
        if (!favoritesFile.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(favoritesFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(parseDetailObject(obj))
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun toggleFavorite(detail: HadeethDetail): List<HadeethDetail> = withContext(Dispatchers.IO) {
        val current = loadFavorites().toMutableList()
        val idx = current.indexOfFirst { it.id == detail.id }
        if (idx >= 0) {
            current.removeAt(idx)
        } else {
            current.add(0, detail)
        }
        val arr = JSONArray()
        current.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("title", d.title)
                    put("hadeeth", d.hadeeth)
                    put("attribution", d.attribution)
                    put("grade", d.grade)
                    put("explanation", d.explanation)
                    put("hints", JSONArray(d.hints))
                    put("reference", d.reference)
                }
            )
        }
        favoritesFile.writeText(arr.toString(), Charsets.UTF_8)
        current
    }

    private fun fetchUtf8(url: String): String {
        val req = Request.Builder().url(url).build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return resp.body?.string().orEmpty().trimStart('\uFEFF')
        }
    }

    private fun parseCategories(raw: String): List<HadeethCategory> {
        val arr = JSONArray(raw.trimStart('\uFEFF'))
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val title = obj.optString("title").trim()
                val count = obj.optString("hadeeths_count").toIntOrNull() ?: obj.optInt("hadeeths_count", 0)
                if (id.isNotEmpty() && title.isNotEmpty()) {
                    add(HadeethCategory(id = id, title = title, count = count))
                }
            }
        }
    }

    private fun parseHadeethPage(raw: String, fromCache: Boolean): HadeethPage {
        val root = JSONObject(raw.trimStart('\uFEFF'))
        val data = root.optJSONArray("data") ?: JSONArray()
        val items = buildList {
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val title = obj.optString("title").trim()
                if (id.isNotEmpty() && title.isNotEmpty()) {
                    add(HadeethSummary(id = id, title = title))
                }
            }
        }
        val meta = root.optJSONObject("meta")
        val current = meta?.optString("current_page")?.toIntOrNull() ?: meta?.optInt("current_page", 1) ?: 1
        val last = meta?.optInt("last_page", 1) ?: 1
        return HadeethPage(items = items, currentPage = current, lastPage = last, fromCache = fromCache)
    }

    private fun parseDetail(raw: String): HadeethDetail = parseDetailObject(JSONObject(raw.trimStart('\uFEFF')))

    private fun parseDetailObject(obj: JSONObject): HadeethDetail {
        val hintsArr = obj.optJSONArray("hints")
        val hints = buildList {
            if (hintsArr != null) {
                for (i in 0 until hintsArr.length()) {
                    val s = hintsArr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }
        return HadeethDetail(
            id = obj.optString("id"),
            title = obj.optString("title").trim(),
            hadeeth = obj.optString("hadeeth").trim(),
            attribution = obj.optString("attribution").trim(),
            grade = obj.optString("grade").trim(),
            explanation = obj.optString("explanation").trim(),
            hints = hints,
            reference = obj.optString("reference").trim()
        )
    }

    private fun normalizeArabic(s: String): String = s
        .replace(Regex("[\u0610-\u061A\u064B-\u065F\u0670]"), "")
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')
}
