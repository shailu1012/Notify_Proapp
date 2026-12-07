package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.ReminderEntity
import com.example.data.UserPreferences
import com.example.data.VoiceGender
import com.example.data.VoiceLanguageMode
import com.example.data.VoiceStyleProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

data class InstalledVoiceInfo(
    val name: String,
    val displayName: String,
    val localeTag: String,
    val languageCode: String,
    val genderHint: VoiceGender?,
    val isOffline: Boolean,
    val quality: Int
)

object AlertEventBus {
    data class LiveBannerAlert(
        val reminderId: Long,
        val title: String,
        val spokenMessage: String,
        val timestampMillis: Long = System.currentTimeMillis()
    )

    private val _activeBanner = MutableStateFlow<LiveBannerAlert?>(null)
    val activeBanner: StateFlow<LiveBannerAlert?> = _activeBanner.asStateFlow()

    fun emitBanner(alert: LiveBannerAlert) {
        _activeBanner.value = alert
    }

    fun dismissBanner() {
        _activeBanner.value = null
    }
}

object SpokenTextFormatter {
    private val devanagariRegex = Regex("[\\u0900-\\u097F]")

    fun containsMarathiScript(text: String): Boolean = devanagariRegex.containsMatchIn(text)

    fun resolveLanguageForText(text: String, mode: VoiceLanguageMode): VoiceLanguageMode {
        return when (mode) {
            VoiceLanguageMode.MARATHI -> VoiceLanguageMode.MARATHI
            VoiceLanguageMode.ENGLISH -> VoiceLanguageMode.ENGLISH
            VoiceLanguageMode.AUTO -> {
                if (containsMarathiScript(text)) VoiceLanguageMode.MARATHI else VoiceLanguageMode.ENGLISH
            }
        }
    }

    fun formatAnnouncement(
        rawMessage: String,
        prefs: UserPreferences,
        languageMode: VoiceLanguageMode,
        useJarvisPrefix: Boolean,
        leadMinutes: Int = 0
    ): String {
        val trimmed = rawMessage.trim()
        if (trimmed.isEmpty()) return ""

        val resolved = resolveLanguageForText(trimmed, languageMode)
        val sb = StringBuilder()

        if (useJarvisPrefix || prefs.voiceStyleProfile == VoiceStyleProfile.JARVIS) {
            val prefix = if (resolved == VoiceLanguageMode.MARATHI) {
                prefs.formalPrefixMarathi.ifBlank { "सर" }
            } else {
                prefs.formalPrefixEnglish.ifBlank { "Sir" }
            }
            val alreadyStartsWithPrefix = trimmed.startsWith(prefix, ignoreCase = true) ||
                trimmed.startsWith("सर", ignoreCase = true) ||
                trimmed.startsWith("Sir", ignoreCase = true) ||
                trimmed.startsWith("मॅडम", ignoreCase = true) ||
                trimmed.startsWith("Madam", ignoreCase = true)

            if (!alreadyStartsWithPrefix && prefix.isNotBlank()) {
                sb.append(prefix).append(", ")
            }
        }

        sb.append(trimmed)

        if (leadMinutes > 0) {
            val hasRemainingMention = trimmed.contains("बाकी") ||
                trimmed.contains("मिनिट") ||
                trimmed.contains("minute", ignoreCase = true) ||
                trimmed.contains("remaining", ignoreCase = true)
            if (!hasRemainingMention) {
                if (!trimmed.endsWith(".") && !trimmed.endsWith("।") && !trimmed.endsWith("!")) {
                    sb.append(", ")
                } else {
                    sb.append(" ")
                }
                if (resolved == VoiceLanguageMode.MARATHI) {
                    sb.append("$leadMinutes मिनिटे बाकी आहेत.")
                } else {
                    sb.append("$leadMinutes minutes remaining.")
                }
            }
        }

        return sb.toString()
    }

