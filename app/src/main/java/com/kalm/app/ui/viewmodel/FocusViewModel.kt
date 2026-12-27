package com.kalm.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kalm.app.data.local.StudySessionRecord
import com.kalm.app.data.preferences.BreathingRhythm
import com.kalm.app.data.preferences.KalmSettings
import com.kalm.app.data.preferences.UnlockTaskType
import com.kalm.app.data.repository.KalmRepository
import com.kalm.app.domain.FocusMode
import com.kalm.app.domain.FocusSessionState
import com.kalm.app.domain.SessionPhase
import com.kalm.app.domain.SessionStateManager
import com.kalm.app.service.FocusTimerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SubjectTagOption(
    val name: String,
    val colorHex: String,
)

class FocusViewModel(
    private val repository: KalmRepository,
    private val sessionStateManager: SessionStateManager,
) : ViewModel() {

    val sessionState: StateFlow<FocusSessionState> = sessionStateManager.state

    val settings: StateFlow<KalmSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KalmSettings(),
    )

    val subjectOptions = listOf(
        SubjectTagOption("Physics", "#88B09E"),
        SubjectTagOption("Maths", "#B8A8D1"),
        SubjectTagOption("Chemistry", "#F2B8A2"),
        SubjectTagOption("Revision", "#9EC5D6"),
        SubjectTagOption("Mock Test", "#E5C185"),
    )

    private val _selectedTimerMinutes = MutableStateFlow(120)
    val selectedTimerMinutes: StateFlow<Int> = _selectedTimerMinutes.asStateFlow()

    private val _pomoFocusMin = MutableStateFlow(50)
    val pomoFocusMin: StateFlow<Int> = _pomoFocusMin.asStateFlow()

    private val _pomoBreakMin = MutableStateFlow(10)
    val pomoBreakMin: StateFlow<Int> = _pomoBreakMin.asStateFlow()

    private val _pomoRounds = MutableStateFlow(4)
    val pomoRounds: StateFlow<Int> = _pomoRounds.asStateFlow()

    fun selectFocusMode(mode: FocusMode) {
        if (sessionState.value.phase != SessionPhase.IDLE) return
        sessionStateManager.updateState { current ->
            when (mode) {
                FocusMode.STOPWATCH -> current.copy(
                    focusMode = mode,
                    modeName = "Deep Study",
                    totalSeconds = 0L,
                    remainingSeconds = 0L,
                    elapsedSeconds = 0L,
                )
                FocusMode.TIMER -> {
                    val mins = _selectedTimerMinutes.value
                    current.copy(
                        focusMode = mode,
                        modeName = "Timer ${mins}m",
                        totalSeconds = mins * 60L,
                        remainingSeconds = mins * 60L,
                    )
                }
                FocusMode.POMODORO_SEQUENCE -> {
                    val f = _pomoFocusMin.value
                    val b = _pomoBreakMin.value
                    val r = _pomoRounds.value
                    current.copy(
                        focusMode = mode,
                        modeName = "Pomodoro $f/$b × $r",
                        totalSeconds = f * 60L,
                        remainingSeconds = f * 60L,
                        pomodoroFocusMin = f,
                        pomodoroBreakMin = b,
                        totalRounds = r,
                    )
                }
            }
        }
    }

    fun setTimerMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(5, 360)
        _selectedTimerMinutes.value = clamped
        if (sessionState.value.phase == SessionPhase.IDLE && sessionState.value.focusMode == FocusMode.TIMER) {
            sessionStateManager.updateState {
                it.copy(
                    modeName = "Timer ${clamped}m",
                    totalSeconds = clamped * 60L,
                    remainingSeconds = clamped * 60L,
                )
            }
        }
    }

    fun setPomodoroConfig(focusMin: Int, breakMin: Int, rounds: Int) {
        _pomoFocusMin.value = focusMin.coerceIn(10, 120)
        _pomoBreakMin.value = breakMin.coerceIn(1, 30)
        _pomoRounds.value = rounds.coerceIn(1, 10)
        if (sessionState.value.phase == SessionPhase.IDLE && sessionState.value.focusMode == FocusMode.POMODORO_SEQUENCE) {
            sessionStateManager.updateState {
                it.copy(
                    modeName = "Pomodoro ${_pomoFocusMin.value}/${_pomoBreakMin.value} × ${_pomoRounds.value}",
                    totalSeconds = _pomoFocusMin.value * 60L,
                    remainingSeconds = _pomoFocusMin.value * 60L,
                    pomodoroFocusMin = _pomoFocusMin.value,
                    pomodoroBreakMin = _pomoBreakMin.value,
                    totalRounds = _pomoRounds.value,
                )
            }
        }
    }

    fun setDailyLeisureLimit(minutes: Int, enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setDailyLeisureLimit(minutes, enabled)
        }
    }

    fun setLeisureMaxExtensions(maxPerDay: Int) {
        viewModelScope.launch {
            repository.preferences.setLeisureMaxExtensions(maxPerDay)
        }
    }

    private val _sessionGoalText = MutableStateFlow("")
    val sessionGoalText: StateFlow<String> = _sessionGoalText.asStateFlow()

    fun setSessionGoalText(text: String) {
        _sessionGoalText.value = text
        val resolved = text.trim().ifEmpty { "Study" }
        sessionStateManager.updateState { it.copy(subjectTag = resolved) }
    }

    fun selectSubject(tag: String, colorHex: String) {
        if (sessionState.value.phase != SessionPhase.IDLE) return
        viewModelScope.launch {
            repository.preferences.setSelectedSubject(tag, colorHex)
            sessionStateManager.updateState {
                it.copy(subjectTag = tag, subjectColorHex = colorHex)
            }
        }
    }

    fun setStudyGuardEnabled(enabled: Boolean) {
        val current = sessionState.value
        if (current.phase == SessionPhase.FOCUSING && current.strictModeEnabled) return
        viewModelScope.launch {
            repository.preferences.setStudyGuardEnabled(enabled)
            sessionStateManager.updateState { it.copy(studyGuardEnabled = enabled) }
        }
    }

    fun setFloatingTimerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setFloatingTimerEnabled(enabled)
        }
    }

    fun setStrictModeEnabled(enabled: Boolean) {
        if (sessionState.value.phase == SessionPhase.FOCUSING) return
        viewModelScope.launch {
            repository.preferences.setStrictModeEnabled(enabled)
            sessionStateManager.updateState { it.copy(strictModeEnabled = enabled) }
        }
    }

    fun startSession(context: Context) {
        val state = sessionState.value
        if (state.phase != SessionPhase.IDLE) return
        when (state.focusMode) {
            FocusMode.STOPWATCH -> FocusTimerService.startStopwatch(
                context = context,
                subjectTag = state.subjectTag,
                subjectColor = state.subjectColorHex,
                studyGuardEnabled = state.studyGuardEnabled,
                strictModeEnabled = state.strictModeEnabled,
            )
            FocusMode.TIMER -> FocusTimerService.startTimer(
                context = context,
                durationMinutes = _selectedTimerMinutes.value,
                subjectTag = state.subjectTag,
                subjectColor = state.subjectColorHex,
                studyGuardEnabled = state.studyGuardEnabled,
                strictModeEnabled = state.strictModeEnabled,
            )
            FocusMode.POMODORO_SEQUENCE -> FocusTimerService.startPomodoroSequence(
                context = context,
                focusMin = _pomoFocusMin.value,
                breakMin = _pomoBreakMin.value,
                rounds = _pomoRounds.value,
                subjectTag = state.subjectTag,
                subjectColor = state.subjectColorHex,
                studyGuardEnabled = state.studyGuardEnabled,
                strictModeEnabled = state.strictModeEnabled,
            )
        }
    }

    fun finishStopwatch(context: Context) {
        val state = sessionState.value
        if (state.focusMode == FocusMode.STOPWATCH && !state.strictModeEnabled) {
            FocusTimerService.finishStopwatch(context)
        }
    }

    fun stopSession(context: Context) {
        val state = sessionState.value
        if (state.phase == SessionPhase.FOCUSING && state.strictModeEnabled) return
        FocusTimerService.stopFocus(context, endedViaImpulse = false)
    }

    fun forceStopStrictSession(context: Context) {
        viewModelScope.launch {
            repository.preferences.setStrictModeEnabled(false)
            sessionStateManager.updateState { it.copy(strictModeEnabled = false) }
            FocusTimerService.stopFocus(context, endedViaImpulse = true)
        }
    }

    fun savePostSessionNote(recordId: Long, whatIDid: String) {
        viewModelScope.launch {
            val existing: StudySessionRecord? = repository.getSessionById(recordId)
            if (existing != null) {
                repository.updateSession(existing.copy(whatIDid = whatIDid.trim()))
            }
            sessionStateManager.consumePostSessionPrompt()
        }
    }

    fun dismissPostSessionPrompt() {
        sessionStateManager.consumePostSessionPrompt()
    }

    fun startRelaxBreak(context: Context, minutes: Int = 5) {
        FocusTimerService.startRelaxBreak(context, minutes)
    }

    fun openActiveRecallBreak() {
        sessionStateManager.consumePostSessionPrompt()
        sessionStateManager.updateState { it.copy(phase = SessionPhase.ACTIVE_RECALL_BREAK) }
    }

    fun endRelaxBreak(context: Context) {
        FocusTimerService.endBreak(context)
    }

    fun saveRecallAndFinish(prompt1: String, prompt2: String, prompt3: String) {
        val sessionId = sessionState.value.lastCompletedSessionId
        viewModelScope.launch {
            if (prompt1.isNotBlank() || prompt2.isNotBlank() || prompt3.isNotBlank()) {
                repository.saveRecallNote(sessionId, prompt1, prompt2, prompt3)
            }
            resetToIdleState()
        }
    }

    fun dismissBreakSelector() {
        viewModelScope.launch { resetToIdleState() }
    }

    fun saveAllSettings(
        focusMinutes: Int,
        shortBreakMinutes: Int,
        longBreakMinutes: Int,
        cyclesBeforeLongBreak: Int,
        autoStartNext: Boolean,
        overlayHeading: String,
        overlayMessage: String,
        blockShorts: Boolean,
        blockNonWhitelisted: Boolean,
        blockSettingsInStrictMode: Boolean,
        breathingRhythm: BreathingRhythm,
        hapticFeedbackEnabled: Boolean,
        customPin: String,
        unlockTaskType: UnlockTaskType,
        pauseBreatheSeconds: Int,
        youtubeApiKey: String,
    ) {
        viewModelScope.launch {
            repository.preferences.updatePomodoroDefaults(
                focusMinutes = focusMinutes,
                shortBreakMinutes = shortBreakMinutes,
                longBreakMinutes = longBreakMinutes,
                cyclesBeforeLongBreak = cyclesBeforeLongBreak,
                autoStartNext = autoStartNext,
            )
            repository.preferences.setOverlayText(overlayHeading, overlayMessage)
            repository.preferences.updateBlockRules(
                blockShorts = blockShorts,
                blockNonWhitelistedChannels = blockNonWhitelisted,
                blockSettingsInStrictMode = blockSettingsInStrictMode,
            )
            repository.preferences.updateWellnessAndSecurity(
                breathingRhythm = breathingRhythm,
                hapticFeedbackEnabled = hapticFeedbackEnabled,
                customPin = customPin,
                unlockTaskType = unlockTaskType,
                pauseBreatheSeconds = pauseBreatheSeconds,
            )
            repository.preferences.setYoutubeApiKey(youtubeApiKey)
        }
    }

    fun consumeWhitelistNavigation() {
        sessionStateManager.consumeOpenWhitelistRequest()
    }

    fun consumeEmergencyExitNavigation() {
        sessionStateManager.consumeEmergencyExitRequest()
    }

    private suspend fun resetToIdleState() {
        val currentSettings = repository.preferences.getSettings()
        val defaultSec = currentSettings.selectedDurationMinutes * 60L
        sessionStateManager.updateState {
            it.copy(
                phase = SessionPhase.IDLE,
                totalSeconds = defaultSec,
                remainingSeconds = defaultSec,
                elapsedSeconds = 0L,
                studyGuardEnabled = currentSettings.studyGuardEnabled,
                strictModeEnabled = currentSettings.strictModeEnabled,
            )
        }
    }
}
