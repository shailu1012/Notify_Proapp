package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.ReminderNotificationHelper
import com.example.data.AppUiLanguage
import com.example.data.ReminderEntity
import com.example.data.ThemePreference
import com.example.ui.NotifyProViewModel
import com.example.ui.components.LiveNotificationBannerOverlay
import com.example.ui.components.OfflineBadgePill
import com.example.ui.screens.ReminderEditorSheet
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceCommandSheet
import com.example.ui.screens.VoiceLabScreen
import com.example.ui.strings.UiTextProvider
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.NotifyProTheme

enum class NotifyProTab { REMINDERS, VOICE_LAB, SETTINGS }

class MainActivity : ComponentActivity() {

    private val viewModel: NotifyProViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            NotifyProTheme(themePreference = state.preferences.themePreference) {
                NotifyProAppShell(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotifyProAppShell(viewModel: NotifyProViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(state.preferences.appUiLanguage) {
        UiTextProvider.get(state.preferences.appUiLanguage)
    }

    var currentTab by rememberSaveable { mutableStateOf(NotifyProTab.REMINDERS) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }
    var showVoiceCommandSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    var hasNotifPermission by remember {
        mutableStateOf(ReminderNotificationHelper.hasNotificationPermission(context))
    }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasExactAlarmPerm by remember {
        mutableStateOf(viewModel.canScheduleExactAlarms())
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
    }

    // Request notification permission politely on first launch for Android 13+
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(state.lastCommandFeedback) {
        val msg = state.lastCommandFeedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    // Back press from secondary tabs returns to Home Reminders tab
    BackHandler(enabled = currentTab != NotifyProTab.REMINDERS) {
        currentTab = NotifyProTab.REMINDERS
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        val navItems = listOf(
            Triple(NotifyProTab.REMINDERS, strings.tabReminders, Icons.Filled.NotificationsActive to Icons.Outlined.Notifications),
            Triple(NotifyProTab.VOICE_LAB, strings.tabVoiceLab, Icons.Filled.GraphicEq to Icons.Outlined.GraphicEq),
            Triple(NotifyProTab.SETTINGS, strings.tabSettings, Icons.Filled.Settings to Icons.Outlined.Settings)
        )

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = DisplayFontFamily
                            )
                            OfflineBadgePill(label = strings.offlineBadge)
                        }
                    },
                    actions = {
                        // Quick Marathi / EN UI Toggle
                        Surface(
                            onClick = { viewModel.toggleUiLanguage() },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("quick_lang_toggle")
                        ) {
                            Text(
                                text = if (state.preferences.appUiLanguage == AppUiLanguage.MARATHI) "EN" else "मराठी",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        // Quick Dark / AMOLED Battery Saver Toggle
                        IconButton(
                            onClick = { viewModel.cycleDarkBatteryMode() },
                            modifier = Modifier.testTag("quick_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (state.preferences.themePreference == ThemePreference.LIGHT) {
                                    Icons.Default.LightMode
                                } else {
                                    Icons.Default.DarkMode
                                },
                                contentDescription = strings.batteryThemeSection,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentTab == NotifyProTab.REMINDERS) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SmallFloatingActionButton(
                            onClick = { showVoiceCommandSheet = true },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.testTag("fab_voice_command")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = strings.voiceCommand
                            )
                        }

                        ExtendedFloatingActionButton(
                            onClick = {
                                editingReminder = null
                                showEditorSheet = true
                            },
                            icon = { Icon(Icons.Default.Add, contentDescription = null) },
                            text = { Text(strings.addReminder) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                            modifier = Modifier.testTag("fab_add_reminder")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 700.dp)
                            .fillMaxWidth()
                    ) {
                        // Heads-up Live In-App Notification Banner Overlay
                        LiveNotificationBannerOverlay(
                            banner = state.activeBanner,
                            strings = strings,
                            onReplay = {
                                val b = state.activeBanner ?: return@LiveNotificationBannerOverlay
                                viewModel.speakCustomText(b.spokenMessage, usePrefix = false)
                            },
                            onSnooze = {
                                val b = state.activeBanner ?: return@LiveNotificationBannerOverlay
                                viewModel.snoozeReminder(b.reminderId, b.title, b.spokenMessage)
                            },
                            onDismiss = { viewModel.dismissLiveBanner() }
                        )

                        when (currentTab) {
                            NotifyProTab.REMINDERS -> {
                                RemindersScreen(
                                    state = state,
                                    strings = strings,
                                    onSelectFilter = viewModel::setFilter,
                                    onSpeakBriefing = viewModel::speakBriefing,
                                    onStopSpeaking = viewModel::stopSpeaking,
                                    onOpenVoiceCommand = { showVoiceCommandSheet = true },
                                    onAddExample = viewModel::createExampleReminder,
                                    onPlayReminder = viewModel::speakReminderNow,
                                    onToggleReminder = viewModel::toggleReminderEnabled,
                                    onEditReminder = { reminder ->
                                        editingReminder = reminder
                                        showEditorSheet = true
                                    },
                                    onDeleteReminder = viewModel::deleteReminder,
                                    onMarkDone = viewModel::markReminderDone
                                )
                            }

                            NotifyProTab.VOICE_LAB -> {
                                VoiceLabScreen(
                                    state = state,
                                    strings = strings,
                                    onSelectProfile = viewModel::setVoiceProfile,
                                    onSelectVoiceGender = viewModel::setVoiceGender,
                                    onSelectLanguageMode = viewModel::setVoiceLanguageMode,
                                    onPitchChange = viewModel::setPitch,
                                    onRateChange = viewModel::setSpeechRate,
                                    onChimeToggle = viewModel::setJarvisChime,
                                    onTestJarvisTone = viewModel::playJarvisToneTest,
                                    onPrefixesChange = viewModel::setFormalPrefixes,
                                    onSelectAndSpeakMarathiVoice = viewModel::selectAndAuditionMarathiVoice,
                                    onSelectAndSpeakEnglishVoice = viewModel::selectAndAuditionEnglishVoice,
                                    onRefreshVoices = viewModel::refreshVoices,
                                    onSpeakText = { text -> viewModel.speakCustomText(text, usePrefix = false) },
                                    onStopSpeaking = viewModel::stopSpeaking,
                                    onTestBanner = viewModel::triggerTestBannerAndSpeech
                                )
                            }

                            NotifyProTab.SETTINGS -> {
                                SettingsScreen(
                                    state = state,
                                    strings = strings,
                                    hasNotificationPermission = hasNotifPermission,
                                    hasExactAlarmPermission = hasExactAlarmPerm,
                                    onSelectTheme = viewModel::setTheme,
                                    onSelectUiLanguage = viewModel::setAppUiLanguage,
                                    onAutoSpeakChange = viewModel::setAutoSpeak,
                                    onBannerChange = viewModel::setBannerEnabled,
                                    onVibrateChange = viewModel::setVibrate,
                                    onDefaultLeadChange = viewModel::setDefaultLeadMinutes,
                                    onDefaultSnoozeChange = viewModel::setDefaultSnoozeMinutes,
                                    onRequestNotificationPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    onOpenExactAlarmSettings = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                            runCatching { context.startActivity(intent) }
                                        }
                                        hasExactAlarmPerm = viewModel.canScheduleExactAlarms()
                                    },
                                    onClearCompleted = viewModel::clearCompletedReminders
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        ReminderEditorSheet(
            existingReminder = editingReminder,
            defaultLeadMinutes = state.preferences.defaultLeadMinutes,
            uiLanguage = state.preferences.appUiLanguage,
            strings = strings,
            onDismiss = {
                showEditorSheet = false
                editingReminder = null
            },
            onPreviewSpeech = { msg, lang, prefix, lead ->
                viewModel.speakCustomText(
                    text = msg,
                    languageModeOverride = lang,
                    usePrefix = prefix,
                    leadMinutes = lead
                )
            },
            onSave = { id, title, msg, millis, lead, repeat, lang, prefix ->
                viewModel.saveReminder(
                    existingId = id,
                    title = title,
                    spokenMessage = msg,
                    scheduledTimeMillis = millis,
                    leadMinutes = lead,
                    repeatMode = repeat,
                    languageMode = lang,
                    useJarvisPrefix = prefix
                )
            }
        )
    }

    if (showVoiceCommandSheet) {
        VoiceCommandSheet(
            strings = strings,
            hasMicPermission = hasMicPermission,
            onRequestMicPermission = {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onExecuteCommand = { cmd -> viewModel.executeVoiceCommand(cmd) },
            onDismiss = { showVoiceCommandSheet = false }
        )
    }
}
