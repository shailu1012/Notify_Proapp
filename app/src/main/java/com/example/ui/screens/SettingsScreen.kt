package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppUiLanguage
import com.example.data.ThemePreference
import com.example.ui.NotifyProUiState
import com.example.ui.strings.UiStrings
import com.example.ui.strings.UiTextProvider

@Composable
fun SettingsScreen(
    state: NotifyProUiState,
    strings: UiStrings,
    hasNotificationPermission: Boolean,
    hasExactAlarmPermission: Boolean,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectUiLanguage: (AppUiLanguage) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onBannerChange: (Boolean) -> Unit,
    onVibrateChange: (Boolean) -> Unit,
    onDefaultLeadChange: (Int) -> Unit,
    onDefaultSnoozeChange: (Int) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Dark Mode & AMOLED Battery Saver
        item(key = "battery_theme") {
            SettingsCard(
                title = strings.batteryThemeSection,
                icon = Icons.Default.BatterySaver
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ThemePreference.entries) { theme ->
                        FilterChip(
                            selected = prefs.themePreference == theme,
                            onClick = { onSelectTheme(theme) },
                            label = { Text(UiTextProvider.themeLabel(theme, prefs.appUiLanguage)) },
                            leadingIcon = if (theme == ThemePreference.AMOLED || theme == ThemePreference.DARK) {
                                { Icon(Icons.Default.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier.testTag("theme_chip_${theme.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 2. App Language (Marathi / English)
        item(key = "app_language") {
            SettingsCard(
                title = strings.appLanguageSection,
                icon = Icons.Default.Language
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = prefs.appUiLanguage == AppUiLanguage.MARATHI,
                        onClick = { onSelectUiLanguage(AppUiLanguage.MARATHI) },
                        label = { Text("मराठी (Marathi)") },
                        modifier = Modifier.testTag("ui_lang_marathi")
                    )
                    FilterChip(
                        selected = prefs.appUiLanguage == AppUiLanguage.ENGLISH,
                        onClick = { onSelectUiLanguage(AppUiLanguage.ENGLISH) },
                        label = { Text("English") },
                        modifier = Modifier.testTag("ui_lang_english")
                    )
                }
            }
        }

        // 3. Reminder & Notification Banner Controls
        item(key = "alert_controls") {
            SettingsCard(
                title = strings.alertsSection,
                icon = Icons.Default.NotificationsActive
            ) {
                SettingToggleRow(
                    label = strings.autoSpeakToggle,
                    checked = prefs.autoSpeakOnAlarm,
                    onCheckedChange = onAutoSpeakChange,
                    testTag = "setting_autospeak_switch"
                )
                SettingToggleRow(
                    label = strings.bannerToggle,
                    checked = prefs.notificationBannerEnabled,
                    onCheckedChange = onBannerChange,
                    testTag = "setting_banner_switch"
                )
                SettingToggleRow(
                    label = strings.vibrateToggle,
                    checked = prefs.vibrateOnAlert,
                    onCheckedChange = onVibrateChange,
                    testTag = "setting_vibrate_switch"
                )

                Text(strings.defaultLeadLabel, style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(0, 5, 10, 15, 30)) { mins ->
                        FilterChip(
                            selected = prefs.defaultLeadMinutes == mins,
                            onClick = { onDefaultLeadChange(mins) },
                            label = {
                                Text(if (mins == 0) strings.onTime else "$mins ${strings.minsBeforeSuffix}")
                            }
                        )
                    }
                }

                Text(strings.defaultSnoozeLabel, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15).forEach { mins ->
                        FilterChip(
                            selected = prefs.defaultSnoozeMinutes == mins,
                            onClick = { onDefaultSnoozeChange(mins) },
                            label = { Text("$mins min") }
                        )
                    }
                }
            }
        }

        // 4. Permissions Status
        item(key = "permissions") {
            SettingsCard(
                title = strings.permissionsSection,
                icon = Icons.Default.Security
            ) {
                PermissionStatusRow(
                    granted = hasNotificationPermission,
                    label = if (hasNotificationPermission) strings.notifPermGranted else strings.notifPermNeeded,
                    actionLabel = strings.grantAction,
                    onAction = onRequestNotificationPermission,
                    testTag = "grant_notification_perm_button"
                )
                PermissionStatusRow(
                    granted = hasExactAlarmPermission,
                    label = if (hasExactAlarmPermission) strings.exactAlarmGranted else strings.exactAlarmNeeded,
                    actionLabel = strings.openSettingsAction,
                    onAction = onOpenExactAlarmSettings,
                    testTag = "open_exact_alarm_settings_button"
                )
            }
        }

        // 5. Offline Local Storage Summary
        item(key = "offline_storage") {
            val completedCount = state.reminders.count { it.isCompleted }
            SettingsCard(
                title = strings.offlineStorageSection,
                icon = Icons.Default.Storage
            ) {
                Text(
                    text = "${strings.savedOfflineCount} (${state.reminders.size})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (completedCount > 0) {
                    OutlinedButton(
                        onClick = onClearCompleted,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("clear_completed_button")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${strings.clearCompleted} ($completedCount)")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PermissionStatusRow(
    granted: Boolean,
    label: String,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (!granted) {
            FilledTonalButton(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag(testTag)
            ) {
                Text(actionLabel)
            }
        }
    }
}
