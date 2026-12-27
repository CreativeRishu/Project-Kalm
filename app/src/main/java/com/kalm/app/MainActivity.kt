package com.kalm.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import com.kalm.app.ui.theme.SageGreen
import com.kalm.app.ui.theme.SageGreenSoft
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kalm.app.domain.SessionPhase
import com.kalm.app.ui.screens.ActiveRecallBreakOverlay
import com.kalm.app.ui.screens.BreakSelectorOverlay
import com.kalm.app.ui.screens.ChannelsScreen
import com.kalm.app.ui.screens.EndStudyCooldownDialog
import com.kalm.app.ui.screens.FocusScreen
import com.kalm.app.ui.screens.HistoryScreen
import com.kalm.app.ui.screens.ImpulseBreakingDialog
import com.kalm.app.ui.screens.PermissionOnboardingWizard
import com.kalm.app.ui.screens.PostSessionBottomSheet
import com.kalm.app.ui.screens.RelaxBreakOverlay
import com.kalm.app.ui.screens.SettingsBottomSheet
import com.kalm.app.ui.screens.SetupScreen
import com.kalm.app.ui.theme.DeepCharcoal
import com.kalm.app.ui.theme.KalmTheme
import com.kalm.app.ui.theme.MutedSlate
import com.kalm.app.ui.theme.SageGreenDark
import com.kalm.app.ui.theme.SageGreenSoft
import com.kalm.app.ui.theme.SoftWhite
import com.kalm.app.ui.theme.WarmCream
import com.kalm.app.ui.viewmodel.ChannelsViewModel
import com.kalm.app.ui.viewmodel.FocusViewModel
import com.kalm.app.ui.viewmodel.HistoryViewModel
import com.kalm.app.ui.viewmodel.KalmViewModelFactory
import com.kalm.app.ui.viewmodel.SetupViewModel

private enum class KalmTab(val label: String, val icon: ImageVector) {
    FOCUS("Focus", Icons.Rounded.Timer),
    CHANNELS("Guard", Icons.AutoMirrored.Rounded.PlaylistAddCheck),
    HISTORY("History", Icons.Rounded.History),
    SETUP("Setup", Icons.Rounded.Tune),
}

private enum class UnlockIntent(val label: String) {
    DISABLE_STRICT("Unlock Strict Mode"),
    UNLOCK_CHANNELS("Unlock Channel Whitelist"),
    EMERGENCY_EXIT("Emergency Exit"),
    INCREASE_LEISURE_LIMIT("Increase YouTube Limit"),
    DISABLE_LEISURE_LIMIT("Disable YouTube Limit"),
}

class MainActivity : ComponentActivity() {

    private var openWhitelistFromIntent by mutableStateOf(false)
    private var openEmergencyExitFromIntent by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        openWhitelistFromIntent = intent?.getBooleanExtra(EXTRA_OPEN_WHITELIST, false) == true
        openEmergencyExitFromIntent = intent?.getBooleanExtra(EXTRA_EMERGENCY_EXIT, false) == true

        val app = application as KalmApplication
        val factory = KalmViewModelFactory(app)

        setContent {
            KalmTheme {
                KalmAppRoot(
                    factory = factory,
                    openWhitelistTrigger = openWhitelistFromIntent,
                    openEmergencyExitTrigger = openEmergencyExitFromIntent,
                    onConsumedOpenWhitelist = { openWhitelistFromIntent = false },
                    onConsumedEmergencyExit = { openEmergencyExitFromIntent = false },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_WHITELIST, false)) {
            openWhitelistFromIntent = true
        }
        if (intent.getBooleanExtra(EXTRA_EMERGENCY_EXIT, false)) {
            openEmergencyExitFromIntent = true
        }
    }

    companion object {
        const val EXTRA_OPEN_WHITELIST = "extra_open_whitelist"
        const val EXTRA_EMERGENCY_EXIT = "extra_emergency_exit"
    }
}

