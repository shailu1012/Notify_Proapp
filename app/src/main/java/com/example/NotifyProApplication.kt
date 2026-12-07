package com.example

import android.app.Application
import com.example.alarm.ReminderAlarmScheduler
import com.example.alarm.ReminderNotificationHelper
import com.example.data.NotifyProDatabase
import com.example.data.PreferencesRepository
import com.example.data.ReminderRepository
import com.example.voice.JarvisTtsEngine

class NotifyProApplication : Application() {

    lateinit var database: NotifyProDatabase
        private set
    lateinit var reminderRepository: ReminderRepository
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var alarmScheduler: ReminderAlarmScheduler
        private set
    lateinit var ttsEngine: JarvisTtsEngine
        private set

    override fun onCreate() {
        super.onCreate()
        ReminderNotificationHelper.createNotificationChannels(this)
        database = NotifyProDatabase.getInstance(this)
        reminderRepository = ReminderRepository(database.reminderDao())
        preferencesRepository = PreferencesRepository(this)
        alarmScheduler = ReminderAlarmScheduler(this)
        ttsEngine = JarvisTtsEngine(this)
    }
}
