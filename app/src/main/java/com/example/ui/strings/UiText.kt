package com.example.ui.strings

import com.example.data.AppUiLanguage
import com.example.data.RepeatMode
import com.example.data.ThemePreference
import com.example.data.VoiceLanguageMode
import com.example.data.VoiceStyleProfile

data class UiStrings(
    val appTitle: String,
    val offlineBadge: String,
    val tabReminders: String,
    val tabVoiceLab: String,
    val tabSettings: String,
    val jarvisReady: String,
    val jarvisSpeaking: String,
    val nextReminderLabel: String,
    val noUpcomingReminder: String,
    val speakBriefing: String,
    val stopSpeaking: String,
    val voiceCommand: String,
    val filterAll: String,
    val filterToday: String,
    val filterActive: String,
    val filterDone: String,
    val addReminder: String,
    val editReminder: String,
    val emptyTitle: String,
    val emptySubtitle: String,
    val trySchoolExample: String,
    val tryEnglishExample: String,
    val schoolExampleTitle: String,
    val schoolExampleMessage: String,
    val englishExampleTitle: String,
    val englishExampleMessage: String,
    val fieldTitle: String,
    val fieldTitleHint: String,
    val fieldMessage: String,
    val fieldMessageHint: String,
    val selectDate: String,
    val selectTime: String,
    val todayChip: String,
    val tomorrowChip: String,
    val inOneMinChip: String,
    val inTenMinChip: String,
    val leadNoticeLabel: String,
    val onTime: String,
    val minsBeforeSuffix: String,
    val repeatLabel: String,
    val voiceLangLabel: String,
    val jarvisPrefixToggle: String,
    val jarvisPrefixSub: String,
    val save: String,
    val cancel: String,
    val previewVoice: String,
    val voiceStudioTitle: String,
    val voiceProfileLabel: String,
    val jarvisProfileTitle: String,
    val jarvisProfileDesc: String,
    val naturalProfileTitle: String,
    val naturalProfileDesc: String,
    val clearProfileTitle: String,
    val clearProfileDesc: String,
    val pitchLabel: String,
    val speedLabel: String,
    val chimeToggle: String,
    val chimeSub: String,
    val installedVoicesTitle: String,
    val marathiVoicesLabel: String,
    val englishVoicesLabel: String,
    val noVoicesFound: String,
    val messageReaderTitle: String,
    val messageReaderHint: String,
    val speakNow: String,
    val testBanner: String,
    val settingsTitle: String,
    val batteryThemeSection: String,
    val appLanguageSection: String,
    val alertsSection: String,
    val autoSpeakToggle: String,
    val bannerToggle: String,
    val vibrateToggle: String,
    val defaultLeadLabel: String,
    val defaultSnoozeLabel: String,
    val permissionsSection: String,
    val notifPermGranted: String,
    val notifPermNeeded: String,
    val exactAlarmGranted: String,
    val exactAlarmNeeded: String,
    val grantAction: String,
    val openSettingsAction: String,
    val offlineStorageSection: String,
    val savedOfflineCount: String,
    val clearCompleted: String,
    val voiceCommandsTitle: String,
    val listeningNow: String,
    val tapMicToSpeak: String,
    val voiceCmdSubtitle: String,
    val trySayingLabel: String,
    val executeCommand: String,
    val typeCommandHint: String,
    val micPermissionNeeded: String,
    val replay: String,
    val snooze: String,
    val dismiss: String,
    val markDone: String,
    val delete: String,
    val formalPrefixLabel: String,
    val voiceGenderLabel: String,
    val maleVoiceOption: String,
    val femaleVoiceOption: String,
    val testToneButton: String,
    val downloadMoreVoices: String
)

object UiTextProvider {
    fun get(language: AppUiLanguage): UiStrings = when (language) {
        AppUiLanguage.MARATHI -> MarathiStrings
        AppUiLanguage.ENGLISH -> EnglishStrings
    }

