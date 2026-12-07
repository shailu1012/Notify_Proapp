package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.NotifyProApplication
import com.example.data.RepeatMode
import com.example.data.VoiceLanguageMode
import com.example.voice.AlertEventBus
import com.example.voice.SpokenTextFormatter
import com.example.voice.VoiceAnnouncementService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as? NotifyProApplication
        if (app == null) {
            pendingResult.finish()
            return
        }

        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        val fallbackTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Notify Pro" }
        val fallbackMsg = intent.getStringExtra(EXTRA_MESSAGE).orEmpty()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = app.preferencesRepository.getSnapshot()
                when (intent.action) {
                    ACTION_DONE -> {
                        if (reminderId > 0) {
                            app.reminderRepository.markCompleted(reminderId, true)
                            app.alarmScheduler.cancel(reminderId)
                            ReminderNotificationHelper.cancelNotification(context, reminderId)
                            AlertEventBus.dismissBanner()
                        }
                    }

                    ACTION_SNOOZE -> {
                        if (reminderId > 0) {
                            val reminder = app.reminderRepository.getById(reminderId)
                            val title = reminder?.title ?: fallbackTitle
                            val msg = reminder?.spokenMessage ?: fallbackMsg
                            app.alarmScheduler.scheduleSnooze(
                                reminderId = reminderId,
                                title = title,
                                message = msg,
                                snoozeMinutes = prefs.defaultSnoozeMinutes
                            )
                            ReminderNotificationHelper.cancelNotification(context, reminderId)
                            AlertEventBus.dismissBanner()
                        }
                    }

                    ACTION_REPLAY -> {
                        val reminder = if (reminderId > 0) app.reminderRepository.getById(reminderId) else null
                        val title = reminder?.title ?: fallbackTitle
                        val msg = reminder?.spokenMessage ?: fallbackMsg
                        val langMode = reminder?.languageMode ?: VoiceLanguageMode.AUTO.code
                        val usePrefix = reminder?.useJarvisPrefix ?: true
                        val lead = reminder?.leadMinutes ?: 0
                        VoiceAnnouncementService.startSpeaking(
                            context = context,
                            title = title,
                            message = msg,
                            languageMode = langMode,
                            usePrefix = usePrefix,
                            leadMinutes = lead
                        )
                    }

                    else -> {
                        val reminder = if (reminderId > 0) app.reminderRepository.getById(reminderId) else null
                        val title = reminder?.title ?: fallbackTitle
                        val rawMessage = reminder?.spokenMessage ?: fallbackMsg
                        val langMode = reminder?.languageMode ?: VoiceLanguageMode.AUTO.code
                        val usePrefix = reminder?.useJarvisPrefix ?: true
                        val lead = reminder?.leadMinutes ?: 0

                        val formattedText = SpokenTextFormatter.formatAnnouncement(
                            rawMessage = rawMessage.ifBlank { title },
                            prefs = prefs,
                            languageMode = VoiceLanguageMode.fromCode(langMode),
                            useJarvisPrefix = usePrefix,
                            leadMinutes = lead
                        )

                        if (prefs.notificationBannerEnabled) {
                            ReminderNotificationHelper.showReminderBanner(
                                context = context,
                                reminderId = reminderId,
                                title = title,
                                spokenMessage = formattedText,
                                vibrate = prefs.vibrateOnAlert
                            )
                        }

                        AlertEventBus.emitBanner(
                            AlertEventBus.LiveBannerAlert(
                                reminderId = reminderId,
                                title = title,
                                spokenMessage = formattedText
                            )
                        )

                        if (prefs.autoSpeakOnAlarm) {
                            VoiceAnnouncementService.startSpeaking(
                                context = context,
                                title = title,
                                message = rawMessage.ifBlank { title },
                                languageMode = langMode,
                                usePrefix = usePrefix,
                                leadMinutes = lead
                            )
                        }

                        if (reminder != null) {
                            app.reminderRepository.markTriggered(reminder.id, System.currentTimeMillis())
                            val repeat = RepeatMode.fromCode(reminder.repeatMode)
                            val nextTime = ReminderAlarmScheduler.computeNextScheduledTime(
                                reminder.scheduledTimeMillis,
                                repeat
                            )
                            if (nextTime != null) {
                                val updated = reminder.copy(scheduledTimeMillis = nextTime)
                                app.reminderRepository.update(updated)
                                app.alarmScheduler.schedule(updated)
                            } else {
                                app.reminderRepository.markCompleted(reminder.id, true)
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER = "com.example.action.REMINDER_TRIGGER"
        const val ACTION_REPLAY = "com.example.action.REMINDER_REPLAY"
        const val ACTION_SNOOZE = "com.example.action.REMINDER_SNOOZE"
        const val ACTION_DONE = "com.example.action.REMINDER_DONE"

        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
    }
}
