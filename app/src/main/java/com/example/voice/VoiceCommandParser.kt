package com.example.voice

import com.example.data.ThemePreference
import java.util.Calendar
import java.util.Locale

sealed class ParsedVoiceCommand {
    data class CreateReminder(
        val title: String,
        val spokenMessage: String,
        val scheduledTimeMillis: Long,
        val leadMinutes: Int
    ) : ParsedVoiceCommand()

    data object ReadUpcomingReminders : ParsedVoiceCommand()
    data class ChangeTheme(val theme: ThemePreference) : ParsedVoiceCommand()
    data object TestJarvisVoice : ParsedVoiceCommand()
    data class Unrecognized(val rawText: String) : ParsedVoiceCommand()
}

/**
 * 100% Offline Marathi + English natural-language parser for Notify Pro voice commands.
 */
object VoiceCommandParser {

    private val marathiDigitMap = mapOf(
        '०' to '0', '१' to '1', '२' to '2', '३' to '3', '४' to '4',
        '५' to '5', '६' to '6', '७' to '7', '८' to '8', '९' to '9'
    )

    private val marathiNumberWords = mapOf(
        "एक" to 1, "दोन" to 2, "तीन" to 3, "चार" to 4, "पाच" to 5,
        "सहा" to 6, "सात" to 7, "आठ" to 8, "नऊ" to 9, "दहा" to 10,
        "अकरा" to 11, "बारा" to 12, "पंधरा" to 15, "वीस" to 20, "तीस" to 30
    )

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(marathiDigitMap[ch] ?: ch)
        }
        return sb.toString()
    }

    fun parse(rawInput: String, defaultLeadMinutes: Int = 0): ParsedVoiceCommand {
        val cleaned = normalizeDigits(rawInput).trim()
        val lower = cleaned.lowercase(Locale.ROOT)
        if (cleaned.isBlank()) return ParsedVoiceCommand.Unrecognized(rawInput)

        // 1. Theme switch commands
        if (lower.contains("amoled") || lower.contains("बॅटरी सेव्हर") || lower.contains("battery saver")) {
            return ParsedVoiceCommand.ChangeTheme(ThemePreference.AMOLED)
        }
        if (lower.contains("dark mode") || lower.contains("डार्क मोड") || lower.contains("रात्रीचा मोड")) {
            return ParsedVoiceCommand.ChangeTheme(ThemePreference.DARK)
        }
        if (lower.contains("light mode") || lower.contains("लाईट मोड") || lower.contains("लाइट मोड")) {
            return ParsedVoiceCommand.ChangeTheme(ThemePreference.LIGHT)
        }

        // 2. Test JARVIS voice
        if (lower.contains("test jarvis") || lower.contains("hello jarvis") ||
            lower.contains("test voice") || lower.contains("जर्विस टेस्ट") ||
            lower.contains("जार्हिस") || lower.contains("आवाज तपासा") ||
            lower.contains("हॅलो जर्विस")
        ) {
            return ParsedVoiceCommand.TestJarvisVoice
        }

        // 3. Read reminders / briefing
        if (lower.contains("read reminder") || lower.contains("my reminder") ||
            lower.contains("briefing") || lower.contains("माझे रिमाइंडर") ||
            lower.contains("रिमाइंडर वाच") || lower.contains("रिमाइंडर सांग") ||
            lower.contains("आजचे रिमाइंडर") || lower.contains("आज काय आहे")
        ) {
            return ParsedVoiceCommand.ReadUpcomingReminders
        }

        // 4. Relative duration reminder (e.g., "10 मिनिटांनी ...", "in 15 minutes ...", "1 तासाने ...")
        val relativeMinMatch = Regex(
            "(?:in\\s+)?(\\d+)\\s*(?:min|mins|minute|minutes|मिनिट|मिनिटांनी|मिनिटांत|मिनिटे)",
            RegexOption.IGNORE_CASE
        ).find(cleaned)
        if (relativeMinMatch != null) {
            val mins = relativeMinMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 1440) ?: 5
            val scheduled = System.currentTimeMillis() + mins * 60_000L
            val message = buildSpokenMessage(cleaned)
            return ParsedVoiceCommand.CreateReminder(
                title = deriveShortTitle(message),
                spokenMessage = message,
                scheduledTimeMillis = scheduled,
                leadMinutes = 0
            )
        }

        val relativeHourMatch = Regex(
            "(?:in\\s+)?(\\d+)\\s*(?:hr|hrs|hour|hours|तास|तासाने|तासांनी|तासात)",
            RegexOption.IGNORE_CASE
        ).find(cleaned)
        if (relativeHourMatch != null) {
            val hrs = relativeHourMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 48) ?: 1
            val scheduled = System.currentTimeMillis() + hrs * 3_600_000L
            val message = buildSpokenMessage(cleaned)
            return ParsedVoiceCommand.CreateReminder(
                title = deriveShortTitle(message),
                spokenMessage = message,
                scheduledTimeMillis = scheduled,
                leadMinutes = defaultLeadMinutes
            )
        }

        // 5. Clock time reminder (e.g., "दुपारी 3 वाजता ...", "सकाळी 8:30 वाजता ...", "at 4:15 pm ...")
        val cal = Calendar.getInstance()
        var foundTime = false

        val isTomorrow = lower.contains("tomorrow") || lower.contains("उद्या")
        if (isTomorrow) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        val isMorning = lower.contains("सकाळी") || lower.contains("morning") || lower.contains("am")
        val isAfternoonOrEvening = lower.contains("दुपारी") || lower.contains("संध्याकाळी") ||
            lower.contains("रात्री") || lower.contains("afternoon") ||
            lower.contains("evening") || lower.contains("night") || lower.contains("pm")

        val timeRegex = Regex(
            "(?:at\\s+)?(\\d{1,2})(?:[:.](\\d{2}))?\\s*(am|pm|वाजता|वाजेपर्यंत)?",
            RegexOption.IGNORE_CASE
        )
        val matches = timeRegex.findAll(cleaned).toList()
        val bestMatch = matches.firstOrNull { m ->
            val suffix = m.groupValues[3]
            val hasColon = m.groupValues[2].isNotEmpty()
            suffix.isNotEmpty() || hasColon
        }

        if (bestMatch != null) {
            var hour = bestMatch.groupValues[1].toIntOrNull() ?: 9
            val minute = bestMatch.groupValues[2].toIntOrNull() ?: 0
            val suffix = bestMatch.groupValues[3].lowercase(Locale.ROOT)

            if (hour in 1..23 && minute in 0..59) {
                if ((suffix == "pm" || isAfternoonOrEvening) && hour < 12) {
                    hour += 12
                } else if ((suffix == "am" || isMorning) && hour == 12) {
                    hour = 0
                }
                cal.set(Calendar.HOUR_OF_DAY, hour)
                cal.set(Calendar.MINUTE, minute)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                if (!isTomorrow && cal.timeInMillis <= System.currentTimeMillis()) {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
                foundTime = true
            }
        } else {
            // Check Marathi number word + "वाजता" (e.g., "तीन वाजता")
            for ((word, num) in marathiNumberWords) {
                if (cleaned.contains("$word वाजता")) {
                    var hour = num
                    if (isAfternoonOrEvening && hour < 12) hour += 12
                    cal.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    if (!isTomorrow && cal.timeInMillis <= System.currentTimeMillis()) {
                        cal.add(Calendar.DAY_OF_YEAR, 1)
                    }
                    foundTime = true
                    break
                }
            }
        }

        if (foundTime) {
            val message = buildSpokenMessage(cleaned)
            return ParsedVoiceCommand.CreateReminder(
                title = deriveShortTitle(message),
                spokenMessage = message,
                scheduledTimeMillis = cal.timeInMillis,
                leadMinutes = defaultLeadMinutes
            )
        }

        // If user explicitly says "remind" / "आठवण" / "रिमाइंडर" without explicit clock, schedule 10 min ahead
        if (lower.contains("remind") || lower.contains("आठवण") || lower.contains("रिमाइंडर") ||
            lower.contains("सांग")
        ) {
            val scheduled = System.currentTimeMillis() + 10 * 60_000L
            val message = buildSpokenMessage(cleaned)
            return ParsedVoiceCommand.CreateReminder(
                title = deriveShortTitle(message),
                spokenMessage = message,
                scheduledTimeMillis = scheduled,
                leadMinutes = 0
            )
        }

        return ParsedVoiceCommand.Unrecognized(rawInput)
    }

    private fun buildSpokenMessage(cleaned: String): String {
        val stripped = cleaned
            .replace(Regex("^(remind me to|remind me|set reminder for|set reminder|मला आठवण कर|आठवण कर की|रिमाइंडर सेट कर)\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
        return stripped.ifBlank { cleaned }
    }

    private fun deriveShortTitle(message: String): String {
        val words = message.split(Regex("\\s+")).filter { it.isNotBlank() }
        return if (words.size <= 5) message else words.take(5).joinToString(" ") + "…"
    }
}