    fun repeatLabel(mode: RepeatMode, lang: AppUiLanguage): String = when (lang) {
        AppUiLanguage.MARATHI -> when (mode) {
            RepeatMode.ONCE -> "एकदाच"
            RepeatMode.DAILY -> "दररोज"
            RepeatMode.WEEKDAYS -> "सोम–शुक्र"
            RepeatMode.WEEKLY -> "साप्ताहिक"
        }
        AppUiLanguage.ENGLISH -> when (mode) {
            RepeatMode.ONCE -> "Once"
            RepeatMode.DAILY -> "Daily"
            RepeatMode.WEEKDAYS -> "Mon–Fri"
            RepeatMode.WEEKLY -> "Weekly"
        }
    }

    fun voiceLangLabel(mode: VoiceLanguageMode, lang: AppUiLanguage): String = when (lang) {
        AppUiLanguage.MARATHI -> when (mode) {
            VoiceLanguageMode.AUTO -> "ऑटो (मराठी + EN)"
            VoiceLanguageMode.MARATHI -> "मराठी"
            VoiceLanguageMode.ENGLISH -> "English"
        }
        AppUiLanguage.ENGLISH -> when (mode) {
            VoiceLanguageMode.AUTO -> "Auto (MR + EN)"
            VoiceLanguageMode.MARATHI -> "Marathi"
            VoiceLanguageMode.ENGLISH -> "English"
        }
    }

    fun themeLabel(pref: ThemePreference, lang: AppUiLanguage): String = when (lang) {
        AppUiLanguage.MARATHI -> when (pref) {
            ThemePreference.DARK -> "डार्क मोड"
            ThemePreference.AMOLED -> "AMOLED बॅटरी सेव्हर"
            ThemePreference.LIGHT -> "लाईट मोड"
            ThemePreference.SYSTEM -> "सिस्टम"
        }
        AppUiLanguage.ENGLISH -> when (pref) {
            ThemePreference.DARK -> "Dark Mode"
            ThemePreference.AMOLED -> "AMOLED Saver"
            ThemePreference.LIGHT -> "Light Mode"
            ThemePreference.SYSTEM -> "System"
        }
    }

    fun profileLabel(profile: VoiceStyleProfile, lang: AppUiLanguage): String = when (lang) {
        AppUiLanguage.MARATHI -> when (profile) {
            VoiceStyleProfile.JARVIS -> "JARVIS मोड"
            VoiceStyleProfile.NATURAL -> "नैसर्गिक आवाज"
            VoiceStyleProfile.CLEAR_SLOW -> "स्पष्ट व शांत"
        }
        AppUiLanguage.ENGLISH -> when (profile) {
            VoiceStyleProfile.JARVIS -> "JARVIS Mode"
            VoiceStyleProfile.NATURAL -> "Natural"
            VoiceStyleProfile.CLEAR_SLOW -> "Clear & Slow"
        }
    }

