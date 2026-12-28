package com.example.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.domain.model.AdhanMode
import com.example.domain.model.AdhanSettings
import com.example.domain.model.CalculationConfig
import com.example.domain.model.PrayerType
import com.example.domain.model.SavedLocation
import com.example.domain.prayer.PrayerTimeEngine

data class ScheduledAlarmSpec(
    val requestCode: Int,
    val prayerType: PrayerType,
    val triggerAtMillis: Long,
    val mode: AdhanMode,
    val isPreReminder: Boolean = false,
    val isTest: Boolean = false,
    val prayerTimeMillis: Long = triggerAtMillis,
    val reminderMinutes: Int = 0
)

object AlarmScheduler {
    const val EXTRA_PRAYER_TYPE = "extra_prayer_type"
    const val EXTRA_ADHAN_MODE = "extra_adhan_mode"
    const val EXTRA_IS_PRE_REMINDER = "extra_is_pre_reminder"
    const val EXTRA_IS_TEST = "extra_is_test"
    const val EXTRA_PRAYER_TIME_MILLIS = "extra_prayer_time_millis"
    const val EXTRA_REMINDER_MINUTES = "extra_reminder_minutes"
    const val TEST_ALARM_REQUEST_CODE = 9999

    /**
     * Pure planner function so alarm scheduling logic is cleanly unit-testable.
     */
    fun computeAlarmSpecs(
        location: SavedLocation,
        calcConfig: CalculationConfig,
        adhanSettings: AdhanSettings,
        nowMillis: Long
    ): List<ScheduledAlarmSpec> {
        val schedule = PrayerTimeEngine.calculateSchedule(location, calcConfig, nowMillis)
        val specs = mutableListOf<ScheduledAlarmSpec>()
        val tomorrowMillis = nowMillis + 24 * 60 * 60 * 1000L
        val tomorrowSchedule = PrayerTimeEngine.calculateSchedule(location, calcConfig, tomorrowMillis)

        PrayerType.entries.filter { it.supportsAdhan }.forEach { type ->
            val mode = adhanSettings.modes[type] ?: AdhanMode.FULL_ADHAN
            if (mode == AdhanMode.OFF) return@forEach

            val todayMoment = schedule.prayers.firstOrNull { it.type == type }
            val triggerMoment = if (todayMoment != null && todayMoment.epochMillis > nowMillis + 5_000L) {
                todayMoment
            } else {
                tomorrowSchedule.prayers.firstOrNull { it.type == type }
            } ?: return@forEach

            specs.add(
                ScheduledAlarmSpec(
                    requestCode = 1000 + type.ordinal,
                    prayerType = type,
                    triggerAtMillis = triggerMoment.epochMillis,
                    mode = mode,
                    prayerTimeMillis = triggerMoment.epochMillis,
                    reminderMinutes = 0
                )
            )

            if (adhanSettings.prePrayerReminderMinutes > 0) {
                val reminderTrigger = triggerMoment.epochMillis - (adhanSettings.prePrayerReminderMinutes * 60_000L)
                if (reminderTrigger > nowMillis + 5_000L) {
                    specs.add(
                        ScheduledAlarmSpec(
                            requestCode = 2000 + type.ordinal,
                            prayerType = type,
                            triggerAtMillis = reminderTrigger,
                            mode = AdhanMode.SILENT,
                            isPreReminder = true,
                            prayerTimeMillis = triggerMoment.epochMillis,
                            reminderMinutes = adhanSettings.prePrayerReminderMinutes
                        )
                    )
                }
            }
        }
        return specs
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAll(
        context: Context,
        location: SavedLocation,
        calcConfig: CalculationConfig,
        adhanSettings: AdhanSettings
    ) {
        cancelAll(context)
        val specs = computeAlarmSpecs(
            location = location,
            calcConfig = calcConfig,
            adhanSettings = adhanSettings,
            nowMillis = System.currentTimeMillis()
        )
        specs.forEach { spec ->
            scheduleSingleAlarm(context, spec)
        }
    }

    fun scheduleTestAdhanInOneMinute(context: Context): Long {
        val triggerAt = System.currentTimeMillis() + 60_000L
        val spec = ScheduledAlarmSpec(
            requestCode = TEST_ALARM_REQUEST_CODE,
            prayerType = PrayerType.DHUHR,
            triggerAtMillis = triggerAt,
            mode = AdhanMode.FULL_ADHAN,
            isTest = true
        )
        scheduleSingleAlarm(context, spec)
        return triggerAt
    }

    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        PrayerType.entries.forEach { type ->
            listOf(1000 + type.ordinal, 2000 + type.ordinal).forEach { code ->
                val intent = Intent(context, AdhanAlarmReceiver::class.java)
                val pi = PendingIntent.getBroadcast(
                    context,
                    code,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) {
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
            }
        }
    }

    private fun scheduleSingleAlarm(context: Context, spec: ScheduledAlarmSpec) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
            putExtra(EXTRA_PRAYER_TYPE, spec.prayerType.name)
            putExtra(EXTRA_ADHAN_MODE, spec.mode.name)
            putExtra(EXTRA_IS_PRE_REMINDER, spec.isPreReminder)
            putExtra(EXTRA_IS_TEST, spec.isTest)
            putExtra(EXTRA_PRAYER_TIME_MILLIS, spec.prayerTimeMillis)
            putExtra(EXTRA_REMINDER_MINUTES, spec.reminderMinutes)
        }
        val operation = PendingIntent.getBroadcast(
            context,
            spec.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            spec.requestCode + 500,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canScheduleExactAlarms(context)) {
            runCatching {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(spec.triggerAtMillis, showIntent),
                    operation
                )
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, spec.triggerAtMillis, operation)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, spec.triggerAtMillis, operation)
        }
    }
}
