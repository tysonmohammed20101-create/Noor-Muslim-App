package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.NoorApplication
import com.example.R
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
        }.onFailure {
            postFallbackNotification(
                context = context,
                prayerName = prayerName,
                isPreReminder = isPreReminder
            )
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

    private fun postFallbackNotification(
        context: Context,
        prayerName: String,
        isPreReminder: Boolean
    ) {
        runCatching {
            val prayer = runCatching { PrayerType.valueOf(prayerName) }.getOrDefault(PrayerType.FAJR)
            val nm = context.getSystemService(NotificationManager::class.java) ?: return@runCatching
            val channelId = AdhanPlaybackService.REMINDER_CHANNEL_ID
            val channel = NotificationChannel(
                channelId,
                context.getString(R.string.adhan_reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.adhan_reminder_channel_desc)
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)

            val prayerLabel = context.getString(prayer.labelRes)
            val openIntent = PendingIntent.getActivity(
                context,
                prayer.ordinal,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val title = if (isPreReminder) {
                context.getString(R.string.pre_reminder_title, prayerLabel)
            } else {
                context.getString(R.string.adhan_playing, prayerLabel)
            }
            val body = if (isPreReminder) {
                context.getString(R.string.pre_reminder_body, prayerLabel)
            } else {
                context.getString(R.string.prayer_time_reached, prayerLabel)
            }
            val notif = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification_logo)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(
                    if (isPreReminder) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_ALARM
                )
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(openIntent)
                .build()
            nm.notify(4200 + prayer.ordinal, notif)
        }
    }
}