    private val MarathiStrings = UiStrings(
        appTitle = "Notify Pro",
        offlineBadge = "100% ऑफलाईन",
        tabReminders = "रिमाइंडर",
        tabVoiceLab = "आवाज स्टुडिओ",
        tabSettings = "सेटिंग्ज",
        jarvisReady = "JARVIS व्हॉईस सज्ज",
        jarvisSpeaking = "बोलत आहे...",
        nextReminderLabel = "पुढील रिमाइंडर",
        noUpcomingReminder = "कोणताही सक्रिय रिमाइंडर नाही",
        speakBriefing = "ब्रीफिंग ऐका",
        stopSpeaking = "थांबवा",
        voiceCommand = "आवाज कमांड",
        filterAll = "सर्व",
        filterToday = "आज",
        filterActive = "सक्रिय",
        filterDone = "पूर्ण",
        addReminder = "नवीन रिमाइंडर",
        editReminder = "रिमाइंडर बदला",
        emptyTitle = "तुमचा पहिला व्हॉईस रिमाइंडर सेट करा",
        emptySubtitle = "ठरलेल्या दिवशी आणि वेळेला Notify Pro स्वतः मराठी किंवा English मध्ये बोलून आठवण करेल.",
        trySchoolExample = "मराठी नमुना जोडा",
        tryEnglishExample = "English नमुना जोडा",
        schoolExampleTitle = "महत्त्वाची मीटिंग",
        schoolExampleMessage = "सर, नमस्कार आपले कोणते reminder सेट करायचे आहे का?",
        englishExampleTitle = "Evening Medicine Briefing",
        englishExampleMessage = "Sir, please remember to take your evening vitamins and drink a glass of water.",
        fieldTitle = "शीर्षक (Title)",
        fieldTitleHint = "उदा. महत्त्वाची मीटिंग",
        fieldMessage = "बोलून सांगायचा संदेश (मराठी / English)",
        fieldMessageHint = "सर, नमस्कार आपले कोणते reminder सेट करायचे आहे का?",
        selectDate = "तारीख",
        selectTime = "वेळ",
        todayChip = "आज",
        tomorrowChip = "उद्या",
        inOneMinChip = "+1 मि. (टेस्ट)",
        inTenMinChip = "+10 मि.",
        leadNoticeLabel = "वेळेआधी सूचना",
        onTime = "वेळेवर",
        minsBeforeSuffix = "मि. आधी",
        repeatLabel = "पुनरावृत्ती",
        voiceLangLabel = "बोलण्याची भाषा",
        jarvisPrefixToggle = "JARVIS संबोधन (\"सर, ...\")",
        jarvisPrefixSub = "संदेशापूर्वी आदरयुक्त संबोधन जोडा",
        save = "ऑफलाईन सेव्ह करा",
        cancel = "रद्द करा",
        previewVoice = "आवाज ऐका",
        voiceStudioTitle = "आवाज व भाषा स्टुडिओ",
        voiceProfileLabel = "व्हॉईस मोड निवडा",
        jarvisProfileTitle = "JARVIS मोड",
        jarvisProfileDesc = "गंभीर, स्पष्ट, प्रोफेशनल चाईम टोन व 'सर' संबोधनासह",
        naturalProfileTitle = "नैसर्गिक आवाज",
        naturalProfileDesc = "सामान्य वेग आणि नैसर्गिक स्वर",
        clearProfileTitle = "स्पष्ट व शांत",
        clearProfileDesc = "मराठी व English साठी संथ आणि स्पष्ट उच्चार",
        pitchLabel = "आवाजाची उंची (Pitch)",
        speedLabel = "बोलण्याचा वेग (Speed)",
        chimeToggle = "JARVIS प्रोफेशनल टोन",
        chimeSub = "बोलण्यापूर्वी स्पष्ट साय-फाय अलर्ट चाईम वाजवा",
        installedVoicesTitle = "डिव्हाईसवरील ऑफलाईन आवाज",
        marathiVoicesLabel = "मराठी व देवनागरी आवाज (Male / Female)",
        englishVoicesLabel = "English आवाज",
        noVoicesFound = "सिस्टम TTS आवाज लोड होत आहेत...",
        messageReaderTitle = "मराठी व English संदेश वाचक",
        messageReaderHint = "कोणताही मराठी किंवा English संदेश येथे लिहा किंवा पेस्ट करा...",
        speakNow = "आत्ता ऐका",
        testBanner = "बॅनर तपासा",
        settingsTitle = "सेटिंग्ज व बॅटरी बचत",
        batteryThemeSection = "डार्क मोड व बॅटरी बचत",
        appLanguageSection = "अ‍ॅपची भाषा",
        alertsSection = "रिमाइंडर व बॅनर सेटिंग्ज",
        autoSpeakToggle = "वेळेवर आपोआप बोलून सांगा",
        bannerToggle = "नोटिफिकेशन बॅनर दाखवा",
        vibrateToggle = "सूचनेसोबत व्हायब्रेशन",
        defaultLeadLabel = "डीफॉल्ट आगाऊ सूचना",
        defaultSnoozeLabel = "स्नूझ कालावधी",
        permissionsSection = "सिस्टम परवानग्या",
        notifPermGranted = "नोटिफिकेशन बॅनर सुरू आहे",
        notifPermNeeded = "नोटिफिकेशन परवानगी आवश्यक आहे",
        exactAlarmGranted = "अचूक वेळेचा अलार्म सुरू आहे",
        exactAlarmNeeded = "अचूक अलार्म परवानगी सुरू करा",
        grantAction = "परवानगी द्या",
        openSettingsAction = "सेटिंग उघडा",
        offlineStorageSection = "ऑफलाईन डेटा स्टोरेज",
        savedOfflineCount = "तुमचे सर्व रिमाइंडर्स फोनमध्ये सुरक्षितपणे ऑफलाईन सेव्ह आहेत",
        clearCompleted = "पूर्ण झालेले काढा",
        voiceCommandsTitle = "व्हॉईस कमांड्स (मराठी / EN)",
        listeningNow = "ऐकत आहे... बोला",
        tapMicToSpeak = "बोलण्यासाठी माईकवर टॅप करा",
        voiceCmdSubtitle = "फक्त बोलून रिमाइंडर सेट करा, ब्रीफिंग ऐका किंवा डार्क मोड बदला",
        trySayingLabel = "हे बोलून पहा किंवा टॅप करा:",
        executeCommand = "कमांड चालवा",
        typeCommandHint = "किंवा कमांड येथे टाइप करा...",
        micPermissionNeeded = "व्हॉईस कमांडसाठी मायक्रोफोन परवानगी द्या",
        replay = "पुन्हा ऐका",
        snooze = "स्नूझ",
        dismiss = "बंद करा",
        markDone = "पूर्ण",
        delete = "काढा",
        formalPrefixLabel = "संबोधन (मराठी / English)",
        voiceGenderLabel = "आवाजाचा प्रकार (Male / Female)",
        maleVoiceOption = "पुरुष (Male JARVIS)",
        femaleVoiceOption = "स्त्री (Female)",
        testToneButton = "टोन ऐका",
        downloadMoreVoices = "अधिक Male/Marathi आवाज डाउनलोड करा"
    )

