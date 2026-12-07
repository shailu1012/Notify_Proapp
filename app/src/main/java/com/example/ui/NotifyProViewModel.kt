package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NotifyProApplication
import com.example.alarm.ReminderNotificationHelper
import com.example.data.AppUiLanguage
import com.example.data.ReminderEntity
import com.example.data.RepeatMode
import com.example.data.ThemePreference
import com.example.data.UserPreferences
import com.example.data.VoiceGender
import com.example.data.VoiceLanguageMode
import com.example.data.VoiceStyleProfile
import com.example.voice.AlertEventBus
import com.example.voice.InstalledVoiceInfo
import com.example.voice.ParsedVoiceCommand
import com.example.voice.SpokenTextFormatter
import com.example.voice.VoiceCommandParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReminderFilter { ALL, TODAY, ACTIVE, COMPLETED }

data class NotifyProUiState(
    val reminders: List<ReminderEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val selectedFilter: ReminderFilter = ReminderFilter.ALL,
    val isTtsReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val marathiAvailable: Boolean = false,
    val availableVoices: List<InstalledVoiceInfo> = emptyList(),
    val activeBanner: AlertEventBus.LiveBannerAlert? = null,
    val lastCommandFeedback: String? = null
) {
    val filteredReminders: List<ReminderEntity>
        get() {
            val todayStart = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val todayEnd = todayStart + 86_400_000L

            return when (selectedFilter) {
                ReminderFilter.ALL -> reminders
                ReminderFilter.TODAY -> reminders.filter {
                    it.scheduledTimeMillis in todayStart until todayEnd
                }
                ReminderFilter.ACTIVE -> reminders.filter { it.isEnabled && !it.isCompleted }
                ReminderFilter.COMPLETED -> reminders.filter { it.isCompleted }
            }
        }

    val nextUpcomingReminder: ReminderEntity?
        get() {
            val now = System.currentTimeMillis()
            return reminders
                .filter { it.isEnabled && !it.isCompleted && it.scheduledTimeMillis >= now - 60_000L }
                .minByOrNull { it.effectiveTriggerTimeMillis() }
        }
}

class NotifyProViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NotifyProApplication
    private val reminderRepo = app.reminderRepository
    private val prefsRepo = app.preferencesRepository
    private val alarmScheduler = app.alarmScheduler
    private val ttsEngine = app.ttsEngine

    private val selectedFilter = MutableStateFlow(ReminderFilter.ALL)
    private val lastCommandFeedback = MutableStateFlow<String?>(null)

    private val baseState = combine(
        reminderRepo.reminders,
        prefsRepo.preferencesFlow,
        selectedFilter,
        AlertEventBus.activeBanner,
        lastCommandFeedback
    ) { reminders, prefs, filter, banner, feedback ->
        NotifyProUiState(
            reminders = reminders,
            preferences = prefs,
            selectedFilter = filter,
            activeBanner = banner,
            lastCommandFeedback = feedback
        )
    }

    private val ttsState = combine(
        ttsEngine.isReady,
        ttsEngine.isSpeaking,
        ttsEngine.marathiAvailable,
        ttsEngine.availableVoices
    ) { ready, speaking, mrReady, voices ->
        TtsSnapshot(ready, speaking, mrReady, voices)
    }

    val uiState: StateFlow<NotifyProUiState> = combine(baseState, ttsState) { base, tts ->
        base.copy(
            isTtsReady = tts.ready,
            isSpeaking = tts.speaking,
            marathiAvailable = tts.mrReady,
            availableVoices = tts.voices
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = NotifyProUiState()
    )

    private data class TtsSnapshot(
        val ready: Boolean,
        val speaking: Boolean,
        val mrReady: Boolean,
        val voices: List<InstalledVoiceInfo>
    )

    fun setFilter(filter: ReminderFilter) {
        selectedFilter.value = filter
    }

    fun clearFeedback() {
        lastCommandFeedback.value = null
    }

    fun saveReminder(
        existingId: Long = 0L,
        title: String,
        spokenMessage: String,
        scheduledTimeMillis: Long,
        leadMinutes: Int,
        repeatMode: RepeatMode,
        languageMode: VoiceLanguageMode,
        useJarvisPrefix: Boolean
    ) {
        viewModelScope.launch {
            val entity = ReminderEntity(
                id = existingId,
                title = title.trim().ifBlank { spokenMessage.trim().take(36) },
                spokenMessage = spokenMessage.trim().ifBlank { title.trim() },
                scheduledTimeMillis = scheduledTimeMillis,
                leadMinutes = leadMinutes,
                repeatMode = repeatMode.code,
                languageMode = languageMode.code,
                useJarvisPrefix = useJarvisPrefix,
                isEnabled = true,
                isCompleted = false
            )
            val savedId = reminderRepo.save(entity)
            val persisted = entity.copy(id = if (existingId > 0L) existingId else savedId)
            alarmScheduler.schedule(persisted)
        }
    }

    fun createExampleReminder(marathi: Boolean) {
        val scheduled = System.currentTimeMillis() + 15 * 60_000L
        if (marathi) {
            saveReminder(
                title = "महत्त्वाची मीटिंग",
                spokenMessage = "सर, नमस्कार आपले कोणते reminder सेट करायचे आहे का?",
                scheduledTimeMillis = scheduled,
                leadMinutes = 10,
                repeatMode = RepeatMode.ONCE,
                languageMode = VoiceLanguageMode.MARATHI,
                useJarvisPrefix = true
            )
        } else {
            saveReminder(
                title = "Evening Medicine Briefing",
                spokenMessage = "Sir, please remember to take your evening vitamins and drink a glass of water.",
                scheduledTimeMillis = scheduled,
                leadMinutes = 5,
                repeatMode = RepeatMode.DAILY,
                languageMode = VoiceLanguageMode.ENGLISH,
                useJarvisPrefix = true
            )
        }
    }

    fun toggleReminderEnabled(reminder: ReminderEntity, enabled: Boolean) {
        viewModelScope.launch {
            val updated = reminder.copy(
                isEnabled = enabled,
                isCompleted = if (enabled) false else reminder.isCompleted
            )
            reminderRepo.update(updated)
            if (enabled) {
                alarmScheduler.schedule(updated)
            } else {
                alarmScheduler.cancel(updated.id)
            }
        }
    }

    fun markReminderDone(reminderId: Long) {
        viewModelScope.launch {
            reminderRepo.markCompleted(reminderId, true)
            alarmScheduler.cancel(reminderId)
            ReminderNotificationHelper.cancelNotification(app, reminderId)
            AlertEventBus.dismissBanner()
        }
    }

    fun snoozeReminder(reminderId: Long, title: String, message: String) {
        val snoozeMins = uiState.value.preferences.defaultSnoozeMinutes
        alarmScheduler.scheduleSnooze(reminderId, title, message, snoozeMins)
        ReminderNotificationHelper.cancelNotification(app, reminderId)
        AlertEventBus.dismissBanner()
        val isMr = uiState.value.preferences.appUiLanguage == AppUiLanguage.MARATHI
        lastCommandFeedback.value = if (isMr) {
            "$snoozeMins मिनिटांसाठी स्नूझ केले."
        } else {
            "Snoozed for $snoozeMins minutes."
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            alarmScheduler.cancel(reminder.id)
            ReminderNotificationHelper.cancelNotification(app, reminder.id)
            reminderRepo.delete(reminder)
        }
    }

    fun clearCompletedReminders() {
        viewModelScope.launch {
            reminderRepo.clearCompleted()
        }
    }

    fun speakReminderNow(reminder: ReminderEntity) {
        val prefs = uiState.value.preferences
        ttsEngine.speak(
            text = reminder.spokenMessage.ifBlank { reminder.title },
            prefs = prefs,
            languageModeOverride = VoiceLanguageMode.fromCode(reminder.languageMode),
            usePrefix = reminder.useJarvisPrefix,
            leadMinutes = reminder.leadMinutes
        )
    }

    fun speakCustomText(
        text: String,
        languageModeOverride: VoiceLanguageMode? = null,
        voiceNameOverride: String? = null,
        genderOverride: VoiceGender? = null,
        usePrefix: Boolean = true,
        leadMinutes: Int = 0
    ) {
        ttsEngine.speak(
            text = text,
            prefs = uiState.value.preferences,
            languageModeOverride = languageModeOverride,
            voiceNameOverride = voiceNameOverride,
            genderOverride = genderOverride,
            usePrefix = usePrefix,
            leadMinutes = leadMinutes
        )
    }

    fun playJarvisToneTest() {
        ttsEngine.playJarvisToneOnly()
    }

    fun stopSpeaking() {
        ttsEngine.stop()
    }

    fun speakBriefing() {
        val state = uiState.value
        val prefs = state.preferences
        val isMr = prefs.appUiLanguage == AppUiLanguage.MARATHI
        val active = state.reminders.filter { it.isEnabled && !it.isCompleted }.take(3)

        if (active.isEmpty()) {
            val emptyMsg = if (isMr) {
                "सर, नमस्कार आपले कोणते reminder सेट करायचे आहे का?"
            } else {
                "Sir, hello. Would you like to set any reminder right now?"
            }
            speakCustomText(emptyMsg, usePrefix = false)
            return
        }

        val timeFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val summary = buildString {
            if (isMr) {
                append("तुमचे ${active.size} आगामी रिमाइंडर आहेत. ")
                active.forEachIndexed { idx, r ->
                    append("${idx + 1}: ${timeFmt.format(Date(r.scheduledTimeMillis))} ला, ")
                    append(r.spokenMessage.ifBlank { r.title })
                    append(". ")
                }
            } else {
                append("You have ${active.size} upcoming reminders. ")
                active.forEachIndexed { idx, r ->
                    append("Number ${idx + 1}, at ${timeFmt.format(Date(r.scheduledTimeMillis))}, ")
                    append(r.spokenMessage.ifBlank { r.title })
                    append(". ")
                }
            }
        }
        speakCustomText(summary, usePrefix = true)
    }

    fun triggerTestBannerAndSpeech(title: String, message: String) {
        val prefs = uiState.value.preferences
        val formatted = SpokenTextFormatter.formatAnnouncement(
            rawMessage = message,
            prefs = prefs,
            languageMode = prefs.voiceLanguageMode,
            useJarvisPrefix = true
        )
        ReminderNotificationHelper.showReminderBanner(
            context = app,
            reminderId = 8888L,
            title = title.ifBlank { "Notify Pro • JARVIS" },
            spokenMessage = formatted,
            vibrate = prefs.vibrateOnAlert
        )
        AlertEventBus.emitBanner(
            AlertEventBus.LiveBannerAlert(
                reminderId = 8888L,
                title = title.ifBlank { "Notify Pro • JARVIS" },
                spokenMessage = formatted
            )
        )
        speakCustomText(message, usePrefix = true)
    }

    fun dismissLiveBanner() {
        AlertEventBus.dismissBanner()
    }

    fun executeVoiceCommand(rawText: String): String {
        val prefs = uiState.value.preferences
        val isMr = prefs.appUiLanguage == AppUiLanguage.MARATHI
        val parsed = VoiceCommandParser.parse(rawText, defaultLeadMinutes = 0)

        val feedback = when (parsed) {
            is ParsedVoiceCommand.CreateReminder -> {
                saveReminder(
                    title = parsed.title,
                    spokenMessage = parsed.spokenMessage,
                    scheduledTimeMillis = parsed.scheduledTimeMillis,
                    leadMinutes = parsed.leadMinutes,
                    repeatMode = RepeatMode.ONCE,
                    languageMode = VoiceLanguageMode.AUTO,
                    useJarvisPrefix = true
                )
                val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault())
                    .format(Date(parsed.scheduledTimeMillis))
                val msg = if (isMr) {
                    "रिमाइंडर $timeStr साठी सेव्ह केला: ${parsed.spokenMessage}"
                } else {
                    "Reminder saved for $timeStr: ${parsed.spokenMessage}"
                }
                speakCustomText(msg, usePrefix = true)
                msg
            }

            ParsedVoiceCommand.ReadUpcomingReminders -> {
                speakBriefing()
                if (isMr) "तुमचे आगामी रिमाइंडर वाचत आहे." else "Reading your upcoming reminders."
            }

            is ParsedVoiceCommand.ChangeTheme -> {
                setTheme(parsed.theme)
                val msg = if (isMr) {
                    "थीम बदलली आहे."
                } else {
                    "Theme updated to ${parsed.theme.name.lowercase()} mode."
                }
                speakCustomText(msg, usePrefix = true)
                msg
            }

            ParsedVoiceCommand.TestJarvisVoice -> {
                val msg = if (isMr) {
                    "जर्विस ऑफलाईन व्हॉईस सिस्टीम पूर्णपणे कार्यरत आहे. आज मी तुमची कशी मदत करू?"
                } else {
                    "JARVIS offline voice system is online and fully operational."
                }
                speakCustomText(msg, usePrefix = true)
                msg
            }

            is ParsedVoiceCommand.Unrecognized -> {
                val msg = if (isMr) {
                    "कमांड समजली नाही. उदा. '10 मिनिटांनी मीटिंगची आठवण कर' किंवा 'माझे रिमाइंडर वाच' असे बोला."
                } else {
                    "Command not recognized. Try 'Remind me in 10 minutes to call mom' or 'Read my reminders'."
                }
                msg
            }
        }
        lastCommandFeedback.value = feedback
        return feedback
    }

    // Preference setters
    fun setTheme(theme: ThemePreference) = viewModelScope.launch { prefsRepo.setTheme(theme) }
    fun cycleDarkBatteryMode() {
        val next = when (uiState.value.preferences.themePreference) {
            ThemePreference.DARK -> ThemePreference.AMOLED
            ThemePreference.AMOLED -> ThemePreference.LIGHT
            ThemePreference.LIGHT, ThemePreference.SYSTEM -> ThemePreference.DARK
        }
        setTheme(next)
    }

    fun toggleUiLanguage() {
        val next = if (uiState.value.preferences.appUiLanguage == AppUiLanguage.MARATHI) {
            AppUiLanguage.ENGLISH
        } else {
            AppUiLanguage.MARATHI
        }
        setAppUiLanguage(next)
    }

    fun setAppUiLanguage(lang: AppUiLanguage) = viewModelScope.launch { prefsRepo.setAppUiLanguage(lang) }
    fun setVoiceProfile(profile: VoiceStyleProfile) = viewModelScope.launch { prefsRepo.setVoiceProfile(profile) }
    fun setVoiceGender(gender: VoiceGender) {
        viewModelScope.launch { prefsRepo.setVoiceGender(gender) }
        val sample = if (uiState.value.preferences.appUiLanguage == AppUiLanguage.MARATHI) {
            "सर, नमस्कार आपले कोणते reminder सेट करायचे आहे का?"
        } else {
            "Sir, hello. Would you like to set any reminder right now?"
        }
        val tunedPitch = if (gender == VoiceGender.MALE) 0.76f else 1.04f
        ttsEngine.speak(
            text = sample,
            prefs = uiState.value.preferences.copy(
                voiceGender = gender,
                selectedMarathiVoiceName = "",
                selectedEnglishVoiceName = "",
                pitch = tunedPitch
            ),
            genderOverride = gender,
            usePrefix = false
        )
    }
    fun setVoiceLanguageMode(mode: VoiceLanguageMode) = viewModelScope.launch { prefsRepo.setVoiceLanguageMode(mode) }
    fun selectAndAuditionMarathiVoice(name: String) {
        viewModelScope.launch { prefsRepo.setMarathiVoice(name) }
        speakCustomText(
            text = "सर, नमस्कार आपले कोणते reminder सेट करायचे आहे का?",
            languageModeOverride = VoiceLanguageMode.MARATHI,
            voiceNameOverride = name,
            usePrefix = false
        )
    }
    fun selectAndAuditionEnglishVoice(name: String) {
        viewModelScope.launch { prefsRepo.setEnglishVoice(name) }
        speakCustomText(
            text = "Sir, hello. Would you like to set any reminder right now?",
            languageModeOverride = VoiceLanguageMode.ENGLISH,
            voiceNameOverride = name,
            usePrefix = false
        )
    }
    fun setPitch(pitch: Float) = viewModelScope.launch { prefsRepo.setPitch(pitch) }
    fun setSpeechRate(rate: Float) = viewModelScope.launch { prefsRepo.setSpeechRate(rate) }
    fun setJarvisChime(enabled: Boolean) = viewModelScope.launch { prefsRepo.setJarvisChimeEnabled(enabled) }
    fun setFormalPrefixes(mr: String, en: String) = viewModelScope.launch { prefsRepo.setFormalPrefixes(mr, en) }
    fun setAutoSpeak(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAutoSpeakOnAlarm(enabled) }
    fun setBannerEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setNotificationBannerEnabled(enabled) }
    fun setVibrate(enabled: Boolean) = viewModelScope.launch { prefsRepo.setVibrateOnAlert(enabled) }
    fun setDefaultLeadMinutes(mins: Int) = viewModelScope.launch { prefsRepo.setDefaultLeadMinutes(mins) }
    fun setDefaultSnoozeMinutes(mins: Int) = viewModelScope.launch { prefsRepo.setDefaultSnoozeMinutes(mins) }
    fun refreshVoices() = ttsEngine.refreshVoices()
    fun canScheduleExactAlarms(): Boolean = alarmScheduler.canScheduleExactAlarms()
}
