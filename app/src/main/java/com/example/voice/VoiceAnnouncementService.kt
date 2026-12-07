package com.example.voice

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.NotifyProApplication
import com.example.R
import com.example.alarm.ReminderNotificationHelper
import com.example.data.VoiceLanguageMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class VoiceAnnouncementService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timeoutJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            (application as? NotifyProApplication)?.ttsEngine?.stop()
            stopSelf()
            return START_NOT_STICKY
        }

        val title = intent?.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Notify Pro" }
        val message = intent?.getStringExtra(EXTRA_MESSAGE).orEmpty()
        val languageCode = intent?.getStringExtra(EXTRA_LANGUAGE_MODE) ?: VoiceLanguageMode.AUTO.code
        val usePrefix = intent?.getBooleanExtra(EXTRA_USE_PREFIX, true) ?: true
        val leadMinutes = intent?.getIntExtra(EXTRA_LEAD_MINUTES, 0) ?: 0

        ReminderNotificationHelper.createNotificationChannels(this)
        val notification = buildForegroundNotification(title, message)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                ReminderNotificationHelper.SPEECH_SERVICE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(ReminderNotificationHelper.SPEECH_SERVICE_NOTIFICATION_ID, notification)
        }

        if (message.isBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }

        val app = application as NotifyProApplication
        timeoutJob?.cancel()
        timeoutJob = serviceScope.launch {
            val prefs = app.preferencesRepository.getSnapshot()
            // Wait briefly for TTS engine initialization if cold-started from alarm broadcast
            var waited = 0
            while (!app.ttsEngine.isReady.value && waited < 3500) {
                delay(150L)
                waited += 150
            }

            if (app.ttsEngine.isReady.value) {
                app.ttsEngine.speak(
                    text = message,
                    prefs = prefs,
                    languageModeOverride = VoiceLanguageMode.fromCode(languageCode),
                    usePrefix = usePrefix,
                    leadMinutes = leadMinutes,
                    onComplete = {
                        serviceScope.launch {
                            delay(400L)
                            stopSelf()
                        }
                    }
                )
            } else {
                stopSelf()
            }

            // Battery safety timeout: never keep foreground service alive beyond 35 seconds
            delay(35_000L)
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun buildForegroundNotification(title: String, message: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val contentIntent = PendingIntent.getActivity(
            this,
            9002,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, VoiceAnnouncementService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            9003,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, ReminderNotificationHelper.CHANNEL_SPEECH_SERVICE)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Notify Pro • $title")
            .setContentText(message)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .addAction(
                android.R.drawable.ic_media_pause,
                getString(R.string.action_stop),
                stopPending
            )
            .build()
    }

    override fun onDestroy() {
        timeoutJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SPEAK = "com.example.action.SPEAK_ANNOUNCEMENT"
        const val ACTION_STOP = "com.example.action.STOP_ANNOUNCEMENT"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_LANGUAGE_MODE = "extra_language_mode"
        const val EXTRA_USE_PREFIX = "extra_use_prefix"
        const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"

        fun startSpeaking(
            context: Context,
            title: String,
            message: String,
            languageMode: String = VoiceLanguageMode.AUTO.code,
            usePrefix: Boolean = true,
            leadMinutes: Int = 0
        ) {
            val intent = Intent(context, VoiceAnnouncementService::class.java).apply {
                action = ACTION_SPEAK
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_MESSAGE, message)
                putExtra(EXTRA_LANGUAGE_MODE, languageMode)
                putExtra(EXTRA_USE_PREFIX, usePrefix)
                putExtra(EXTRA_LEAD_MINUTES, leadMinutes)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }
    }
}
