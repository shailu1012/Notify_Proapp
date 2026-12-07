package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.ReminderEntity
import com.example.data.RepeatMode
import java.util.Calendar

class ReminderAlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun schedule(reminder: ReminderEntity) {
        if (!reminder.isEnabled || reminder.isCompleted) {
            cancel(reminder.id)
            return
        }

        val now = System.currentTimeMillis()
        var triggerAt = reminder.effectiveTriggerTimeMillis()
        if (triggerAt <= now) {
            // If lead-time puts trigger in the past but main scheduled time is still in future, trigger at scheduled time
            if (reminder.scheduledTimeMillis > now) {
                triggerAt = reminder.scheduledTimeMillis
            } else {
                return
            }
        }

        val pendingIntent = buildPendingIntent(
            reminderId = reminder.id,
            title = reminder.title,
            message = reminder.spokenMessage
        )

        scheduleAtMillis(triggerAt, pendingIntent)
    }

    fun scheduleSnooze(reminderId: Long, title: String, message: String, snoozeMinutes: Int) {
        val triggerAt = System.currentTimeMillis() + snoozeMinutes.coerceAtLeast(1) * 60_000L
        val pendingIntent = buildPendingIntent(
            reminderId = reminderId,
            title = title,
            message = message
        )
        scheduleAtMillis(triggerAt, pendingIntent)
    }

    private fun scheduleAtMillis(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancel(reminderId: Long) {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_TRIGGER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildPendingIntent(
        reminderId: Long,
        title: String,
        message: String
    ): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_TRIGGER
            putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(ReminderAlarmReceiver.EXTRA_TITLE, title)
            putExtra(ReminderAlarmReceiver.EXTRA_MESSAGE, message)
        }
        return PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        fun computeNextScheduledTime(currentMillis: Long, repeatMode: RepeatMode): Long? {
            if (repeatMode == RepeatMode.ONCE) return null
            val cal = Calendar.getInstance().apply { timeInMillis = currentMillis }
            val now = System.currentTimeMillis()
            do {
                when (repeatMode) {
                    RepeatMode.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
                    RepeatMode.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                    RepeatMode.WEEKDAYS -> {
                        do {
                            cal.add(Calendar.DAY_OF_YEAR, 1)
                            val dow = cal.get(Calendar.DAY_OF_WEEK)
                        } while (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY)
                    }
                    RepeatMode.ONCE -> return null
                }
            } while (cal.timeInMillis <= now)
            return cal.timeInMillis
        }
    }
}
