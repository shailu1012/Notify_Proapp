package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RepeatMode(val code: String) {
    ONCE("ONCE"),
    DAILY("DAILY"),
    WEEKDAYS("WEEKDAYS"),
    WEEKLY("WEEKLY");

    companion object {
        fun fromCode(code: String): RepeatMode =
            entries.firstOrNull { it.code == code } ?: ONCE
    }
}

enum class VoiceLanguageMode(val code: String) {
    AUTO("AUTO"),
    MARATHI("MR"),
    ENGLISH("EN");

    companion object {
        fun fromCode(code: String): VoiceLanguageMode =
            entries.firstOrNull { it.code == code } ?: AUTO
    }
}

enum class VoiceStyleProfile(
    val code: String,
    val defaultPitch: Float,
    val defaultRate: Float
) {
    JARVIS("JARVIS", 0.78f, 0.94f),
    NATURAL("NATURAL", 1.0f, 0.98f),
    CLEAR_SLOW("CLEAR_SLOW", 0.94f, 0.82f);

    companion object {
        fun fromCode(code: String): VoiceStyleProfile =
            entries.firstOrNull { it.code == code } ?: JARVIS
    }
}

enum class VoiceGender(val code: String) {
    MALE("MALE"),
    FEMALE("FEMALE");

    companion object {
        fun fromCode(code: String): VoiceGender =
            entries.firstOrNull { it.code == code } ?: MALE
    }
}

enum class ThemePreference(val code: String) {
    DARK("DARK"),
    AMOLED("AMOLED"),
    LIGHT("LIGHT"),
    SYSTEM("SYSTEM");

    companion object {
        fun fromCode(code: String): ThemePreference =
            entries.firstOrNull { it.code == code } ?: DARK
    }
}

enum class AppUiLanguage(val code: String) {
    MARATHI("MR"),
    ENGLISH("EN");

    companion object {
        fun fromCode(code: String): AppUiLanguage =
            entries.firstOrNull { it.code == code } ?: MARATHI
    }
}

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val spokenMessage: String,
    val scheduledTimeMillis: Long,
    val leadMinutes: Int = 10,
    val repeatMode: String = RepeatMode.ONCE.code,
    val languageMode: String = VoiceLanguageMode.AUTO.code,
    val useJarvisPrefix: Boolean = true,
    val isEnabled: Boolean = true,
    val isCompleted: Boolean = false,
    val lastTriggeredMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    /** Actual alarm trigger timestamp taking advance lead-time into account. */
    fun effectiveTriggerTimeMillis(): Long {
        val leadMs = leadMinutes.coerceAtLeast(0) * 60_000L
        return scheduledTimeMillis - leadMs
    }
}