    private val EnglishStrings = UiStrings(
        appTitle = "Notify Pro",
        offlineBadge = "100% Offline",
        tabReminders = "Reminders",
        tabVoiceLab = "Voice Studio",
        tabSettings = "Settings",
        jarvisReady = "JARVIS Voice Online",
        jarvisSpeaking = "Speaking...",
        nextReminderLabel = "Next Scheduled Alert",
        noUpcomingReminder = "No active reminders scheduled",
        speakBriefing = "Speak Briefing",
        stopSpeaking = "Stop",
        voiceCommand = "Voice Command",
        filterAll = "All",
        filterToday = "Today",
        filterActive = "Active",
        filterDone = "Done",
        addReminder = "New Reminder",
        editReminder = "Edit Reminder",
        emptyTitle = "Schedule Your First Voice Alert",
        emptySubtitle = "Notify Pro speaks your exact Marathi or English message right on time — completely offline.",
        trySchoolExample = "Add Marathi Sample",
        tryEnglishExample = "Add English Sample",
        schoolExampleTitle = "Important Meeting",
        schoolExampleMessage = "सर, नमस्कार आपले कोणते reminder सेट करायचे आहे का?",
        englishExampleTitle = "Evening Medicine Briefing",
        englishExampleMessage = "Sir, please remember to take your evening vitamins and drink a glass of water.",
        fieldTitle = "Title",
        fieldTitleHint = "e.g., Important Meeting",
        fieldMessage = "Spoken Message (Marathi / English)",
        fieldMessageHint = "सर, नमस्कार आपले कोणते reminder सेट करायचे आहे का?",
        selectDate = "Date",
        selectTime = "Time",
        todayChip = "Today",
        tomorrowChip = "Tomorrow",
        inOneMinChip = "+1 Min (Test)",
        inTenMinChip = "+10 Min",
        leadNoticeLabel = "Advance Alert",
        onTime = "On Time",
        minsBeforeSuffix = "min early",
        repeatLabel = "Repeat",
        voiceLangLabel = "Speech Language",
        jarvisPrefixToggle = "JARVIS Salutation (\"Sir, ...\")",
        jarvisPrefixSub = "Prepend formal greeting before speaking",
        save = "Save Offline",
        cancel = "Cancel",
        previewVoice = "Test Voice",
        voiceStudioTitle = "Voice & Language Studio",
        voiceProfileLabel = "Voice Profile",
        jarvisProfileTitle = "JARVIS Mode",
        jarvisProfileDesc = "Deep, crisp cadence with pro chime & formal greeting",
        naturalProfileTitle = "Natural Assistant",
        naturalProfileDesc = "Balanced everyday tone and speed",
        clearProfileTitle = "Clear & Measured",
        clearProfileDesc = "Slower, ultra-clear pronunciation for Marathi & English",
        pitchLabel = "Voice Pitch",
        speedLabel = "Speech Rate",
        chimeToggle = "JARVIS Pro Alert Tone",
        chimeSub = "Play crisp futuristic harmonic chime before speaking",
        installedVoicesTitle = "On-Device Offline Voices",
        marathiVoicesLabel = "Marathi & Devanagari Voices (Male / Female)",
        englishVoicesLabel = "English Voices",
        noVoicesFound = "Loading system TTS voices...",
        messageReaderTitle = "Marathi & English Message Reader",
        messageReaderHint = "Type or paste any Marathi or English text to hear it read aloud...",
        speakNow = "Speak Now",
        testBanner = "Test Banner",
        settingsTitle = "Settings & Battery",
        batteryThemeSection = "Dark Mode & Battery Saver",
        appLanguageSection = "Interface Language",
        alertsSection = "Alert & Banner Controls",
        autoSpeakToggle = "Auto-speak at scheduled time",
        bannerToggle = "Show heads-up notification banner",
        vibrateToggle = "Vibrate on reminder alert",
        defaultLeadLabel = "Default Advance Notice",
        defaultSnoozeLabel = "Default Snooze",
        permissionsSection = "System Permissions",
        notifPermGranted = "Notification banners enabled",
        notifPermNeeded = "Notification permission required",
        exactAlarmGranted = "Exact alarm scheduling enabled",
        exactAlarmNeeded = "Allow exact alarms for on-time speech",
        grantAction = "Grant",
        openSettingsAction = "Open Settings",
        offlineStorageSection = "Offline Local Storage",
        savedOfflineCount = "All reminders are stored locally on your device in Room SQLite",
        clearCompleted = "Clear Completed",
        voiceCommandsTitle = "Offline Voice Commands",
        listeningNow = "Listening... speak now",
        tapMicToSpeak = "Tap microphone to speak",
        voiceCmdSubtitle = "Create reminders, hear briefings, or toggle Dark Mode by voice",
        trySayingLabel = "Try saying or tap a command:",
        executeCommand = "Run Command",
        typeCommandHint = "Or type a command in Marathi / English...",
        micPermissionNeeded = "Grant microphone permission for voice commands",
        replay = "Replay",
        snooze = "Snooze",
        dismiss = "Dismiss",
        markDone = "Done",
        delete = "Delete",
        formalPrefixLabel = "Salutation (Marathi / English)",
        voiceGenderLabel = "Voice Gender (Male / Female)",
        maleVoiceOption = "Male (JARVIS)",
        femaleVoiceOption = "Female",
        testToneButton = "Test Tone",
        downloadMoreVoices = "Download More Male / Marathi Voices"
    )
}
