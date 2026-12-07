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
import com.example.data.VoiceLanguageMode
import com.example.data.VoiceStyleProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class InstalledVoiceInfo(
    val name: String,
    val displayName: String,
    val localeTag: String,
    val languageCode: String,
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
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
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
                    .thenByDescending { !it.isNetworkConnectionRequired }
                    .thenByDescending { it.locale.country.equals("IN", ignoreCase = true) }
                    .thenByDescending { it.quality }
                    .thenBy { it.name }
            )
            .mapIndexed { idx, voice ->
                val langCode = voice.locale.language.lowercase(Locale.ROOT)
                val langLabel = when (langCode) {
                    "mr" -> "मराठी (${voice.locale.country.ifBlank { "IN" }})"
                    "hi" -> "हिन्दी (${voice.locale.country.ifBlank { "IN" }})"
                    else -> "English (${voice.locale.country.ifBlank { "US" }})"
                }
                val offlineTag = if (!voice.isNetworkConnectionRequired) "Offline" else "Online"
                val shortId = voice.name.substringAfterLast("-").take(10)
                InstalledVoiceInfo(
                    name = voice.name,
                    displayName = "$langLabel • $shortId ($offlineTag)",
                    localeTag = voice.locale.toLanguageTag(),
                    languageCode = langCode,
                    isOffline = !voice.isNetworkConnectionRequired,
                    quality = voice.quality
                )
            }
        _availableVoices.value = relevant
    }

    fun speak(
        text: String,
        prefs: UserPreferences,
        languageModeOverride: VoiceLanguageMode? = null,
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
            if (prefs.jarvisChimeEnabled && prefs.voiceStyleProfile == VoiceStyleProfile.JARVIS) {
                launch(Dispatchers.Default) { playJarvisChime() }
                delay(240L)
            }

            val resolvedLang = SpokenTextFormatter.resolveLanguageForText(formatted, effectiveMode)
            applyVoiceAndLocale(engine, resolvedLang, prefs)

            engine.setPitch(prefs.pitch.coerceIn(0.5f, 1.5f))
            engine.setSpeechRate(prefs.speechRate.coerceIn(0.5f, 1.6f))

            val utteranceId = UUID.randomUUID().toString()
            if (onComplete != null) {
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(id: String?) {
                        _isSpeaking.value = false
                        if (id == utteranceId) onComplete()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        _isSpeaking.value = false
                        if (id == utteranceId) onComplete()
                    }

                    override fun onError(id: String?, errorCode: Int) {
                        _isSpeaking.value = false
                        if (id == utteranceId) onComplete()
                    }
                })
            }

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

    private fun applyVoiceAndLocale(
        engine: TextToSpeech,
        resolvedLang: VoiceLanguageMode,
        prefs: UserPreferences
    ) {
        if (resolvedLang == VoiceLanguageMode.MARATHI) {
            val preferred = voiceMap[prefs.selectedMarathiVoiceName]
            if (preferred != null) {
                engine.voice = preferred
                return
            }
            val mrLocale = Locale("mr", "IN")
            val mrStatus = engine.isLanguageAvailable(mrLocale)
            if (mrStatus >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = mrLocale
                val offlineMrVoice = voiceMap.values.firstOrNull {
                    it.locale.language == "mr" && !it.isNetworkConnectionRequired
                }
                if (offlineMrVoice != null) engine.voice = offlineMrVoice
            } else {
                // Fallback to Hindi Devanagari if Marathi pack isn't downloaded yet on device
                val hiLocale = Locale("hi", "IN")
                if (engine.isLanguageAvailable(hiLocale) >= TextToSpeech.LANG_AVAILABLE) {
                    engine.language = hiLocale
                } else {
                    engine.language = Locale("en", "IN")
                }
            }
        } else {
            val preferred = voiceMap[prefs.selectedEnglishVoiceName]
            if (preferred != null) {
                engine.voice = preferred
                return
            }
            val enIn = Locale("en", "IN")
            if (engine.isLanguageAvailable(enIn) >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = enIn
                val offlineEnVoice = voiceMap.values.firstOrNull {
                    it.locale.language == "en" &&
                        it.locale.country.equals("IN", ignoreCase = true) &&
                        !it.isNetworkConnectionRequired
                }
                if (offlineEnVoice != null) engine.voice = offlineEnVoice
            } else {
                engine.language = Locale.US
            }
        }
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
     * Synthesizes a subtle futuristic JARVIS two-note harmonic chime completely offline.
     */
    private fun playJarvisChime() {
        runCatching {
            val sampleRate = 22050
            val durationMs = 260
            val numSamples = (sampleRate * durationMs) / 1000
            val samples = ShortArray(numSamples)

            val freq1 = 587.33 // D5
            val freq2 = 880.0  // A5
            val split = numSamples / 2

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val sampleVal = if (i < split) {
                    val env = exp(-8.0 * t)
                    (sin(2.0 * PI * freq1 * t) + 0.35 * sin(2.0 * PI * freq1 * 2.0 * t)) * env
                } else {
                    val t2 = (i - split).toDouble() / sampleRate
                    val env = exp(-9.0 * t2)
                    (sin(2.0 * PI * freq2 * t2) + 0.30 * sin(2.0 * PI * freq2 * 1.5 * t2)) * env
                }
                samples[i] = (sampleVal * 7000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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
            track.play()
            Thread.sleep(durationMs.toLong() + 40L)
            track.stop()
            track.release()
        }
    }
}
