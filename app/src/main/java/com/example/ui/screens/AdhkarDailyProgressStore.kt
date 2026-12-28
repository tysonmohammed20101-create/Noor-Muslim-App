package com.example.ui.screens

import android.content.Context
import org.json.JSONObject
import java.util.Calendar

internal data class AdhkarSessionProgress(
    val index: Int = 0,
    val finished: Boolean = false,
    val counts: Map<String, Int> = emptyMap()
)

/**
 * Lightweight same-day persistence for single-dhikr reading progress (position, completion, counts).
 * Automatically clears previous days' entries when the local calendar date changes.
 */
internal class AdhkarDailyProgressStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "adhkar_daily_progress"
        private const val KEY_DATE = "progress_date"

        fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)
            return "%04d-%02d-%02d".format(java.util.Locale.US, y, m, d)
        }
    }

    private fun ensureCurrentDay(today: String) {
        val savedDate = prefs.getString(KEY_DATE, null)
        if (savedDate != today) {
            prefs.edit().clear().putString(KEY_DATE, today).apply()
        }
    }

    fun load(sessionKey: String, nowMillis: Long = System.currentTimeMillis()): AdhkarSessionProgress {
        val today = todayDateKey(nowMillis)
        ensureCurrentDay(today)
        val raw = prefs.getString(sessionKey, null) ?: return AdhkarSessionProgress()
        return runCatching {
            val obj = JSONObject(raw)
            val idx = obj.optInt("index", 0).coerceAtLeast(0)
            val finished = obj.optBoolean("finished", false)
            val countsObj = obj.optJSONObject("counts")
            val map = buildMap {
                if (countsObj != null) {
                    val keys = countsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = countsObj.optInt(k, 0)
                        if (v > 0) put(k, v)
                    }
                }
            }
            AdhkarSessionProgress(index = idx, finished = finished, counts = map)
        }.getOrDefault(AdhkarSessionProgress())
    }

    fun save(
        sessionKey: String,
        index: Int,
        finished: Boolean,
        counts: Map<String, Int>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val today = todayDateKey(nowMillis)
        ensureCurrentDay(today)
        val countsObj = JSONObject()
        counts.forEach { (k, v) ->
            if (v > 0) countsObj.put(k, v)
        }
        val payload = JSONObject()
            .put("index", index.coerceAtLeast(0))
            .put("finished", finished)
            .put("counts", countsObj)
        prefs.edit()
            .putString(KEY_DATE, today)
            .putString(sessionKey, payload.toString())
            .apply()
    }

    fun clear(sessionKey: String, nowMillis: Long = System.currentTimeMillis()) {
        val today = todayDateKey(nowMillis)
        ensureCurrentDay(today)
        prefs.edit()
            .putString(KEY_DATE, today)
            .remove(sessionKey)
            .apply()
    }
}
