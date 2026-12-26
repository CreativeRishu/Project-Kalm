package com.kalm.app.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class FocusMode(val label: String) {
    STOPWATCH("Stopwatch"),
    TIMER("Timer"),
    POMODORO_SEQUENCE("Pomodoro"),
}

enum class SessionPhase {
    IDLE,
    FOCUSING,
    BREAK_SELECTOR,
    RELAX_BREAK,
    ACTIVE_RECALL_BREAK,
}

data class FocusSessionState(
    val phase: SessionPhase = SessionPhase.IDLE,
    val focusMode: FocusMode = FocusMode.POMODORO_SEQUENCE,
    val modeName: String = "Pomodoro 50/10 × 4",
    val totalSeconds: Long = 50 * 60L,
    val remainingSeconds: Long = 50 * 60L,
    val elapsedSeconds: Long = 0L,
    val currentRound: Int = 1,
    val totalRounds: Int = 4,
    val pomodoroFocusMin: Int = 50,
    val pomodoroBreakMin: Int = 10,
    val subjectTag: String = "Study",
    val subjectColorHex: String = "#88B09E",
    val studyGuardEnabled: Boolean = true,
    val strictModeEnabled: Boolean = false,
    val completedCycles: Int = 0,
    val sessionStartedAt: Long = 0L,
    val totalFocusedSecondsInSequence: Long = 0L,
    val distractionsBlocked: Int = 0,
    val channelsVisited: Set<String> = emptySet(),
    val lastCompletedSessionId: Long? = null,
    val pendingPostSessionRecordId: Long? = null,
    val overlayHeading: String = "Hold on",
    val overlayMessage: String = "This isn't on your study list",
    val blockShorts: Boolean = true,
    val blockNonWhitelistedChannels: Boolean = true,
    val blockSettingsInStrictMode: Boolean = true,
    val shouldOpenWhitelist: Boolean = false,
    val shouldOpenEmergencyExit: Boolean = false,
) {
    val isTimerRunning: Boolean
        get() = phase == SessionPhase.FOCUSING || phase == SessionPhase.RELAX_BREAK

    val isYouTubeStudyGuardActive: Boolean
        get() = phase == SessionPhase.FOCUSING && studyGuardEnabled

    val isYouTubeFullyBlocked: Boolean
        get() = phase == SessionPhase.RELAX_BREAK && studyGuardEnabled

    val isSettingsBlocked: Boolean
        get() = phase == SessionPhase.FOCUSING && strictModeEnabled && blockSettingsInStrictMode

    val progressFraction: Float
        get() = when {
            focusMode == FocusMode.STOPWATCH && phase == SessionPhase.FOCUSING -> {
                // Smooth 60-minute visual ring loop for multi-hour stopwatch
                ((elapsedSeconds % 3600L).toFloat() / 3600f).coerceIn(0.02f, 1f)
            }
            totalSeconds <= 0L -> 0f
            else -> (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
        }
}

class SessionStateManager {
    private val _state = MutableStateFlow(FocusSessionState())
    val state: StateFlow<FocusSessionState> = _state.asStateFlow()

    fun updateState(transform: (FocusSessionState) -> FocusSessionState) {
        _state.update(transform)
    }

    fun recordDistractionBlocked() {
        _state.update { it.copy(distractionsBlocked = it.distractionsBlocked + 1) }
    }

    fun recordChannelVisited(channelName: String) {
        val clean = channelName.trim()
        if (clean.isEmpty()) return
        _state.update { it.copy(channelsVisited = it.channelsVisited + clean) }
    }

    fun consumePostSessionPrompt() {
        _state.update { it.copy(pendingPostSessionRecordId = null) }
    }

    fun requestOpenWhitelist() {
        _state.update { it.copy(shouldOpenWhitelist = true) }
    }

    fun consumeOpenWhitelistRequest() {
        _state.update { it.copy(shouldOpenWhitelist = false) }
    }

    fun requestEmergencyExit() {
        _state.update { it.copy(shouldOpenEmergencyExit = true) }
    }

    fun consumeEmergencyExitRequest() {
        _state.update { it.copy(shouldOpenEmergencyExit = false) }
    }
}
