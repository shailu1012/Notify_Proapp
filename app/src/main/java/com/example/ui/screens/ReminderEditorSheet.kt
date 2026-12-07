package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppUiLanguage
import com.example.data.ReminderEntity
import com.example.data.RepeatMode
import com.example.data.VoiceLanguageMode
import com.example.ui.strings.UiStrings
import com.example.ui.strings.UiTextProvider
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderEditorSheet(
    existingReminder: ReminderEntity?,
    defaultLeadMinutes: Int,
    uiLanguage: AppUiLanguage,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onPreviewSpeech: (String, VoiceLanguageMode, Boolean, Int) -> Unit,
    onSave: (
        existingId: Long,
        title: String,
        spokenMessage: String,
        scheduledTimeMillis: Long,
        leadMinutes: Int,
        repeatMode: RepeatMode,
        languageMode: VoiceLanguageMode,
        useJarvisPrefix: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialTime = remember(existingReminder) {
        existingReminder?.scheduledTimeMillis ?: (System.currentTimeMillis() + 15 * 60_000L)
    }

    var title by remember(existingReminder) { mutableStateOf(existingReminder?.title.orEmpty()) }
    var spokenMessage by remember(existingReminder) { mutableStateOf(existingReminder?.spokenMessage.orEmpty()) }
    var scheduledMillis by remember(existingReminder) { mutableLongStateOf(initialTime) }
    var leadMinutes by remember(existingReminder) {
        mutableIntStateOf(existingReminder?.leadMinutes ?: defaultLeadMinutes)
    }
    var repeatMode by remember(existingReminder) {
        mutableStateOf(RepeatMode.fromCode(existingReminder?.repeatMode ?: RepeatMode.ONCE.code))
    }
    var languageMode by remember(existingReminder) {
        mutableStateOf(VoiceLanguageMode.fromCode(existingReminder?.languageMode ?: VoiceLanguageMode.AUTO.code))
    }
    var useJarvisPrefix by remember(existingReminder) {
        mutableStateOf(existingReminder?.useJarvisPrefix ?: true)
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val dateFmt = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existingReminder == null) strings.addReminder else strings.editReminder,
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(strings.fieldTitle) },
                placeholder = { Text(strings.fieldTitleHint) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input")
            )

            OutlinedTextField(
                value = spokenMessage,
                onValueChange = { spokenMessage = it },
                label = { Text(strings.fieldMessage) },
                placeholder = { Text(strings.fieldMessageHint) },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_message_input")
            )

            // Quick date & time shortcuts
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = {
                            scheduledMillis = System.currentTimeMillis() + 65_000L
                            leadMinutes = 0
                        },
                        label = { Text(strings.inOneMinChip) },
                        modifier = Modifier.testTag("quick_time_1min")
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = {
                            scheduledMillis = System.currentTimeMillis() + 10 * 60_000L
                            leadMinutes = 0
                        },
                        label = { Text(strings.inTenMinChip) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                            val today = Calendar.getInstance()
                            cal.set(Calendar.YEAR, today.get(Calendar.YEAR))
                            cal.set(Calendar.DAY_OF_YEAR, today.get(Calendar.DAY_OF_YEAR))
                            scheduledMillis = cal.timeInMillis
                        },
                        label = { Text(strings.todayChip) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                            val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
                            cal.set(Calendar.YEAR, tomorrow.get(Calendar.YEAR))
                            cal.set(Calendar.DAY_OF_YEAR, tomorrow.get(Calendar.DAY_OF_YEAR))
                            scheduledMillis = cal.timeInMillis
                        },
                        label = { Text(strings.tomorrowChip) }
                    )
                }
            }

            // Date & Time Picker Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_date_button")
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(dateFmt.format(Date(scheduledMillis)), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_time_button")
                ) {
                    Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(timeFmt.format(Date(scheduledMillis)), maxLines = 1)
                }
            }

            // Advance lead time chips
            Text(strings.leadNoticeLabel, style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(0, 5, 10, 15, 30)) { mins ->
                    FilterChip(
                        selected = leadMinutes == mins,
                        onClick = { leadMinutes = mins },
                        label = {
                            Text(if (mins == 0) strings.onTime else "$mins ${strings.minsBeforeSuffix}")
                        }
                    )
                }
            }

            // Repeat mode
            Text(strings.repeatLabel, style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RepeatMode.entries) { mode ->
                    FilterChip(
                        selected = repeatMode == mode,
                        onClick = { repeatMode = mode },
                        label = { Text(UiTextProvider.repeatLabel(mode, uiLanguage)) }
                    )
                }
            }

            // Speech language
            Text(strings.voiceLangLabel, style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VoiceLanguageMode.entries) { mode ->
                    FilterChip(
                        selected = languageMode == mode,
                        onClick = { languageMode = mode },
                        label = { Text(UiTextProvider.voiceLangLabel(mode, uiLanguage)) }
                    )
                }
            }

            // JARVIS Prefix toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.jarvisPrefixToggle, style = MaterialTheme.typography.titleSmall)
                    Text(
                        strings.jarvisPrefixSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = useJarvisPrefix,
                    onCheckedChange = { useJarvisPrefix = it }
                )
            }

            // Preview + Save buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val previewMsg = spokenMessage.ifBlank { title.ifBlank { strings.schoolExampleMessage } }
                        onPreviewSpeech(previewMsg, languageMode, useJarvisPrefix, leadMinutes)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("editor_preview_voice_button")
                ) {
                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.previewVoice)
                }

                Button(
                    onClick = {
                        val finalMsg = spokenMessage.ifBlank { title }
                        if (finalMsg.isNotBlank()) {
                            onSave(
                                existingReminder?.id ?: 0L,
                                title,
                                finalMsg,
                                scheduledMillis,
                                leadMinutes,
                                repeatMode,
                                languageMode,
                                useJarvisPrefix
                            )
                            onDismiss()
                        }
                    },
                    enabled = title.isNotBlank() || spokenMessage.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_save_button")
                ) {
                    Text(strings.save)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = scheduledMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val picked = datePickerState.selectedDateMillis
                    if (picked != null) {
                        val pickedCal = Calendar.getInstance().apply { timeInMillis = picked }
                        val currentCal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                        currentCal.set(Calendar.YEAR, pickedCal.get(Calendar.YEAR))
                        currentCal.set(Calendar.MONTH, pickedCal.get(Calendar.MONTH))
                        currentCal.set(Calendar.DAY_OF_MONTH, pickedCal.get(Calendar.DAY_OF_MONTH))
                        scheduledMillis = currentCal.timeInMillis
                    }
                    showDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
        val timePickerState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val updated = Calendar.getInstance().apply {
                        timeInMillis = scheduledMillis
                        set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                        set(Calendar.MINUTE, timePickerState.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    scheduledMillis = updated.timeInMillis
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(strings.cancel) }
            },
            text = { TimePicker(state = timePickerState) }
        )
    }
}
