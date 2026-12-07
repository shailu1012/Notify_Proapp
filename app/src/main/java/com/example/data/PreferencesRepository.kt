package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.notifyProDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "notify_pro_settings"
)

data class UserPreferences(
    val themePreference: ThemePreference = ThemePreference.DARK,
    val appUiLanguage: AppUiLanguage = AppUiLanguage.MARATHI,
    val voiceStyleProfile: VoiceStyleProfile = VoiceStyleProfile.JARVIS,
    val voiceGender: VoiceGender = VoiceGender.MALE,
    val voiceLanguageMode: VoiceLanguageMode = VoiceLanguageMode.AUTO,
    val selectedMarathiVoiceName: String = "",
    val selectedEnglishVoiceName: String = "",
    val pitch: Float = VoiceStyleProfile.JARVIS.defaultPitch,
    val speechRate: Float = VoiceStyleProfile.JARVIS.defaultRate,
    val jarvisChimeEnabled: Boolean = true,
    val formalPrefixMarathi: String = "सर",
    val formalPrefixEnglish: String = "Sir",
    val autoSpeakOnAlarm: Boolean = true,
    val notificationBannerEnabled: Boolean = true,
    val vibrateOnAlert: Boolean = true,
    val defaultLeadMinutes: Int = 10,
    val defaultSnoozeMinutes: Int = 5
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val UI_LANG = stringPreferencesKey("ui_language")
        val VOICE_PROFILE = stringPreferencesKey("voice_profile")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val VOICE_LANG_MODE = stringPreferencesKey("voice_lang_mode")
        val MARATHI_VOICE = stringPreferencesKey("selected_marathi_voice")
        val ENGLISH_VOICE = stringPreferencesKey("selected_english_voice")
        val PITCH = floatPreferencesKey("tts_pitch")
        val SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val JARVIS_CHIME = booleanPreferencesKey("jarvis_chime_enabled")
        val PREFIX_MR = stringPreferencesKey("formal_prefix_mr")
        val PREFIX_EN = stringPreferencesKey("formal_prefix_en")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_on_alarm")
        val BANNER_ENABLED = booleanPreferencesKey("notification_banner_enabled")
        val VIBRATE = booleanPreferencesKey("vibrate_on_alert")
        val DEFAULT_LEAD_MIN = intPreferencesKey("default_lead_minutes")
        val DEFAULT_SNOOZE_MIN = intPreferencesKey("default_snooze_minutes")
    }

    val preferencesFlow: Flow<UserPreferences> = context.notifyProDataStore.data.map { prefs ->
        UserPreferences(
            themePreference = ThemePreference.fromCode(prefs[Keys.THEME] ?: ThemePreference.DARK.code),
            appUiLanguage = AppUiLanguage.fromCode(prefs[Keys.UI_LANG] ?: AppUiLanguage.MARATHI.code),
            voiceStyleProfile = VoiceStyleProfile.fromCode(
                prefs[Keys.VOICE_PROFILE] ?: VoiceStyleProfile.JARVIS.code
            ),
            voiceGender = VoiceGender.fromCode(
                prefs[Keys.VOICE_GENDER] ?: VoiceGender.MALE.code
            ),
            voiceLanguageMode = VoiceLanguageMode.fromCode(
                prefs[Keys.VOICE_LANG_MODE] ?: VoiceLanguageMode.AUTO.code
            ),
            selectedMarathiVoiceName = prefs[Keys.MARATHI_VOICE] ?: "",
            selectedEnglishVoiceName = prefs[Keys.ENGLISH_VOICE] ?: "",
            pitch = prefs[Keys.PITCH] ?: VoiceStyleProfile.JARVIS.defaultPitch,
            speechRate = prefs[Keys.SPEECH_RATE] ?: VoiceStyleProfile.JARVIS.defaultRate,
            jarvisChimeEnabled = prefs[Keys.JARVIS_CHIME] ?: true,
            formalPrefixMarathi = prefs[Keys.PREFIX_MR] ?: "सर",
            formalPrefixEnglish = prefs[Keys.PREFIX_EN] ?: "Sir",
            autoSpeakOnAlarm = prefs[Keys.AUTO_SPEAK] ?: true,
            notificationBannerEnabled = prefs[Keys.BANNER_ENABLED] ?: true,
            vibrateOnAlert = prefs[Keys.VIBRATE] ?: true,
            defaultLeadMinutes = prefs[Keys.DEFAULT_LEAD_MIN] ?: 10,
            defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE_MIN] ?: 5
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setTheme(theme: ThemePreference) {
        context.notifyProDataStore.edit { it[Keys.THEME] = theme.code }
    }

    suspend fun setAppUiLanguage(language: AppUiLanguage) {
        context.notifyProDataStore.edit { it[Keys.UI_LANG] = language.code }
    }

    suspend fun setVoiceProfile(profile: VoiceStyleProfile) {
        context.notifyProDataStore.edit {
            it[Keys.VOICE_PROFILE] = profile.code
            it[Keys.PITCH] = profile.defaultPitch
            it[Keys.SPEECH_RATE] = profile.defaultRate
        }
    }

    suspend fun setVoiceGender(gender: VoiceGender) {
        context.notifyProDataStore.edit {
            it[Keys.VOICE_GENDER] = gender.code
            // Clear manual voice pins when toggling gender so auto-selector picks matching male/female voice
            it[Keys.MARATHI_VOICE] = ""
            it[Keys.ENGLISH_VOICE] = ""
            it[Keys.PITCH] = if (gender == VoiceGender.MALE) 0.76f else 1.04f
        }
    }

    suspend fun setVoiceLanguageMode(mode: VoiceLanguageMode) {
        context.notifyProDataStore.edit { it[Keys.VOICE_LANG_MODE] = mode.code }
    }

    suspend fun setMarathiVoice(voiceName: String) {
        context.notifyProDataStore.edit { it[Keys.MARATHI_VOICE] = voiceName }
    }

    suspend fun setEnglishVoice(voiceName: String) {
        context.notifyProDataStore.edit { it[Keys.ENGLISH_VOICE] = voiceName }
    }

    suspend fun setPitch(pitch: Float) {
        context.notifyProDataStore.edit { it[Keys.PITCH] = pitch.coerceIn(0.5f, 1.5f) }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.notifyProDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.5f, 1.6f) }
    }

    suspend fun setJarvisChimeEnabled(enabled: Boolean) {
        context.notifyProDataStore.edit { it[Keys.JARVIS_CHIME] = enabled }
    }

    suspend fun setFormalPrefixes(marathiPrefix: String, englishPrefix: String) {
        context.notifyProDataStore.edit {
            it[Keys.PREFIX_MR] = marathiPrefix.trim()
            it[Keys.PREFIX_EN] = englishPrefix.trim()
        }
    }

    suspend fun setAutoSpeakOnAlarm(enabled: Boolean) {
        context.notifyProDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setNotificationBannerEnabled(enabled: Boolean) {
        context.notifyProDataStore.edit { it[Keys.BANNER_ENABLED] = enabled }
    }

    suspend fun setVibrateOnAlert(enabled: Boolean) {
        context.notifyProDataStore.edit { it[Keys.VIBRATE] = enabled }
    }

    suspend fun setDefaultLeadMinutes(minutes: Int) {
        context.notifyProDataStore.edit { it[Keys.DEFAULT_LEAD_MIN] = minutes }
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.notifyProDataStore.edit { it[Keys.DEFAULT_SNOOZE_MIN] = minutes }
    }
}
