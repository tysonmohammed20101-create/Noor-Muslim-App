package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.NoorApplication
import com.example.widget.PrayerTimesWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PrayerRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? NoorApplication ?: return@launch
                val loc = app.container.settings.snapshotLocation() ?: return@launch
                AlarmScheduler.scheduleAll(
                    context = context,
                    location = loc,
                    calcConfig = app.container.settings.snapshotCalcConfig(),
                    adhanSettings = app.container.settings.snapshotAdhanSettings()
                )
                PrayerTimesWidgetProvider.triggerUpdate(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
