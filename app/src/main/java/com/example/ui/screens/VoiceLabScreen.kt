package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Man
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Woman
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.VoiceGender
import com.example.data.VoiceLanguageMode
import com.example.data.VoiceStyleProfile
import com.example.ui.NotifyProUiState
import com.example.ui.components.AnimatedJarvisWaveform
import com.example.ui.strings.UiStrings
import com.example.ui.strings.UiTextProvider
import kotlin.math.roundToInt

@Composable
fun VoiceLabScreen(
    state: NotifyProUiState,
    strings: UiStrings,
    onSelectProfile: (VoiceStyleProfile) -> Unit,
    onSelectVoiceGender: (VoiceGender) -> Unit,
    onSelectLanguageMode: (VoiceLanguageMode) -> Unit,
    onPitchChange: (Float) -> Unit,
    onRateChange: (Float) -> Unit,
    onChimeToggle: (Boolean) -> Unit,
    onTestJarvisTone: () -> Unit,
    onPrefixesChange: (String, String) -> Unit,
    onSelectAndSpeakMarathiVoice: (String) -> Unit,
    onSelectAndSpeakEnglishVoice: (String) -> Unit,
    onRefreshVoices: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onTestBanner: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = state.preferences
    var readerText by rememberSaveable {
        mutableStateOf("सर, नमस्कार आपले कोणते reminder सेट करायचे आहे का?")
    }
    var mrPrefix by rememberSaveable(prefs.formalPrefixMarathi) {
        mutableStateOf(prefs.formalPrefixMarathi)
    }
    var enPrefix by rememberSaveable(prefs.formalPrefixEnglish) {
        mutableStateOf(prefs.formalPrefixEnglish)
    }

    val marathiAndDevanagariVoices = state.availableVoices.filter {
        it.languageCode == "mr" || it.languageCode == "hi"
    }
    val englishVoices = state.availableVoices.filter { it.languageCode == "en" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live Marathi & English Reader + Test Banner
        item(key = "bilingual_reader") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.messageReaderTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        AnimatedJarvisWaveform(
                            isActive = state.isSpeaking,
                            modifier = Modifier
                                .width(64.dp)
                                .height(22.dp)
                        )
                    }

                    OutlinedTextField(
                        value = readerText,
                        onValueChange = { readerText = it },
                        placeholder = { Text(strings.messageReaderHint) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("message_reader_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val samples = listOf(
                            "नमस्कार (Default)" to "सर, नमस्कार आपले कोणते reminder सेट करायचे आहे का?",
                            "मीटिंग अलर्ट" to "सर, तुमची महत्त्वाची मीटिंग सुरू व्हायला 10 मिनिटे बाकी आहेत.",
                            "English JARVIS" to "Sir, hello. Would you like to set any reminder right now?"
                        )
                        items(samples) { (label, text) ->
                            FilterChip(
                                selected = readerText == text,
                                onClick = { readerText = text },
                                label = { Text(label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (state.isSpeaking) onStopSpeaking() else onSpeakText(readerText)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reader_speak_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.isSpeaking) strings.stopSpeaking else strings.speakNow)
                        }

                        FilledTonalButton(
                            onClick = {
                                onTestBanner("Notify Pro • JARVIS Alert", readerText)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reader_test_banner_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.testBanner)
                        }
                    }
                }
            }
        }

        // 2. Male / Female Gender + JARVIS Voice Profile Selector & Pro Tone
        item(key = "voice_profiles") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Prominent Male / Female Voice Selector
                    Text(
                        text = strings.voiceGenderLabel,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = prefs.voiceGender == VoiceGender.MALE,
                            onClick = { onSelectVoiceGender(VoiceGender.MALE) },
                            label = { Text(strings.maleVoiceOption) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Man,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("voice_gender_male")
                        )
                        FilterChip(
                            selected = prefs.voiceGender == VoiceGender.FEMALE,
                            onClick = { onSelectVoiceGender(VoiceGender.FEMALE) },
                            label = { Text(strings.femaleVoiceOption) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Woman,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("voice_gender_female")
                        )
                    }

                    Text(
                        text = strings.voiceProfileLabel,
                        style = MaterialTheme.typography.labelLarge
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VoiceStyleProfile.entries) { profile ->
                            val selected = prefs.voiceStyleProfile == profile
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectProfile(profile) },
                                label = {
                                    Text(
                                        text = UiTextProvider.profileLabel(profile, prefs.appUiLanguage),
                                        maxLines = 1
                                    )
                                },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.testTag("voice_profile_${profile.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = when (prefs.voiceStyleProfile) {
                            VoiceStyleProfile.JARVIS -> strings.jarvisProfileDesc
                            VoiceStyleProfile.NATURAL -> strings.naturalProfileDesc
                            VoiceStyleProfile.CLEAR_SLOW -> strings.clearProfileDesc
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Language detection mode
                    Text(
                        text = strings.voiceLangLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VoiceLanguageMode.entries) { mode ->
                            FilterChip(
                                selected = prefs.voiceLanguageMode == mode,
                                onClick = { onSelectLanguageMode(mode) },
                                label = { Text(UiTextProvider.voiceLangLabel(mode, prefs.appUiLanguage)) },
                                modifier = Modifier.testTag("voice_lang_${mode.name.lowercase()}")
                            )
                        }
                    }

                    // Pitch slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.pitchLabel, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "${(prefs.pitch * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = prefs.pitch,
                            onValueChange = onPitchChange,
                            valueRange = 0.55f..1.4f,
                            modifier = Modifier.testTag("pitch_slider")
                        )
                    }

                    // Speech rate slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.speedLabel, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "${(prefs.speechRate * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = prefs.speechRate,
                            onValueChange = onRateChange,
                            valueRange = 0.6f..1.4f,
                            modifier = Modifier.testTag("speed_slider")
                        )
                    }

                    // JARVIS Pro Chime toggle + Dedicated Test Tone button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.chimeToggle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                strings.chimeSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.jarvisChimeEnabled,
                            onCheckedChange = onChimeToggle,
                            modifier = Modifier.testTag("chime_switch")
                        )
                    }

                    FilledTonalButton(
                        onClick = onTestJarvisTone,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_jarvis_tone_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.testToneButton)
                    }

                    // Formal prefix editor
                    Text(strings.formalPrefixLabel, style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = mrPrefix,
                            onValueChange = {
                                mrPrefix = it
                                onPrefixesChange(it, enPrefix)
                            },
                            label = { Text("मराठी") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = enPrefix,
                            onValueChange = {
                                enPrefix = it
                                onPrefixesChange(mrPrefix, it)
                            },
                            label = { Text("English") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Installed Offline Device Voices (All Marathi, Devanagari & English voices — Male sorted first!)
        item(key = "installed_voices") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.installedVoicesTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        IconButton(
                            onClick = onRefreshVoices,
                            modifier = Modifier.testTag("refresh_voices_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh voices")
                        }
                    }

                    // Open Android TTS Voice Pack Manager so user can download offline Male voices if not preinstalled
                    OutlinedButton(
                        onClick = {
                            val ttsSettingsIntent = Intent("com.android.settings.TTS_SETTINGS")
                            runCatching { context.startActivity(ttsSettingsIntent) }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("download_tts_voices_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.downloadMoreVoices)
                    }

                    if (marathiAndDevanagariVoices.isEmpty() && englishVoices.isEmpty()) {
                        Text(
                            text = strings.noVoicesFound,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (marathiAndDevanagariVoices.isNotEmpty()) {
                        Text(
                            text = strings.marathiVoicesLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        marathiAndDevanagariVoices.forEach { voice ->
                            val selected = prefs.selectedMarathiVoiceName == voice.name
                            VoiceOptionRow(
                                label = voice.displayName,
                                selected = selected,
                                onClick = { onSelectAndSpeakMarathiVoice(voice.name) }
                            )
                        }
                    }

                    if (englishVoices.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.englishVoicesLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        englishVoices.take(16).forEach { voice ->
                            val selected = prefs.selectedEnglishVoiceName == voice.name
                            VoiceOptionRow(
                                label = voice.displayName,
                                selected = selected,
                                onClick = { onSelectAndSpeakEnglishVoice(voice.name) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        } else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (selected) Icons.Default.Check else Icons.Default.VolumeUp,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
