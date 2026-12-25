package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.accessibility.RomioAppLauncher
import com.example.accessibility.ScreenControlBridge
import com.example.accessibility.ScreenControlResult
import com.example.auth.signOutUser
import com.example.data.AppLanguage
import com.example.data.ChatRepository
import com.example.data.LocalAppLanguage
import com.example.data.LocalCharacterAnimationEnabled
import com.example.data.PreferencesManager
import com.example.data.RomioCharacterProfile
import com.example.data.RomioCharacters
import com.example.data.RomioFeatureKey
import com.example.data.RomioFeatureSettings
import com.example.firebase.configureAppCheck
import com.example.ui.components.Clay3DButton
import com.example.ui.components.RomioBackdrop
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CharacterSelectionScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PendingChatAction
import com.example.ui.screens.PrivacyLockMode
import com.example.ui.screens.PrivacyLockScreen
import com.example.ui.screens.ScreenControlScreen
import com.example.ui.screens.SettingsDashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.theme.RomioTheme
import com.example.ui.theme.RomioThemeTokens
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.RomioViewModel
import com.example.voice.HindiVoiceCommand
import com.example.voice.HindiVoiceCommandHandler
import com.example.voice.VoiceController
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

enum class RomioTab(
    val labelHi: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("होम", "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    VOICE("वॉइस", "Voice", Icons.Rounded.Mic, Icons.Outlined.MicNone, "nav_voice"),
    CHAT("चैट", "Chat", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_chat"),
    HISTORY("पुरानी चैट", "History", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_history"),
    SETTINGS("सेटिंग्स", "Settings", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_settings");

    fun displayLabel(lang: AppLanguage): String = lang.pick(labelHi, labelEn)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge display and compose UI.
        enableEdgeToEdge()

        setContent {
            val prefs = remember { PreferencesManager(applicationContext) }
            val themeMode by prefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)
            val autoSpeak by prefs.autoSpeak.collectAsStateWithLifecycle(initialValue = false)
            val featureSettings by prefs.featureSettings.collectAsStateWithLifecycle(initialValue = RomioFeatureSettings())
            val selectedCharacter by prefs.selectedCharacter.collectAsStateWithLifecycle(initialValue = RomioCharacters.CUTE)
            val appLanguage by prefs.appLanguage.collectAsStateWithLifecycle(initialValue = AppLanguage.HI)
            val privacyLockEnabled by prefs.privacyLockEnabled.collectAsStateWithLifecycle(initialValue = false)
            val appScope = rememberCoroutineScope()

            var appUnlocked by rememberSaveable { mutableStateOf(false) }

            CompositionLocalProvider(
                LocalAppLanguage provides appLanguage,
                LocalCharacterAnimationEnabled provides featureSettings.characterAnimationEnabled
            ) {
                RomioTheme(themeMode = themeMode) {
                    if (privacyLockEnabled && !appUnlocked) {
                        PrivacyLockScreen(
                            mode = PrivacyLockMode.UNLOCK,
                            canCancel = false,
                            onVerifyPin = prefs::verifyPrivacyPin,
                            onSavePin = prefs::savePrivacyPin,
                            onDisableLock = prefs::clearPrivacyLock,
                            onUnlocked = { appUnlocked = true },
                            onCancel = {}
                        )
                    } else {
                        RomioAppContent(
                            prefs = prefs,
                            themeMode = themeMode,
                            autoSpeak = autoSpeak,
                            featureSettings = featureSettings,
                            selectedCharacter = selectedCharacter,
                            appLanguage = appLanguage,
                            privacyLockEnabled = privacyLockEnabled,
                            onThemeChange = { mode -> appScope.launch { prefs.setThemeMode(mode) } },
                            onAutoSpeakChange = { enabled -> appScope.launch { prefs.setAutoSpeak(enabled) } },
                            onLanguageChange = { lang -> appScope.launch { prefs.setAppLanguage(lang) } },
                            onCharacterSelect = { profile -> appScope.launch { prefs.setSelectedCharacter(profile.id) } },
                            onRequestRelock = { appUnlocked = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RomioAppContent(
    prefs: PreferencesManager,
    themeMode: ThemeMode,
    autoSpeak: Boolean,
    featureSettings: RomioFeatureSettings,
    selectedCharacter: RomioCharacterProfile,
    appLanguage: AppLanguage,
    privacyLockEnabled: Boolean,
    onThemeChange: (ThemeMode) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onCharacterSelect: (RomioCharacterProfile) -> Unit,
    onRequestRelock: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val user = currentUser!!
        val uid = user.uid
        key(uid) {
            AuthenticatedRomioShell(
                uid = uid,
                prefs = prefs,
                displayName = user.displayName.orEmpty(),
                email = user.email.orEmpty(),
                photoUrl = user.photoUrl?.toString(),
                themeMode = themeMode,
                autoSpeak = autoSpeak,
                featureSettings = featureSettings,
                selectedCharacter = selectedCharacter,
                appLanguage = appLanguage,
                privacyLockEnabled = privacyLockEnabled,
                onThemeChange = onThemeChange,
                onAutoSpeakChange = onAutoSpeakChange,
                onLanguageChange = onLanguageChange,
                onCharacterSelect = onCharacterSelect,
                onRequestRelock = onRequestRelock
            )
        }
    }
}

@Composable
private fun AuthenticatedRomioShell(
    uid: String,
    prefs: PreferencesManager,
    displayName: String,
    email: String,
    photoUrl: String?,
    themeMode: ThemeMode,
    autoSpeak: Boolean,
    featureSettings: RomioFeatureSettings,
    selectedCharacter: RomioCharacterProfile,
    appLanguage: AppLanguage,
    privacyLockEnabled: Boolean,
    onThemeChange: (ThemeMode) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onCharacterSelect: (RomioCharacterProfile) -> Unit,
    onRequestRelock: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: RomioViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                RomioViewModel(repository = ChatRepository(context.applicationContext))
            }
        }
    )

    val voiceController = remember(uid) { VoiceController(context.applicationContext) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val draftText by viewModel.draftText.collectAsStateWithLifecycle()
    val pendingAttachment by viewModel.pendingAttachment.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val transientError by viewModel.transientError.collectAsStateWithLifecycle()
    val lastCompletedReply by viewModel.lastCompletedReply.collectAsStateWithLifecycle()

    val isListening by voiceController.isListening.collectAsStateWithLifecycle()
    val rmsLevel by voiceController.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by voiceController.partialText.collectAsStateWithLifecycle()
    val voiceError by voiceController.voiceError.collectAsStateWithLifecycle()
    val speakingMessageId by voiceController.speakingMessageId.collectAsStateWithLifecycle()
    val isMuted by voiceController.isMuted.collectAsStateWithLifecycle()
    val screenControlStatus by ScreenControlBridge.status.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentTab by rememberSaveable { mutableStateOf(RomioTab.HOME) }
    var showCharacterPicker by rememberSaveable { mutableStateOf(false) }
    var showFeatureDashboard by rememberSaveable { mutableStateOf(false) }
    var showScreenControl by rememberSaveable { mutableStateOf(false) }
    var lockOverlayMode by remember { mutableStateOf<PrivacyLockMode?>(null) }
    var pendingChatAction by remember { mutableStateOf(PendingChatAction.NONE) }
    var autoStartVoiceScreen by remember { mutableStateOf(false) }
    var lastUserUtterance by rememberSaveable { mutableStateOf("") }
    var lastAssistantReply by rememberSaveable { mutableStateOf("") }

    // Re-check real Android Accessibility Service status whenever user returns from Settings.
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ScreenControlBridge.refreshOsStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Keep real ScreenControlBridge synchronized with explicit Settings Dashboard toggles.
    LaunchedEffect(
        featureSettings.fullPhoneControlEnabled,
        featureSettings.screenReadingEnabled,
        featureSettings.autoTapEnabled,
        featureSettings.autoScrollEnabled
    ) {
        ScreenControlBridge.syncPermissions(
            context = context,
            fullControlEnabled = featureSettings.fullPhoneControlEnabled,
            screenReadingEnabled = featureSettings.screenReadingEnabled,
            autoTapEnabled = featureSettings.autoTapEnabled,
            autoScrollEnabled = featureSettings.autoScrollEnabled
        )
    }

    // Keep Cloud Sync, Voice, and TTS language/style synced strictly with user switches.
    LaunchedEffect(featureSettings.cloudSyncEnabled) {
        viewModel.setCloudSyncEnabled(featureSettings.cloudSyncEnabled)
    }
    LaunchedEffect(featureSettings.voiceAssistantEnabled, featureSettings.microphoneAccessEnabled) {
        if (!featureSettings.voiceAssistantEnabled || !featureSettings.microphoneAccessEnabled) {
            voiceController.stopListening()
        }
    }
    LaunchedEffect(featureSettings.aiVoiceReplyEnabled) {
        if (!featureSettings.aiVoiceReplyEnabled) {
            voiceController.stopSpeaking()
        }
    }
    LaunchedEffect(appLanguage) {
        voiceController.applyLanguage(appLanguage)
    }
    LaunchedEffect(selectedCharacter) {
        voiceController.applyCharacterVoice(selectedCharacter)
    }

    val speakIfEnabled: (String, String) -> Unit = { id, text ->
        if (featureSettings.aiVoiceReplyEnabled) {
            voiceController.speak(id, text)
        }
    }

    val notifyUser: (String) -> Unit = { msg ->
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    val handleEmergencyStop: () -> Unit = {
        val res = ScreenControlBridge.triggerEmergencyStop()
        voiceController.stopListening()
        voiceController.stopSpeaking()
        scope.launch {
            prefs.setFeatureEnabled(RomioFeatureKey.FULL_PHONE_CONTROL, false)
            prefs.setFeatureEnabled(RomioFeatureKey.SCREEN_READING, false)
            prefs.setFeatureEnabled(RomioFeatureKey.AUTO_TAP, false)
            prefs.setFeatureEnabled(RomioFeatureKey.AUTO_SCROLL, false)
        }
        val msg = (res as? ScreenControlResult.Success)?.messageHi
            ?: "इमरजेंसी स्टॉप सक्रिय — सभी गतिविधियाँ रोक दी गईं।"
        lastAssistantReply = msg
        notifyUser(msg)
    }

    val handleScreenControlResult: (String, ScreenControlResult) -> Unit = { speakId, result ->
        val text = when (result) {
            is ScreenControlResult.Success -> result.messageHi
            is ScreenControlResult.Denied -> result.reasonHi
            is ScreenControlResult.NotFound -> result.reasonHi
        }
        lastAssistantReply = text
        notifyUser(text)
        speakIfEnabled(speakId, text)
    }

    val voiceReadyMessage = "वॉइस असिस्टेंट और माइक्रोफ़ोन एक्सेस पहले सेटिंग्स डैशबोर्ड से चालू करें।"

    val colors = RomioThemeTokens.colors
    val toggleTheme = {
        val next = when (themeMode) {
            ThemeMode.SYSTEM -> if (colors.isDark) ThemeMode.LIGHT else ThemeMode.DARK
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
        }
        onThemeChange(next)
    }

    val toggleLanguage = {
        val next = if (appLanguage == AppLanguage.HI) AppLanguage.EN else AppLanguage.HI
        onLanguageChange(next)
    }

    // Executes recognized Hindi/English voice commands directly, runs real screen-control actions, or sends queries to Gemini AI.
    val handleSpokenCommand: (String) -> Unit = { spoken ->
        lastUserUtterance = spoken
        when (val command = HindiVoiceCommandHandler.parse(spoken)) {
            is HindiVoiceCommand.EmergencyStop -> {
                handleEmergencyStop()
            }
            is HindiVoiceCommand.SetScreenControlEnabled -> {
                if (!command.enabled) {
                    scope.launch { prefs.setFeatureEnabled(RomioFeatureKey.FULL_PHONE_CONTROL, false) }
                    ScreenControlBridge.syncPermissions(context, false, false, false, false)
                    lastAssistantReply = command.spokenReply
                    notifyUser(command.spokenReply)
                    speakIfEnabled("cmd_sc_off", command.spokenReply)
                } else {
                    showFeatureDashboard = false
                    showCharacterPicker = false
                    showScreenControl = true
                    lastAssistantReply = command.spokenReply
                    notifyUser(command.spokenReply)
                    speakIfEnabled("cmd_sc_on", command.spokenReply)
                }
            }
            is HindiVoiceCommand.OpenExternalApp -> {
                val res = RomioAppLauncher.openExternalApp(context, command.app)
                if (res is ScreenControlResult.Success) {
                    ScreenControlBridge.logExternalAppLaunch(command.app.labelHi)
                }
                handleScreenControlResult("cmd_app_${command.app.name}", res)
            }
            is HindiVoiceCommand.ReadScreenText -> {
                val res = ScreenControlBridge.readVisibleScreenText()
                handleScreenControlResult("cmd_read_screen", res)
            }
            is HindiVoiceCommand.ScrollDeviceScreen -> {
                val res = ScreenControlBridge.scrollScreen(command.direction)
                handleScreenControlResult("cmd_scroll_${command.direction.name}", res)
            }
            is HindiVoiceCommand.TapOnScreen -> {
                val res = ScreenControlBridge.tapByText(command.targetQuery)
                handleScreenControlResult("cmd_tap", res)
            }
            is HindiVoiceCommand.DeviceNavigation -> {
                val res = ScreenControlBridge.performNavigation(command.action)
                handleScreenControlResult("cmd_devnav_${command.action.name}", res)
            }
            is HindiVoiceCommand.SetDarkTheme -> {
                onThemeChange(if (command.dark) ThemeMode.DARK else ThemeMode.LIGHT)
                lastAssistantReply = command.spokenReply
                speakIfEnabled("cmd_theme", command.spokenReply)
            }
            is HindiVoiceCommand.ToggleTheme -> {
                toggleTheme()
                lastAssistantReply = command.spokenReply
                speakIfEnabled("cmd_theme_toggle", command.spokenReply)
            }
            is HindiVoiceCommand.SetSpeakerMuted -> {
                voiceController.setMuted(command.muted)
                lastAssistantReply = command.spokenReply
                if (!command.muted) {
                    speakIfEnabled("cmd_unmute", command.spokenReply)
                }
            }
            is HindiVoiceCommand.StartNewChat -> {
                viewModel.startNewChat()
                lastAssistantReply = command.spokenReply
                currentTab = RomioTab.CHAT
                speakIfEnabled("cmd_new_chat", command.spokenReply)
            }
            is HindiVoiceCommand.OpenAttachment -> {
                pendingChatAction = if (command.isPhoto) {
                    PendingChatAction.PHOTO
                } else {
                    PendingChatAction.DOCUMENT
                }
                lastAssistantReply = command.spokenReply
                currentTab = RomioTab.CHAT
                speakIfEnabled("cmd_attach", command.spokenReply)
            }
            is HindiVoiceCommand.SelectCharacter -> {
                val chosen = RomioCharacters.fromId(command.characterId)
                onCharacterSelect(chosen)
                voiceController.applyCharacterVoice(chosen)
                val greeting = chosen.displayGreeting(appLanguage)
                lastAssistantReply = greeting
                speakIfEnabled("cmd_char_${chosen.id}", greeting)
            }
            is HindiVoiceCommand.OpenScreen -> {
                lastAssistantReply = command.spokenReply
                when (command.target) {
                    HindiVoiceCommand.TargetScreen.CHARACTERS -> {
                        showScreenControl = false
                        showFeatureDashboard = false
                        showCharacterPicker = true
                        speakIfEnabled("cmd_nav", command.spokenReply)
                    }
                    HindiVoiceCommand.TargetScreen.SCREEN_CONTROL -> {
                        showCharacterPicker = false
                        showFeatureDashboard = false
                        showScreenControl = true
                        speakIfEnabled("cmd_nav", command.spokenReply)
                    }
                    HindiVoiceCommand.TargetScreen.SETTINGS -> {
                        if (screenControlStatus.isControlActive) {
                            val res = RomioAppLauncher.openExternalApp(
                                context,
                                com.example.accessibility.ExternalAppTarget.SETTINGS
                            )
                            handleScreenControlResult("cmd_sys_settings", res)
                        } else {
                            showCharacterPicker = false
                            showFeatureDashboard = false
                            showScreenControl = false
                            currentTab = RomioTab.SETTINGS
                            speakIfEnabled("cmd_nav", command.spokenReply)
                        }
                    }
                    else -> {
                        showCharacterPicker = false
                        showFeatureDashboard = false
                        showScreenControl = false
                        currentTab = when (command.target) {
                            HindiVoiceCommand.TargetScreen.HOME -> RomioTab.HOME
                            HindiVoiceCommand.TargetScreen.CHAT -> RomioTab.CHAT
                            HindiVoiceCommand.TargetScreen.HISTORY -> RomioTab.HISTORY
                            else -> currentTab
                        }
                        speakIfEnabled("cmd_nav", command.spokenReply)
                    }
                }
            }
            is HindiVoiceCommand.AskGemini -> {
                viewModel.sendMessage(
                    promptOverride = command.prompt,
                    character = selectedCharacter,
                    language = appLanguage
                )
            }
        }
    }

    val selectCharacterWithGreeting: (RomioCharacterProfile) -> Unit = { profile ->
        onCharacterSelect(profile)
        voiceController.applyCharacterVoice(profile)
        val greeting = profile.displayGreeting(appLanguage)
        lastAssistantReply = greeting
        speakIfEnabled("select_${profile.id}", greeting)
    }

    val previewCharacterVoice: (RomioCharacterProfile) -> Unit = { profile ->
        if (!featureSettings.aiVoiceReplyEnabled) {
            Toast.makeText(
                context,
                "आवाज़ सुनने के लिए सेटिंग्स डैशबोर्ड से AI Voice Reply चालू करें।",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            val previewId = "preview_${profile.id}"
            if (speakingMessageId == previewId) {
                voiceController.stopSpeaking()
            } else {
                voiceController.applyCharacterVoice(profile)
                voiceController.speak(previewId, profile.displayGreeting(appLanguage), forceWhenMuted = true)
            }
        }
    }

    val startVoiceListeningIfAllowed: () -> Unit = {
        if (!featureSettings.voiceAssistantEnabled || !featureSettings.microphoneAccessEnabled) {
            viewModel.showError(voiceReadyMessage)
        } else {
            voiceController.startListening(handleSpokenCommand)
        }
    }

    // Surface voice errors into the UI banner cleanly.
    LaunchedEffect(voiceError) {
        voiceError?.let {
            viewModel.showError(it)
            voiceController.clearError()
        }
    }

    // Speak new Romio AI responses automatically only when AI Voice Reply switch is ON.
    LaunchedEffect(lastCompletedReply, autoSpeak, featureSettings.aiVoiceReplyEnabled, isMuted, currentTab, selectedCharacter, appLanguage) {
        val reply = lastCompletedReply ?: return@LaunchedEffect
        lastAssistantReply = reply.second
        val shouldSpeak = featureSettings.aiVoiceReplyEnabled && !isMuted && (currentTab == RomioTab.VOICE || autoSpeak)
        if (shouldSpeak) {
            voiceController.applyLanguage(appLanguage)
            voiceController.applyCharacterVoice(selectedCharacter)
            voiceController.speak(reply.first, reply.second)
        }
        viewModel.consumeLastCompletedReply()
    }

    // Handle system Back press cleanly across overlays and secondary tabs.
    when {
        lockOverlayMode != null -> {
            BackHandler { lockOverlayMode = null }
        }
        showScreenControl -> {
            BackHandler { showScreenControl = false }
        }
        showFeatureDashboard -> {
            BackHandler { showFeatureDashboard = false }
        }
        showCharacterPicker -> {
            BackHandler {
                voiceController.applyCharacterVoice(selectedCharacter)
                voiceController.stopSpeaking()
                showCharacterPicker = false
            }
        }
        currentTab != RomioTab.HOME -> {
            BackHandler {
                voiceController.stopListening()
                currentTab = RomioTab.HOME
            }
        }
    }

    // Full-screen Privacy Lock setup/disable overlay
    val currentLockOverlay = lockOverlayMode
    if (currentLockOverlay != null) {
        PrivacyLockScreen(
            mode = currentLockOverlay,
            canCancel = true,
            onVerifyPin = prefs::verifyPrivacyPin,
            onSavePin = prefs::savePrivacyPin,
            onDisableLock = prefs::clearPrivacyLock,
            onUnlocked = { lockOverlayMode = null },
            onCancel = { lockOverlayMode = null }
        )
        return
    }

    RomioBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!isExpanded && !showCharacterPicker && !showFeatureDashboard && !showScreenControl && currentTab != RomioTab.CHAT && currentTab != RomioTab.VOICE) {
                        NavigationBar(
                            containerColor = colors.navBarSurface,
                            tonalElevation = 8.dp,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            RomioTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val label = tab.displayLabel(appLanguage)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    modifier = Modifier.testTag(tab.tag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = colors.mutedText,
                                        unselectedTextColor = colors.mutedText
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isExpanded) {
                        NavigationRail(
                            containerColor = colors.navBarSurface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                        ) {
                            RomioTab.entries.forEach { tab ->
                                val selected = !showCharacterPicker && !showFeatureDashboard && !showScreenControl && currentTab == tab
                                val label = tab.displayLabel(appLanguage)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        showCharacterPicker = false
                                        showFeatureDashboard = false
                                        showScreenControl = false
                                        currentTab = tab
                                    },
                                    modifier = Modifier.testTag("${tab.tag}_rail"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = colors.mutedText,
                                        unselectedTextColor = colors.mutedText
                                    )
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        // Clear, unmistakable live indicator + one-tap Emergency Stop whenever Full Screen Control is active
                        if (screenControlStatus.isControlActive) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF059669), Color(0xFF7C3AED))
                                        )
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("active_screen_control_banner"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF6EE7B7))
                                )
                                Text(
                                    text = "स्क्रीन कंट्रोल चालू है (अनुमति सहित)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Clay3DButton(
                                    onClick = handleEmergencyStop,
                                    gradStart = Color(0xFFEF4444),
                                    gradEnd = Color(0xFFBE123C),
                                    bevelColor = Color(0xFF7F1D1D),
                                    cornerRadius = 12.dp,
                                    bevelDepth = 2.dp,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("banner_emergency_stop")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PowerSettingsNew,
                                        contentDescription = "इमरजेंसी स्टॉप",
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "रोकें",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                        if (showScreenControl) {
                            ScreenControlScreen(
                                status = screenControlStatus,
                                featureSettings = featureSettings,
                                onToggleMasterControl = { enable ->
                                    if (!enable) {
                                        ScreenControlBridge.syncPermissions(context, false, false, false, false)
                                    }
                                    scope.launch {
                                        prefs.setFeatureEnabled(RomioFeatureKey.FULL_PHONE_CONTROL, enable)
                                    }
                                    notifyUser(
                                        if (enable) "फ़ुल स्क्रीन कंट्रोल चालू करने की अनुमति सहेजी गई।"
                                        else "फ़ुल स्क्रीन कंट्रोल तुरंत बंद कर दिया गया।"
                                    )
                                },
                                onToggleSubFeature = { read, tap, scroll ->
                                    scope.launch {
                                        read?.let { prefs.setFeatureEnabled(RomioFeatureKey.SCREEN_READING, it) }
                                        tap?.let { prefs.setFeatureEnabled(RomioFeatureKey.AUTO_TAP, it) }
                                        scroll?.let { prefs.setFeatureEnabled(RomioFeatureKey.AUTO_SCROLL, it) }
                                    }
                                },
                                onOpenAccessibilitySettings = {
                                    if (!RomioAppLauncher.openAccessibilitySettings(context)) {
                                        notifyUser("कृपया फ़ोन सेटिंग्स > एक्सेसिबिलिटी खोलें।")
                                    }
                                },
                                onEmergencyStop = handleEmergencyStop,
                                onResetEmergencyStop = {
                                    ScreenControlBridge.clearEmergencyStop(
                                        context,
                                        featureSettings.fullPhoneControlEnabled
                                    )
                                    notifyUser("इमरजेंसी स्टॉप हटाया गया।")
                                },
                                onLaunchApp = { target ->
                                    val res = RomioAppLauncher.openExternalApp(context, target)
                                    if (res is ScreenControlResult.Success) {
                                        ScreenControlBridge.logExternalAppLaunch(target.labelHi)
                                    }
                                    handleScreenControlResult("sc_launch_${target.name}", res)
                                },
                                onReadScreenText = {
                                    handleScreenControlResult("sc_read", ScreenControlBridge.readVisibleScreenText())
                                },
                                onScroll = { dir ->
                                    handleScreenControlResult("sc_scroll_${dir.name}", ScreenControlBridge.scrollScreen(dir))
                                },
                                onTapByText = { query ->
                                    handleScreenControlResult("sc_tap", ScreenControlBridge.tapByText(query))
                                },
                                onNavigate = { nav ->
                                    handleScreenControlResult("sc_nav_${nav.name}", ScreenControlBridge.performNavigation(nav))
                                },
                                onVoiceCommandTrigger = {
                                    showScreenControl = false
                                    autoStartVoiceScreen = featureSettings.voiceAssistantEnabled && featureSettings.microphoneAccessEnabled
                                    if (!autoStartVoiceScreen) {
                                        viewModel.showError(voiceReadyMessage)
                                    }
                                    currentTab = RomioTab.VOICE
                                },
                                onQuickVoicePhrase = handleSpokenCommand,
                                onBack = { showScreenControl = false }
                            )
                        } else if (showFeatureDashboard) {
                            SettingsDashboardScreen(
                                settings = featureSettings,
                                onToggleFeature = { key, enabled ->
                                    scope.launch { prefs.setFeatureEnabled(key, enabled) }
                                },
                                onDisableAll = {
                                    voiceController.stopListening()
                                    voiceController.stopSpeaking()
                                    ScreenControlBridge.syncPermissions(context, false, false, false, false)
                                    scope.launch { prefs.disableAllFeatures() }
                                },
                                onOpenScreenControl = {
                                    showFeatureDashboard = false
                                    showScreenControl = true
                                },
                                onBack = { showFeatureDashboard = false },
                                onShowNotice = { msg -> notifyUser(msg) }
                            )
                        } else if (showCharacterPicker) {
                            CharacterSelectionScreen(
                                selectedCharacter = selectedCharacter,
                                speakingPreviewId = speakingMessageId,
                                onSelectCharacter = selectCharacterWithGreeting,
                                onPreviewVoice = previewCharacterVoice,
                                onBack = {
                                    voiceController.applyCharacterVoice(selectedCharacter)
                                    voiceController.stopSpeaking()
                                    showCharacterPicker = false
                                }
                            )
                        } else {
                            Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                                when (tab) {
                                    RomioTab.HOME -> HomeScreen(
                                        userName = displayName,
                                        themeMode = themeMode,
                                        selectedCharacter = selectedCharacter,
                                        conversationsState = conversationsState,
                                        privacyLockEnabled = privacyLockEnabled,
                                        isSpeakingGreeting = speakingMessageId == "preview_${selectedCharacter.id}",
                                        lastAssistantReply = lastAssistantReply,
                                        onToggleLanguage = toggleLanguage,
                                        onToggleTheme = toggleTheme,
                                        onOpenSettings = { currentTab = RomioTab.SETTINGS },
                                        onOpenCharacterPicker = { showCharacterPicker = true },
                                        onSelectCharacter = { profile ->
                                            onCharacterSelect(profile)
                                            voiceController.applyCharacterVoice(profile)
                                            lastAssistantReply = profile.displayGreeting(appLanguage)
                                        },
                                        onCharacterVoiceChat = { profile ->
                                            onCharacterSelect(profile)
                                            voiceController.applyCharacterVoice(profile)
                                            lastAssistantReply = profile.displayGreeting(appLanguage)
                                            autoStartVoiceScreen = featureSettings.voiceAssistantEnabled && featureSettings.microphoneAccessEnabled
                                            if (!autoStartVoiceScreen) {
                                                viewModel.showError(voiceReadyMessage)
                                            }
                                            currentTab = RomioTab.VOICE
                                        },
                                        onPreviewActiveGreeting = { previewCharacterVoice(selectedCharacter) },
                                        onOpenPrivacyLock = {
                                            if (privacyLockEnabled) {
                                                onRequestRelock()
                                            } else {
                                                lockOverlayMode = PrivacyLockMode.SETUP
                                            }
                                        },
                                        onStartNewChat = { prompt ->
                                            viewModel.startNewChat()
                                            currentTab = RomioTab.CHAT
                                            if (!prompt.isNullOrBlank()) {
                                                viewModel.sendMessage(
                                                    promptOverride = prompt,
                                                    character = selectedCharacter,
                                                    language = appLanguage
                                                )
                                            }
                                        },
                                        onStartVoiceChat = {
                                            autoStartVoiceScreen = featureSettings.voiceAssistantEnabled && featureSettings.microphoneAccessEnabled
                                            if (!autoStartVoiceScreen) {
                                                viewModel.showError(voiceReadyMessage)
                                            }
                                            currentTab = RomioTab.VOICE
                                        },
                                        onStartPhotoChat = {
                                            viewModel.startNewChat()
                                            pendingChatAction = PendingChatAction.PHOTO
                                            currentTab = RomioTab.CHAT
                                        },
                                        onStartDocChat = {
                                            viewModel.startNewChat()
                                            pendingChatAction = PendingChatAction.DOCUMENT
                                            currentTab = RomioTab.CHAT
                                        },
                                        onOpenConversation = { convId ->
                                            viewModel.openConversation(convId)
                                            currentTab = RomioTab.CHAT
                                        },
                                        onOpenHistory = { currentTab = RomioTab.HISTORY }
                                    )

                                    RomioTab.VOICE -> VoiceAssistantScreen(
                                        selectedCharacter = selectedCharacter,
                                        isListening = isListening,
                                        isGenerating = isGenerating,
                                        isSpeaking = speakingMessageId != null,
                                        isMuted = isMuted,
                                        rmsLevel = rmsLevel,
                                        partialTranscript = partialTranscript,
                                        lastUserUtterance = lastUserUtterance,
                                        lastAssistantReply = lastAssistantReply,
                                        streamingReply = streamingReply,
                                        transientError = transientError,
                                        autoStartListening = autoStartVoiceScreen && featureSettings.voiceAssistantEnabled && featureSettings.microphoneAccessEnabled,
                                        onAutoStartConsumed = { autoStartVoiceScreen = false },
                                        onBack = {
                                            voiceController.stopListening()
                                            currentTab = RomioTab.HOME
                                        },
                                        onOpenCharacterPicker = {
                                            voiceController.stopListening()
                                            showCharacterPicker = true
                                        },
                                        onOpenChat = {
                                            voiceController.stopListening()
                                            currentTab = RomioTab.CHAT
                                        },
                                        onStartListening = startVoiceListeningIfAllowed,
                                        onStopListening = voiceController::stopListening,
                                        onToggleMute = voiceController::toggleMute,
                                        onStopSpeaking = voiceController::stopSpeaking,
                                        onQuickCommand = handleSpokenCommand,
                                        onDismissError = viewModel::clearError,
                                        onShowError = viewModel::showError
                                    )

                                    RomioTab.CHAT -> ChatScreen(
                                        selectedCharacter = selectedCharacter,
                                        messagesState = messagesState,
                                        draftText = draftText,
                                        pendingAttachment = pendingAttachment,
                                        isGenerating = isGenerating,
                                        streamingReply = streamingReply,
                                        transientError = transientError,
                                        isListening = isListening,
                                        rmsLevel = rmsLevel,
                                        partialTranscript = partialTranscript,
                                        speakingMessageId = speakingMessageId,
                                        isMuted = isMuted,
                                        autoSpeak = autoSpeak,
                                        pendingAction = pendingChatAction,
                                        onPendingActionConsumed = { pendingChatAction = PendingChatAction.NONE },
                                        onBack = {
                                            voiceController.stopListening()
                                            currentTab = RomioTab.HOME
                                        },
                                        onOpenCharacterPicker = {
                                            voiceController.stopListening()
                                            showCharacterPicker = true
                                        },
                                        onNewChat = {
                                            voiceController.stopSpeaking()
                                            viewModel.startNewChat()
                                        },
                                        onToggleMute = voiceController::toggleMute,
                                        onToggleAutoSpeak = { onAutoSpeakChange(!autoSpeak) },
                                        onDraftChange = viewModel::updateDraft,
                                        onAttachmentSelected = viewModel::setAttachment,
                                        onSend = { prompt ->
                                            voiceController.stopListening()
                                            if (!prompt.isNullOrBlank()) {
                                                handleSpokenCommand(prompt)
                                            } else {
                                                viewModel.sendMessage(
                                                    promptOverride = null,
                                                    character = selectedCharacter,
                                                    language = appLanguage
                                                )
                                            }
                                        },
                                        onStartVoice = startVoiceListeningIfAllowed,
                                        onStopVoice = voiceController::stopListening,
                                        onToggleSpeak = { msgId, text ->
                                            if (!featureSettings.aiVoiceReplyEnabled) {
                                                viewModel.showError("AI आवाज़ सुनने के लिए सेटिंग्स डैशबोर्ड से AI Voice Reply चालू करें।")
                                            } else {
                                                voiceController.applyLanguage(appLanguage)
                                                voiceController.applyCharacterVoice(selectedCharacter)
                                                voiceController.toggleSpeak(msgId, text)
                                            }
                                        },
                                        onDismissError = viewModel::clearError,
                                        onShowError = viewModel::showError
                                    )

                                    RomioTab.HISTORY -> HistoryScreen(
                                        selectedCharacter = selectedCharacter,
                                        conversationsState = conversationsState,
                                        onOpenConversation = { convId ->
                                            viewModel.openConversation(convId)
                                            currentTab = RomioTab.CHAT
                                        },
                                        onDeleteConversation = viewModel::deleteConversation,
                                        onNewChat = {
                                            viewModel.startNewChat()
                                            currentTab = RomioTab.CHAT
                                        }
                                    )

                                    RomioTab.SETTINGS -> SettingsScreen(
                                        displayName = displayName,
                                        email = email,
                                        photoUrl = photoUrl,
                                        themeMode = themeMode,
                                        autoSpeak = autoSpeak,
                                        privacyLockEnabled = privacyLockEnabled,
                                        activeFeatureCount = featureSettings.activeCount,
                                        screenControlActive = screenControlStatus.isControlActive,
                                        screenControlEmergencyStopped = screenControlStatus.emergencyStopped,
                                        selectedCharacter = selectedCharacter,
                                        onLanguageChange = onLanguageChange,
                                        onOpenFeatureDashboard = { showFeatureDashboard = true },
                                        onOpenScreenControl = { showScreenControl = true },
                                        onOpenPrivacyLockSetup = { lockOverlayMode = PrivacyLockMode.SETUP },
                                        onOpenPrivacyLockDisable = { lockOverlayMode = PrivacyLockMode.DISABLE },
                                        onOpenCharacterPicker = { showCharacterPicker = true },
                                        onThemeChange = onThemeChange,
                                        onAutoSpeakChange = onAutoSpeakChange,
                                        onSignOut = {
                                            voiceController.release()
                                            signOutUser(credentialManager, scope)
                                        }
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}
