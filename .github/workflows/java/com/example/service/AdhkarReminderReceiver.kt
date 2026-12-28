package com.example.service

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

class AdhkarReminderReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = "noor_adhkar_reminder_channel"
        const val EXTRA_IS_MORNING = "extra_is_morning"
        const val REQUEST_CODE_MORNING = 5101
        const val REQUEST_CODE_EVENING = 5102

        fun schedule(context: Context, isMorning: Boolean, enabled: Boolean) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val reqCode = if (isMorning) REQUEST_CODE_MORNING else REQUEST_CODE_EVENING
            val intent = Intent(context, AdhkarReminderReceiver::class.java).apply {
                putExtra(EXTRA_IS_MORNING, isMorning)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (!enabled) {
                am.cancel(pi)
                return
            }

            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, if (isMorning) 6 else 17)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            runCatching {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val isMorning = intent.getBooleanExtra(EXTRA_IS_MORNING, true)
        ensureChannel(context)

        val openIntent = PendingIntent.getActivity(
            context,
            if (isMorning) REQUEST_CODE_MORNING else REQUEST_CODE_EVENING,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = context.getString(
            if (isMorning) R.string.adhkar_morning_notif_title else R.string.adhkar_evening_notif_title
        )
        val body = context.getString(
            if (isMorning) R.string.adhkar_morning_notif_body else R.string.adhkar_evening_notif_body
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        runCatching {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.notify(if (isMorning) REQUEST_CODE_MORNING else REQUEST_CODE_EVENING, notif)
        }

        // Reschedule for next day
        schedule(context, isMorning = isMorning, enabled = true)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.adhkar_reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.adhkar_reminder_channel_desc)
            }
            nm.createNotificationChannel(channel)
        }
    }
}