    fun formatReminderAnnouncement(reminder: ReminderEntity, prefs: UserPreferences): String {
        val mode = VoiceLanguageMode.fromCode(reminder.languageMode)
        return formatAnnouncement(
            rawMessage = reminder.spokenMessage.ifBlank { reminder.title },
            prefs = prefs,
            languageMode = mode,
            useJarvisPrefix = reminder.useJarvisPrefix,
            leadMinutes = reminder.leadMinutes
        )
    }
}

class JarvisTtsEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = null
    private var voiceMap: Map<String, Voice> = emptyMap()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<InstalledVoiceInfo>>(emptyList())
    val availableVoices: StateFlow<List<InstalledVoiceInfo>> = _availableVoices.asStateFlow()

    private val _marathiAvailable = MutableStateFlow(false)
    val marathiAvailable: StateFlow<Boolean> = _marathiAvailable.asStateFlow()

    private val _currentSpokenText = MutableStateFlow("")
    val currentSpokenText: StateFlow<String> = _currentSpokenText.asStateFlow()

    init {
        initializeTts()
    }

    private fun initializeTts() {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                configureEngine()
                _isReady.value = true
                refreshVoices()
            } else {
                _isReady.value = false
            }
        }
    }

    private fun configureEngine() {
        val engine = tts ?: return
        engine.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
            }
        })
    }

    /**
     * Infers Male / Female gender from Android Google TTS & Samsung TTS voice identifiers/features.
     */
    private fun inferVoiceGender(voice: Voice): VoiceGender? {
        val nameLower = voice.name.lowercase(Locale.ROOT)
        val featuresStr = runCatching { voice.features?.joinToString(" ")?.lowercase(Locale.ROOT).orEmpty() }
            .getOrDefault("")
        val combined = "$nameLower $featuresStr"

        // Explicit gender markers
        if (Regex("\\bfemale\\b|\\bwoman\\b").containsMatchIn(combined)) return VoiceGender.FEMALE
        if (Regex("\\bmale\\b|\\bman\\b").containsMatchIn(combined)) return VoiceGender.MALE

        // Known Google TTS voice codes (Marathi, Hindi, Indian/UK/US English)
        val maleTokens = listOf(
            "-mrb-", "-mrc-", "-mrm-", "-mrd-", "-mre-",
            "-hid-", "-hie-", "-hib-", "-him-",
            "-end-", "-ene-", "-enb-",
            "-gbb-", "-gbd-", "-rjs-",
            "-iom-", "-iol-", "-tpd-", "-tpf-", "-sfg-"
        )
        val femaleTokens = listOf(
            "-mra-", "-mrf-",
            "-hia-", "-hic-",
            "-ena-", "-enc-",
            "-gba-", "-gbc-", "-fis-",
            "-iob-", "-iog-", "-tpc-", "-sfb-"
        )

        if (maleTokens.any { nameLower.contains(it) }) return VoiceGender.MALE
        if (femaleTokens.any { nameLower.contains(it) }) return VoiceGender.FEMALE
        return null
    }

    fun refreshVoices() {
        val engine = tts ?: return
        val mrStatus = engine.isLanguageAvailable(Locale("mr", "IN"))
        _marathiAvailable.value = mrStatus >= TextToSpeech.LANG_AVAILABLE

        val voices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        voiceMap = voices.associateBy { it.name }

        val relevant = voices
            .filter { voice ->
                val lang = voice.locale.language.lowercase(Locale.ROOT)
                lang == "mr" || lang == "en" || lang == "hi"
            }
            .sortedWith(
                compareByDescending<Voice> { it.locale.language == "mr" }
                    .thenByDescending { inferVoiceGender(it) == VoiceGender.MALE }
                    .thenByDescending { !it.isNetworkConnectionRequired }
                    .thenByDescending { it.locale.country.equals("IN", ignoreCase = true) }
                    .thenByDescending { it.quality }
                    .thenBy { it.name }
            )
            .map { voice ->
                val langCode = voice.locale.language.lowercase(Locale.ROOT)
                val gender = inferVoiceGender(voice)
                val genderTag = when (gender) {
                    VoiceGender.MALE -> "Male / पुरुष"
                    VoiceGender.FEMALE -> "Female / स्त्री"
                    null -> "Voice"
                }
                val langLabel = when (langCode) {
                    "mr" -> "मराठी"
                    "hi" -> "हिन्दी (Devanagari)"
                    else -> "English (${voice.locale.country.ifBlank { "IN" }})"
                }
                val offlineTag = if (!voice.isNetworkConnectionRequired) "Offline" else "Network"
                // Extract clean identifier such as mrf / mrb / end / gbd
                val codePart = voice.name
                    .substringAfter("-x-", voice.name.substringAfterLast("-"))
                    .substringBefore("-")
                    .uppercase(Locale.ROOT)
                    .take(8)
                InstalledVoiceInfo(
                    name = voice.name,
                    displayName = "$langLabel • $genderTag ($codePart • $offlineTag)",
                    localeTag = voice.locale.toLanguageTag(),
                    languageCode = langCode,
                    genderHint = gender,
                    isOffline = !voice.isNetworkConnectionRequired,
                    quality = voice.quality
                )
            }
        _availableVoices.value = relevant
    }

    fun playJarvisToneOnly() {
        scope.launch {
            withContext(Dispatchers.Default) {
                playJarvisChime()
            }
        }
    }

    fun speak(
        text: String,
        prefs: UserPreferences,
        languageModeOverride: VoiceLanguageMode? = null,
        voiceNameOverride: String? = null,
        genderOverride: VoiceGender? = null,
        usePrefix: Boolean = true,
        leadMinutes: Int = 0,
        onComplete: (() -> Unit)? = null
    ) {
        val engine = tts
        if (engine == null || !_isReady.value) {
            onComplete?.invoke()
            return
        }

        val effectiveMode = languageModeOverride ?: prefs.voiceLanguageMode
        val effectiveGender = genderOverride ?: prefs.voiceGender
        val formatted = SpokenTextFormatter.formatAnnouncement(
            rawMessage = text,
            prefs = prefs,
            languageMode = effectiveMode,
            useJarvisPrefix = usePrefix,
            leadMinutes = leadMinutes
        )
        if (formatted.isBlank()) {
            onComplete?.invoke()
            return
        }

        _currentSpokenText.value = formatted

        scope.launch {
            engine.stop()

            // Play professional JARVIS chime cleanly BEFORE speaking so it is never ducked or cut off
            if (prefs.jarvisChimeEnabled) {
                withContext(Dispatchers.Default) {
                    playJarvisChime()
                }
            }

            val resolvedLang = SpokenTextFormatter.resolveLanguageForText(formatted, effectiveMode)
            val matchedMalePack = applyVoiceAndLocale(
                engine = engine,
                resolvedLang = resolvedLang,
                prefs = prefs,
                voiceNameOverride = voiceNameOverride,
                targetGender = effectiveGender
            )

            // If user wants Male voice and the device only had a Female Marathi pack, deepen pitch cleanly
            val tunedPitch = when {
                effectiveGender == VoiceGender.MALE && !matchedMalePack -> {
                    (prefs.pitch * 0.84f).coerceIn(0.55f, 0.78f)
                }
                effectiveGender == VoiceGender.FEMALE && matchedMalePack -> {
                    (prefs.pitch * 1.15f).coerceIn(0.95f, 1.35f)
                }
                else -> prefs.pitch.coerceIn(0.55f, 1.5f)
            }

            engine.setPitch(tunedPitch)
            engine.setSpeechRate(prefs.speechRate.coerceIn(0.55f, 1.5f))

            val utteranceId = UUID.randomUUID().toString()
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(id: String?) {
                    _isSpeaking.value = false
                    if (id == utteranceId) onComplete?.invoke()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    _isSpeaking.value = false
                    if (id == utteranceId) onComplete?.invoke()
                }

                override fun onError(id: String?, errorCode: Int) {
                    _isSpeaking.value = false
                    if (id == utteranceId) onComplete?.invoke()
                }
            })

            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            _isSpeaking.value = true
            val result = engine.speak(formatted, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            if (result != TextToSpeech.SUCCESS) {
                _isSpeaking.value = false
                onComplete?.invoke()
            }
        }
    }

    /**
     * Applies the chosen or best gender-matched voice.
     * Returns true if the applied voice is detected as a native Male voice pack.
     */
    private fun applyVoiceAndLocale(
        engine: TextToSpeech,
        resolvedLang: VoiceLanguageMode,
        prefs: UserPreferences,
        voiceNameOverride: String?,
        targetGender: VoiceGender
    ): Boolean {
        // 1. Direct voice override (when user taps a specific voice in Voice Studio)
        if (!voiceNameOverride.isNullOrBlank()) {
            val direct = voiceMap[voiceNameOverride]
            if (direct != null) {
                engine.voice = direct
                return inferVoiceGender(direct) == VoiceGender.MALE
            }
        }

        if (resolvedLang == VoiceLanguageMode.MARATHI) {
            val saved = voiceMap[prefs.selectedMarathiVoiceName]
            if (saved != null) {
                engine.voice = saved
                return inferVoiceGender(saved) == VoiceGender.MALE
            }

            val mrVoices = voiceMap.values.filter { it.locale.language.equals("mr", ignoreCase = true) }
            val mrGenderMatch = pickBestVoiceForGender(mrVoices, targetGender)
            if (mrGenderMatch != null) {
                engine.voice = mrGenderMatch
                return inferVoiceGender(mrGenderMatch) == VoiceGender.MALE
            }

            // If user explicitly wants Male voice and phone has a native Hindi Devanagari Male voice
            // while Marathi only has female, Hindi Devanagari reads Marathi cleanly in a real male voice!
            if (targetGender == VoiceGender.MALE) {
                val hiMaleVoices = voiceMap.values.filter {
                    it.locale.language.equals("hi", ignoreCase = true) &&
                        inferVoiceGender(it) == VoiceGender.MALE
                }
                val bestHiMale = hiMaleVoices
                    .sortedWith(
                        compareByDescending<Voice> { !it.isNetworkConnectionRequired }
                            .thenByDescending { it.quality }
                    )
                    .firstOrNull()
                if (bestHiMale != null) {
                    engine.voice = bestHiMale
                    return true
                }
            }

            // Fallback to best available Marathi voice
            val anyMr = mrVoices
                .sortedWith(
                    compareByDescending<Voice> { !it.isNetworkConnectionRequired }
                        .thenByDescending { it.quality }
                )
                .firstOrNull()
            if (anyMr != null) {
                engine.voice = anyMr
                return inferVoiceGender(anyMr) == VoiceGender.MALE
            }

            val mrLocale = Locale("mr", "IN")
            if (engine.isLanguageAvailable(mrLocale) >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = mrLocale
            } else {
                engine.language = Locale("hi", "IN")
            }
            return false
        } else {
            val saved = voiceMap[prefs.selectedEnglishVoiceName]
            if (saved != null) {
                engine.voice = saved
                return inferVoiceGender(saved) == VoiceGender.MALE
            }

            val enVoices = voiceMap.values.filter { it.locale.language.equals("en", ignoreCase = true) }
            val enGenderMatch = pickBestVoiceForGender(enVoices, targetGender)
            if (enGenderMatch != null) {
                engine.voice = enGenderMatch
                return inferVoiceGender(enGenderMatch) == VoiceGender.MALE
            }

            val enIn = Locale("en", "IN")
            engine.language = if (engine.isLanguageAvailable(enIn) >= TextToSpeech.LANG_AVAILABLE) {
                enIn
            } else {
                Locale.US
            }
            return false
        }
    }

    private fun pickBestVoiceForGender(voices: List<Voice>, targetGender: VoiceGender): Voice? {
        if (voices.isEmpty()) return null
        val exactGender = voices.filter { inferVoiceGender(it) == targetGender }
        if (exactGender.isEmpty()) return null
        return exactGender
            .sortedWith(
                compareByDescending<Voice> { !it.isNetworkConnectionRequired }
                    .thenByDescending { it.locale.country.equals("IN", ignoreCase = true) }
                    .thenByDescending { it.locale.country.equals("GB", ignoreCase = true) }
                    .thenByDescending { it.quality }
            )
            .firstOrNull()
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _isReady.value = false
        _isSpeaking.value = false
    }

    /**
     * Synthesizes a crisp, loud, studio-grade 44.1kHz futuristic JARVIS HUD confirmation chime
     * (3-stage harmonic arpeggio with warm bass resonance and clean crystalline decay) completely offline.
     */
    private fun playJarvisChime() {
        runCatching {
            val sampleRate = 44100
            val durationMs = 620
            val numSamples = (sampleRate * durationMs) / 1000
            val samples = ShortArray(numSamples)

            val stage1End = (sampleRate * 0.14).toInt()
            val stage2End = (sampleRate * 0.28).toInt()

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                var mix = 0.0

                // Stage 1 (0ms..140ms): Crisp futuristic power-on ping (C5 + G5 + octave shimmer)
                if (i < stage1End + (sampleRate * 0.10).toInt()) {
                    val t1 = t
                    val attack = if (t1 < 0.008) t1 / 0.008 else 1.0
                    val decay = exp(-14.0 * t1)
                    val sweep = 523.25 + 35.0 * (1.0 - exp(-20.0 * t1))
                    mix += (0.55 * sin(2.0 * PI * sweep * t1) +
                        0.30 * sin(2.0 * PI * 783.99 * t1) +
                        0.15 * sin(2.0 * PI * 1567.98 * t1)) * attack * decay
                }

                // Stage 2 (120ms..320ms): Bright ascending HUD pulse (E5 + B5)
                val t2Start = 0.12
                if (t >= t2Start) {
                    val t2 = t - t2Start
                    val attack = if (t2 < 0.008) t2 / 0.008 else 1.0
                    val decay = exp(-11.0 * t2)
                    mix += (0.55 * sin(2.0 * PI * 659.25 * t2) +
                        0.32 * sin(2.0 * PI * 987.77 * t2) +
                        0.16 * sin(2.0 * PI * 1975.53 * t2)) * attack * decay
                }

                // Stage 3 (240ms..620ms): Signature JARVIS resonant lock-on chord (C4 sub + G5 + C6 crystalline tail)
                val t3Start = 0.24
                if (t >= t3Start) {
                    val t3 = t - t3Start
                    val attack = if (t3 < 0.012) t3 / 0.012 else 1.0
                    val decay = exp(-6.2 * t3)
                    val shimmer = 1.0 + 0.08 * sin(2.0 * PI * 18.0 * t3)
                    mix += (0.38 * sin(2.0 * PI * 261.63 * t3) +
                        0.48 * sin(2.0 * PI * 783.99 * t3) +
                        0.42 * sin(2.0 * PI * 1046.50 * t3) * shimmer +
                        0.18 * sin(2.0 * PI * 1567.98 * t3)) * attack * decay
                }

                // Smooth fade-out on the last 30ms to guarantee zero click
                val tailSamples = (sampleRate * 0.03).toInt()
                val fadeOut = if (i > numSamples - tailSamples) {
                    val progress = (numSamples - i).toDouble() / tailSamples
                    0.5 * (1.0 - cos(PI * progress))
                } else {
                    1.0
                }

                // Soft-clip via tanh for loud, clean, professional dynamic presence
                val normalized = tanh(mix * 1.15) * fadeOut
                samples[i] = (normalized * 25500.0)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.setVolume(1.0f)
            track.play()
            Thread.sleep(durationMs.toLong() + 60L)
            track.stop()
            track.release()
        }
    }
}
