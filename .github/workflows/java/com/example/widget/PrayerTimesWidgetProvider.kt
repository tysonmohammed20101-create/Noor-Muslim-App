package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.NoorApplication
import com.example.R
import com.example.domain.model.PrayerType
import com.example.domain.prayer.PrayerTimeEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PrayerTimesWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_UPDATE = "com.example.ACTION_UPDATE_PRAYER_WIDGET"

        fun triggerUpdate(context: Context) {
            val intent = Intent(context, PrayerTimesWidgetProvider::class.java).apply {
                action = ACTION_UPDATE
            }
            context.sendBroadcast(intent)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, PrayerTimesWidgetProvider::class.java)
            )
            onUpdate(context, manager, ids)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? NoorApplication ?: return@launch
                val loc = app.container.settings.snapshotLocation()
                val cfg = app.container.settings.snapshotCalcConfig()
                val langTag = app.container.settings.snapshotAppLanguage()
                val localizedCtx = com.example.domain.model.AppLanguage.localizedContext(context, langTag)
                val widgetLayout = if (com.example.domain.model.AppLanguage.isRtl(langTag)) {
                    R.layout.widget_prayer_times
                } else {
                    R.layout.widget_prayer_times_ltr
                }

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, widgetLayout)
                    val launchIntent = PendingIntent.getActivity(
                        context,
                        0,
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, launchIntent)

                    if (loc != null) {
                        val schedule = PrayerTimeEngine.calculateSchedule(loc, cfg)
                        val next = schedule.nextPrayer
                        views.setTextViewText(R.id.widget_city, loc.cityName)
                        if (next != null) {
                            views.setTextViewText(R.id.widget_next_prayer, localizedCtx.getString(next.type.labelRes))
                            views.setTextViewText(
                                R.id.widget_next_time,
                                PrayerTimeEngine.formatTime(
                                    next.epochMillis,
                                    loc.timeZoneId,
                                    cfg.use24Hour,
                                    cfg.useEasternDigits
                                )
                            )
                        }
                        views.setTextViewText(
                            R.id.widget_hijri_date,
                            PrayerTimeEngine.formatHijriArabicDate(
                                schedule.hijriDay,
                                schedule.hijriMonthName,
                                schedule.hijriYear,
                                cfg.useEasternDigits
                            )
                        )
                        fun bind(type: PrayerType, viewId: Int) {
                            val t = schedule.prayers.firstOrNull { it.type == type }?.epochMillis
                            views.setTextViewText(
                                viewId,
                                if (t != null) PrayerTimeEngine.formatTime(
                                    t,
                                    loc.timeZoneId,
                                    cfg.use24Hour,
                                    cfg.useEasternDigits,
                                    compactNoSuffix = true
                                ) else "--:--"
                            )
                        }
                        bind(PrayerType.FAJR, R.id.widget_fajr)
                        bind(PrayerType.DHUHR, R.id.widget_dhuhr)
                        bind(PrayerType.ASR, R.id.widget_asr)
                        bind(PrayerType.MAGHRIB, R.id.widget_maghrib)
                        bind(PrayerType.ISHA, R.id.widget_isha)
                    } else {
                        views.setTextViewText(R.id.widget_city, localizedCtx.getString(R.string.app_name))
                        views.setTextViewText(R.id.widget_next_prayer, localizedCtx.getString(R.string.location_not_set))
                        views.setTextViewText(R.id.widget_next_time, "--:--")
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
