package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.NoorApplication
import com.example.domain.model.AdhanMode
import com.example.domain.model.PrayerType
import com.example.widget.PrayerTimesWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AdhanAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_TYPE) ?: PrayerType.FAJR.name
        val modeName = intent.getStringExtra(AlarmScheduler.EXTRA_ADHAN_MODE) ?: AdhanMode.FULL_ADHAN.name
        val isPreReminder = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_PRE_REMINDER, false)
        val isTest = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_TEST, false)
        val prayerTimeMillis = intent.getLongExtra(AlarmScheduler.EXTRA_PRAYER_TIME_MILLIS, System.currentTimeMillis())
        val reminderMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_REMINDER_MINUTES, 0)

        val serviceIntent = Intent(context, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_START
            putExtra(AlarmScheduler.EXTRA_PRAYER_TYPE, prayerName)
            putExtra(AlarmScheduler.EXTRA_ADHAN_MODE, modeName)
            putExtra(AlarmScheduler.EXTRA_IS_PRE_REMINDER, isPreReminder)
            putExtra(AlarmScheduler.EXTRA_IS_TEST, isTest)
            putExtra(AlarmScheduler.EXTRA_PRAYER_TIME_MILLIS, prayerTimeMillis)
            putExtra(AlarmScheduler.EXTRA_REMINDER_MINUTES, reminderMinutes)
        }

        runCatching {
            ContextCompat.startForegroundService(context, serviceIntent)
        }

        if (!isTest) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as NoorApplication
                    val loc = app.container.settings.snapshotLocation()
                    if (loc != null) {
                        AlarmScheduler.scheduleAll(
                            context,
                            loc,
                            app.container.settings.snapshotCalcConfig(),
                            app.container.settings.snapshotAdhanSettings()
                        )
                    }
                    PrayerTimesWidgetProvider.triggerUpdate(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