@Composable
private fun KalmAppRoot(
    factory: KalmViewModelFactory,
    openWhitelistTrigger: Boolean,
    openEmergencyExitTrigger: Boolean,
    onConsumedOpenWhitelist: () -> Unit,
    onConsumedEmergencyExit: () -> Unit,
) {
    val context = LocalContext.current
    val focusViewModel: FocusViewModel = viewModel(factory = factory)
    val channelsViewModel: ChannelsViewModel = viewModel(factory = factory)
    val historyViewModel: HistoryViewModel = viewModel(factory = factory)
    val setupViewModel: SetupViewModel = viewModel(factory = factory)

    val sessionState by focusViewModel.sessionState.collectAsStateWithLifecycle()
    val selectedTimerMinutes by focusViewModel.selectedTimerMinutes.collectAsStateWithLifecycle()
    val pomoFocusMin by focusViewModel.pomoFocusMin.collectAsStateWithLifecycle()
    val pomoBreakMin by focusViewModel.pomoBreakMin.collectAsStateWithLifecycle()
    val pomoRounds by focusViewModel.pomoRounds.collectAsStateWithLifecycle()
    val sessionGoalText by focusViewModel.sessionGoalText.collectAsStateWithLifecycle()

    val channels by channelsViewModel.channels.collectAsStateWithLifecycle()
    val blockedApps by channelsViewModel.blockedApps.collectAsStateWithLifecycle()
    val blockedWebsites by channelsViewModel.blockedWebsites.collectAsStateWithLifecycle()
    val isStrictLocked by channelsViewModel.isStrictLocked.collectAsStateWithLifecycle()
    val searchQuery by channelsViewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by channelsViewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by channelsViewModel.isSearching.collectAsStateWithLifecycle()
    val searchError by channelsViewModel.searchError.collectAsStateWithLifecycle()

    val sessions by historyViewModel.sessions.collectAsStateWithLifecycle()
    val totalMinutesToday by historyViewModel.totalMinutesToday.collectAsStateWithLifecycle()
    val permissions by setupViewModel.permissions.collectAsStateWithLifecycle()
    val settings by setupViewModel.settings.collectAsStateWithLifecycle()
    val authError by setupViewModel.authError.collectAsStateWithLifecycle()
    val syncMessage by setupViewModel.syncMessage.collectAsStateWithLifecycle()

    var isStartupReady by rememberSaveable { mutableStateOf(false) }
    var currentTab by rememberSaveable { mutableStateOf(KalmTab.FOCUS) }
    var manualWizardOpen by rememberSaveable { mutableStateOf(false) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var showEndStudyCooldown by rememberSaveable { mutableStateOf(false) }
    var pendingUnlockIntent by rememberSaveable { mutableStateOf<UnlockIntent?>(null) }
    var pendingLeisureMinutes by rememberSaveable { mutableStateOf(30) }

    LaunchedEffect(Unit) {
        setupViewModel.refresh(context)
        delay(750L)
        isStartupReady = true
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        setupViewModel.refresh(context)
    }

    LaunchedEffect(openWhitelistTrigger, sessionState.shouldOpenWhitelist) {
        if (openWhitelistTrigger || sessionState.shouldOpenWhitelist) {
            currentTab = KalmTab.CHANNELS
            focusViewModel.consumeWhitelistNavigation()
            onConsumedOpenWhitelist()
        }
    }

    LaunchedEffect(openEmergencyExitTrigger, sessionState.shouldOpenEmergencyExit) {
        if (openEmergencyExitTrigger || sessionState.shouldOpenEmergencyExit) {
            showEndStudyCooldown = true
            focusViewModel.consumeEmergencyExitNavigation()
            onConsumedEmergencyExit()
        }
    }

    if (!isStartupReady) {
        KalmStartupSplash()
        return
    }

    val hasMissingPermission = permissions.readyCount < 4
    val showWizard = manualWizardOpen || !settings.onboardingCompleted || hasMissingPermission

    if (showWizard) {
        val initialStep = if (manualWizardOpen && !hasMissingPermission) {
            0
        } else {
            when {
                !permissions.notificationsGranted -> 0
                !permissions.accessibilityEnabled -> 1
                !permissions.overlayGranted -> 2
                !permissions.batteryUnrestricted -> 3
                else -> 4
            }
        }
        PermissionOnboardingWizard(
            permissions = permissions,
            initialStep = initialStep,
            onRefreshPermissions = { setupViewModel.refresh(context) },
            onComplete = {
                setupViewModel.setOnboardingCompleted(true)
                manualWizardOpen = false
            },
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = WarmCream,
            bottomBar = {
                NavigationBar(containerColor = SoftWhite) {
                    KalmTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(imageVector = tab.icon, contentDescription = tab.label)
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = SageGreenDark,
                                selectedTextColor = DeepCharcoal,
                                indicatorColor = SageGreenSoft,
                                unselectedIconColor = MutedSlate,
                                unselectedTextColor = MutedSlate,
                            ),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(modifier = Modifier.widthIn(max = 560.dp)) {
                    when (currentTab) {
                        KalmTab.FOCUS -> FocusScreen(
                            sessionState = sessionState,
                            settings = settings,
                            selectedTimerMinutes = selectedTimerMinutes,
                            pomoFocusMin = pomoFocusMin,
                            pomoBreakMin = pomoBreakMin,
                            pomoRounds = pomoRounds,
                            sessionGoalText = sessionGoalText,
                            onSessionGoalChanged = focusViewModel::setSessionGoalText,
                            onSelectFocusMode = focusViewModel::selectFocusMode,
                            onSelectTimerMinutes = focusViewModel::setTimerMinutes,
                            onSelectPomodoroConfig = focusViewModel::setPomodoroConfig,
                            onUpdateLeisureLimit = { newMinutes, newEnabled ->
                                val isDisabling = settings.leisureLimitEnabled && !newEnabled
                                val isIncreasing = newEnabled && newMinutes > settings.dailyLeisureLimitMinutes
                                if (isDisabling) {
                                    pendingUnlockIntent = UnlockIntent.DISABLE_LEISURE_LIMIT
                                } else if (isIncreasing) {
                                    pendingLeisureMinutes = newMinutes
                                    pendingUnlockIntent = UnlockIntent.INCREASE_LEISURE_LIMIT
                                } else {
                                    focusViewModel.setDailyLeisureLimit(newMinutes, newEnabled)
                                }
                            },
                            onUpdateLeisureMaxExtensions = focusViewModel::setLeisureMaxExtensions,
                            onToggleStudyGuard = focusViewModel::setStudyGuardEnabled,
                            onToggleFloatingTimer = focusViewModel::setFloatingTimerEnabled,
                            onToggleStrictMode = focusViewModel::setStrictModeEnabled,
                            onStartSession = { focusViewModel.startSession(context) },
                            onFinishStopwatch = { focusViewModel.finishStopwatch(context) },
                            onStopSession = { showEndStudyCooldown = true },
                            onRequestStrictUnlock = { showEndStudyCooldown = true },
                            onOpenSettings = { showSettingsSheet = true },
                        )

                        KalmTab.CHANNELS -> ChannelsScreen(
                            channels = channels,
                            blockedApps = blockedApps,
                            blockedWebsites = blockedWebsites,
                            isStrictLocked = isStrictLocked,
                            searchQuery = searchQuery,
                            searchResults = searchResults,
                            isSearching = isSearching,
                            searchError = searchError,
                            onSearchQueryChanged = channelsViewModel::onSearchQueryChanged,
                            onClearSearch = channelsViewModel::clearSearch,
                            onAddSearchedChannel = channelsViewModel::addSearchedChannel,
                            onAddChannel = channelsViewModel::addChannel,
                            onUpdateChannel = channelsViewModel::updateChannel,
                            onToggleChannel = channelsViewModel::toggleChannelEnabled,
                            onDeleteChannel = channelsViewModel::deleteChannel,
                            onAddBlockedApp = channelsViewModel::addOrUpdateBlockedApp,
                            onToggleBlockedApp = channelsViewModel::toggleBlockedApp,
                            onUpdateBlockedAppLimit = channelsViewModel::updateBlockedAppLimit,
                            onUpdateBlockedAppMaxExtensions = channelsViewModel::updateBlockedAppMaxExtensions,
                            onDeleteBlockedApp = channelsViewModel::deleteBlockedApp,
                            onAddBlockedWebsite = channelsViewModel::addBlockedWebsite,
                            onToggleBlockedWebsite = channelsViewModel::toggleBlockedWebsite,
                            onDeleteBlockedWebsite = channelsViewModel::deleteBlockedWebsite,
                            onRequestUnlockChannels = { showEndStudyCooldown = true },
                        )

                        KalmTab.HISTORY -> HistoryScreen(
                            sessions = sessions,
                            totalMinutesToday = totalMinutesToday,
                            onUpdateSessionNote = historyViewModel::updateSessionNote,
                            onDeleteSession = historyViewModel::deleteSession,
                        )

                        KalmTab.SETUP -> SetupScreen(
                            permissions = permissions,
                            currentOverlayMessage = settings.overlayMessage,
                            signedInEmail = settings.signedInEmail,
                            streakDays = settings.leisureStreakDays,
                            authError = authError,
                            syncMessage = syncMessage,
                            isFirebaseConfigured = setupViewModel.isFirebaseConfigured,
                            onRefreshPermissions = { setupViewModel.refresh(context) },
                            onSaveOverlayMessage = setupViewModel::updateOverlayMessage,
                            onOpenPermissionWizard = { manualWizardOpen = true },
                            onSignInGmail = { email, password -> setupViewModel.signInWithGmail(email, password) },
                            onSyncCloudNow = setupViewModel::syncCloudNow,
                            onExportBackup = { uri -> setupViewModel.exportBackupToUri(context, uri) },
                            onImportBackup = { uri -> setupViewModel.importBackupFromUri(context, uri) },
                            onSignOut = setupViewModel::signOut,
                            onClearAuthError = setupViewModel::clearAuthError,
                        )
                    }
                }
            }
        }

        // Break flows presented smoothly over the active scaffold
        when (sessionState.phase) {
            SessionPhase.BREAK_SELECTOR -> {
                val isLongBreak = sessionState.completedCycles > 0 &&
                    sessionState.completedCycles % settings.cyclesBeforeLongBreak == 0
                val breakMinutes = if (isLongBreak) settings.longBreakMinutes else settings.shortBreakMinutes
                BreakSelectorOverlay(
                    modeName = sessionState.modeName,
                    breakMinutes = breakMinutes,
                    isLongBreak = isLongBreak,
                    onSelectRelaxBreak = { focusViewModel.startRelaxBreak(context, breakMinutes) },
                    onSelectActiveRecall = focusViewModel::openActiveRecallBreak,
                    onSkipBreak = focusViewModel::dismissBreakSelector,
                )
            }

            SessionPhase.RELAX_BREAK -> RelaxBreakOverlay(
                remainingSeconds = sessionState.remainingSeconds,
                rhythm = settings.breathingRhythm,
                hapticEnabled = settings.hapticFeedbackEnabled,
                onEndBreak = { focusViewModel.endRelaxBreak(context) },
            )

            SessionPhase.ACTIVE_RECALL_BREAK -> ActiveRecallBreakOverlay(
                onSaveAndFinish = focusViewModel::saveRecallAndFinish,
                onSkip = focusViewModel::dismissBreakSelector,
            )

            SessionPhase.IDLE,
            SessionPhase.FOCUSING -> Unit
        }

        sessionState.pendingPostSessionRecordId?.let { recordId ->
            PostSessionBottomSheet(
                channelChips = channels.filter { it.isEnabled }.map { it.channelName },
                onSaveNote = { note -> focusViewModel.savePostSessionNote(recordId, note) },
                onOpenActiveRecall = focusViewModel::openActiveRecallBreak,
                onDismiss = focusViewModel::dismissPostSessionPrompt,
            )
        }

        if (showSettingsSheet) {
            SettingsBottomSheet(
                settings = settings,
                isStrictLocked = isStrictLocked,
                onDismiss = { showSettingsSheet = false },
                onSave = { focusMin, shortMin, longMin, cycles, autoStart, heading, msg, blockShorts, blockNonWl, blockSettings, rhythm, haptics, pin, taskType, pauseSec, apiKey ->
                    focusViewModel.saveAllSettings(
                        focusMinutes = focusMin,
                        shortBreakMinutes = shortMin,
                        longBreakMinutes = longMin,
                        cyclesBeforeLongBreak = cycles,
                        autoStartNext = autoStart,
                        overlayHeading = heading,
                        overlayMessage = msg,
                        blockShorts = blockShorts,
                        blockNonWhitelisted = blockNonWl,
                        blockSettingsInStrictMode = blockSettings,
                        breathingRhythm = rhythm,
                        hapticFeedbackEnabled = haptics,
                        customPin = pin,
                        unlockTaskType = taskType,
                        pauseBreatheSeconds = pauseSec,
                        youtubeApiKey = apiKey,
                    )
                },
            )
        }

        if (showEndStudyCooldown) {
            EndStudyCooldownDialog(
                sessionLabel = sessionState.subjectTag.ifBlank { sessionState.modeName },
                onConfirmEnd = {
                    showEndStudyCooldown = false
                    if (sessionState.strictModeEnabled) {
                        focusViewModel.forceStopStrictSession(context)
                    } else {
                        focusViewModel.stopSession(context)
                    }
                },
                onKeepStudying = { showEndStudyCooldown = false },
            )
        }

        pendingUnlockIntent?.let { intent ->
            ImpulseBreakingDialog(
                configuredTask = settings.unlockTaskType,
                pauseBreatheSeconds = settings.pauseBreatheSeconds,
                reasonLabel = intent.label,
                onUnlocked = {
                    when (intent) {
                        UnlockIntent.INCREASE_LEISURE_LIMIT -> {
                            focusViewModel.setDailyLeisureLimit(pendingLeisureMinutes, true)
                        }
                        UnlockIntent.DISABLE_LEISURE_LIMIT -> {
                            focusViewModel.setDailyLeisureLimit(settings.dailyLeisureLimitMinutes, false)
                        }
                        UnlockIntent.DISABLE_STRICT,
                        UnlockIntent.UNLOCK_CHANNELS,
                        UnlockIntent.EMERGENCY_EXIT -> {
                            focusViewModel.forceStopStrictSession(context)
                        }
                    }
                    pendingUnlockIntent = null
                },
                onCancel = { pendingUnlockIntent = null },
            )
        }
    }
}

@Composable
private fun KalmStartupSplash() {
    var appeared by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.84f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "splashScale",
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = WarmCream,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scale(scale),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(SageGreenSoft),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SageGreen),
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Kalm",
                style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                color = DeepCharcoal,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Focus softly. Guard your time.",
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = MutedSlate,
            )
        }
    }
}
