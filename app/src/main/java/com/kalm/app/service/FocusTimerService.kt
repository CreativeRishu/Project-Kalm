package com.kalm.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.kalm.app.KalmApplication
import com.kalm.app.MainActivity
import com.kalm.app.R
import com.kalm.app.data.local.StudySessionRecord
import com.kalm.app.domain.FocusMode
import com.kalm.app.domain.SessionPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FocusTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private var floatingTimerText: TextView? = null
    private var floatingParams: WindowManager.LayoutParams? = null

    private val app: KalmApplication
        get() = application as KalmApplication

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_STOPWATCH -> {
                val subjectTag = intent.getStringExtra(EXTRA_SUBJECT_TAG) ?: "Study"
                val subjectColor = intent.getStringExtra(EXTRA_SUBJECT_COLOR) ?: "#88B09E"
                val studyGuard = intent.getBooleanExtra(EXTRA_STUDY_GUARD, true)
                val strictMode = intent.getBooleanExtra(EXTRA_STRICT_MODE, false)
                startStopwatch(subjectTag, subjectColor, studyGuard, strictMode)
            }

            ACTION_START_TIMER -> {
                val durationMinutes = intent.getIntExtra(EXTRA_DURATION_MINUTES, 60).coerceAtLeast(1)
                val subjectTag = intent.getStringExtra(EXTRA_SUBJECT_TAG) ?: "Study"
                val subjectColor = intent.getStringExtra(EXTRA_SUBJECT_COLOR) ?: "#88B09E"
                val studyGuard = intent.getBooleanExtra(EXTRA_STUDY_GUARD, true)
                val strictMode = intent.getBooleanExtra(EXTRA_STRICT_MODE, false)
                startCountdownTimer(durationMinutes, subjectTag, subjectColor, studyGuard, strictMode)
            }

            ACTION_START_POMODORO -> {
                val focusMin = intent.getIntExtra(EXTRA_POMO_FOCUS_MIN, 50).coerceAtLeast(1)
                val breakMin = intent.getIntExtra(EXTRA_POMO_BREAK_MIN, 10).coerceAtLeast(1)
                val rounds = intent.getIntExtra(EXTRA_POMO_ROUNDS, 4).coerceAtLeast(1)
                val subjectTag = intent.getStringExtra(EXTRA_SUBJECT_TAG) ?: "Study"
                val subjectColor = intent.getStringExtra(EXTRA_SUBJECT_COLOR) ?: "#88B09E"
                val studyGuard = intent.getBooleanExtra(EXTRA_STUDY_GUARD, true)
                val strictMode = intent.getBooleanExtra(EXTRA_STRICT_MODE, false)
                startPomodoroSequence(focusMin, breakMin, rounds, subjectTag, subjectColor, studyGuard, strictMode)
            }

            ACTION_FINISH_STOPWATCH -> {
                finishStopwatchAndSave()
            }

            ACTION_STOP_FOCUS -> {
                val endedViaImpulse = intent.getBooleanExtra(EXTRA_ENDED_VIA_IMPULSE, false)
                stopFocusEarly(endedViaImpulse)
            }

            ACTION_START_RELAX_BREAK -> {
                val breakMinutes = intent.getIntExtra(EXTRA_DURATION_MINUTES, 5).coerceAtLeast(1)
                startStandaloneRelaxBreak(breakMinutes)
            }

            ACTION_END_BREAK -> {
                timerJob?.cancel()
                resetToIdle()
            }
        }
        return START_NOT_STICKY
    }

    private fun startStopwatch(
        subjectTag: String,
        subjectColor: String,
        studyGuardEnabled: Boolean,
        strictModeEnabled: Boolean,
    ) {
        timerJob?.cancel()
        val now = System.currentTimeMillis()
        app.sessionStateManager.updateState {
            it.copy(
                phase = SessionPhase.FOCUSING,
                focusMode = FocusMode.STOPWATCH,
                modeName = "Deep Study",
                totalSeconds = 0L,
                remainingSeconds = 0L,
                elapsedSeconds = 0L,
                subjectTag = subjectTag,
                subjectColorHex = subjectColor,
                studyGuardEnabled = studyGuardEnabled,
                strictModeEnabled = strictModeEnabled,
                sessionStartedAt = now,
                totalFocusedSecondsInSequence = 0L,
                distractionsBlocked = 0,
                channelsVisited = emptySet(),
            )
        }

        promoteToForeground(
            title = "Deep Study • $subjectTag",
            body = "00:00 elapsed" + if (studyGuardEnabled) " • Guard ON" else "",
        )

        timerJob = serviceScope.launch {
            var elapsed = 0L
            while (true) {
                delay(1000L)
                elapsed += 1L
                app.sessionStateManager.updateState { it.copy(elapsedSeconds = elapsed) }
                updateNotification(
                    title = "Deep Study • $subjectTag",
                    body = "${formatTime(elapsed)} elapsed" + if (studyGuardEnabled) " • Guard ON" else "",
                )
            }
        }
    }

    private fun finishStopwatchAndSave() {
        timerJob?.cancel()
        val snapshot = app.sessionStateManager.state.value
        val elapsedMinutes = (snapshot.elapsedSeconds / 60L).toInt().coerceAtLeast(1)
        saveAndPromptPostSession(
            mode = "Deep Study (Stopwatch)",
            durationMinutes = elapsedMinutes,
            targetMinutes = elapsedMinutes,
            status = "Completed",
        )
    }

    private fun startCountdownTimer(
        durationMinutes: Int,
        subjectTag: String,
        subjectColor: String,
        studyGuardEnabled: Boolean,
        strictModeEnabled: Boolean,
    ) {
        timerJob?.cancel()
        val totalSec = durationMinutes * 60L
        val now = System.currentTimeMillis()
        val label = if (durationMinutes >= 60 && durationMinutes % 60 == 0) {
            "Timer ${durationMinutes / 60}h"
        } else {
            "Timer ${durationMinutes}m"
        }

        app.sessionStateManager.updateState {
            it.copy(
                phase = SessionPhase.FOCUSING,
                focusMode = FocusMode.TIMER,
                modeName = label,
                totalSeconds = totalSec,
                remainingSeconds = totalSec,
                elapsedSeconds = 0L,
                subjectTag = subjectTag,
                subjectColorHex = subjectColor,
                studyGuardEnabled = studyGuardEnabled,
                strictModeEnabled = strictModeEnabled,
                sessionStartedAt = now,
                totalFocusedSecondsInSequence = 0L,
                distractionsBlocked = 0,
                channelsVisited = emptySet(),
            )
        }

        promoteToForeground(
            title = "$label • $subjectTag",
            body = "${formatTime(totalSec)} remaining",
        )

        timerJob = serviceScope.launch {
            var remaining = totalSec
            while (remaining > 0L) {
                delay(1000L)
                remaining -= 1L
                app.sessionStateManager.updateState {
                    it.copy(remainingSeconds = remaining, elapsedSeconds = totalSec - remaining)
                }
                updateNotification(
                    title = "$label • $subjectTag",
                    body = "${formatTime(remaining)} remaining",
                )
            }
            saveAndPromptPostSession(
                mode = label,
                durationMinutes = durationMinutes,
                targetMinutes = durationMinutes,
                status = "Completed",
            )
        }
    }

    private fun startPomodoroSequence(
        focusMin: Int,
        breakMin: Int,
        rounds: Int,
        subjectTag: String,
        subjectColor: String,
        studyGuardEnabled: Boolean,
        strictModeEnabled: Boolean,
    ) {
        timerJob?.cancel()
        val now = System.currentTimeMillis()
        val sequenceLabel = "Pomodoro $focusMin/$breakMin × $rounds"

        app.sessionStateManager.updateState {
            it.copy(
                phase = SessionPhase.FOCUSING,
                focusMode = FocusMode.POMODORO_SEQUENCE,
                modeName = sequenceLabel,
                currentRound = 1,
                totalRounds = rounds,
                pomodoroFocusMin = focusMin,
                pomodoroBreakMin = breakMin,
                totalSeconds = focusMin * 60L,
                remainingSeconds = focusMin * 60L,
                elapsedSeconds = 0L,
                subjectTag = subjectTag,
                subjectColorHex = subjectColor,
                studyGuardEnabled = studyGuardEnabled,
                strictModeEnabled = strictModeEnabled,
                sessionStartedAt = now,
                totalFocusedSecondsInSequence = 0L,
                distractionsBlocked = 0,
                channelsVisited = emptySet(),
            )
        }

        timerJob = serviceScope.launch {
            var totalFocusedSec = 0L
            for (round in 1..rounds) {
                val focusTotalSec = focusMin * 60L
                app.sessionStateManager.updateState {
                    it.copy(
                        phase = SessionPhase.FOCUSING,
                        currentRound = round,
                        totalSeconds = focusTotalSec,
                        remainingSeconds = focusTotalSec,
                    )
                }
                promoteToForeground(
                    title = "Round $round/$rounds • $subjectTag",
                    body = "${formatTime(focusTotalSec)} focus remaining",
                )

                var rem = focusTotalSec
                while (rem > 0L) {
                    delay(1000L)
                    rem -= 1L
                    totalFocusedSec += 1L
                    app.sessionStateManager.updateState {
                        it.copy(
                            remainingSeconds = rem,
                            totalFocusedSecondsInSequence = totalFocusedSec,
                        )
                    }
                    updateNotification(
                        title = "Round $round/$rounds • $subjectTag",
                        body = "${formatTime(rem)} focus remaining",
                    )
                }

                // Run break automatically between rounds (not after final round)
                if (round < rounds) {
                    val breakTotalSec = breakMin * 60L
                    app.sessionStateManager.updateState {
                        it.copy(
                            phase = SessionPhase.RELAX_BREAK,
                            totalSeconds = breakTotalSec,
                            remainingSeconds = breakTotalSec,
                        )
                    }
                    var breakRem = breakTotalSec
                    while (breakRem > 0L) {
                        delay(1000L)
                        breakRem -= 1L
                        app.sessionStateManager.updateState { it.copy(remainingSeconds = breakRem) }
                        updateNotification(
                            title = "Break ($round/$rounds) • Rest your eyes",
                            body = "${formatTime(breakRem)} remaining",
                        )
                    }
                }
            }

            // Roll entire sequence into ONE grouped StudySessionRecord
            val totalMinutes = (totalFocusedSec / 60L).toInt().coerceAtLeast(1)
            saveAndPromptPostSession(
                mode = sequenceLabel,
                durationMinutes = totalMinutes,
                targetMinutes = focusMin * rounds,
                status = "Completed",
            )
        }
    }

    private fun stopFocusEarly(endedViaImpulse: Boolean) {
        timerJob?.cancel()
        val snapshot = app.sessionStateManager.state.value
        val focusedSec = when (snapshot.focusMode) {
            FocusMode.STOPWATCH -> snapshot.elapsedSeconds
            FocusMode.TIMER -> snapshot.elapsedSeconds
            FocusMode.POMODORO_SEQUENCE -> snapshot.totalFocusedSecondsInSequence
        }
        val elapsedMinutes = (focusedSec / 60L).toInt()
        if (elapsedMinutes >= 1) {
            val targetMin = when (snapshot.focusMode) {
                FocusMode.STOPWATCH -> elapsedMinutes
                FocusMode.TIMER -> (snapshot.totalSeconds / 60L).toInt().coerceAtLeast(1)
                FocusMode.POMODORO_SEQUENCE -> snapshot.pomodoroFocusMin * snapshot.totalRounds
            }
            saveAndPromptPostSession(
                mode = snapshot.modeName,
                durationMinutes = elapsedMinutes,
                targetMinutes = targetMin,
                status = if (endedViaImpulse) "Ended Early via Impulse Task" else "Ended Early",
            )
        } else {
            resetToIdle()
        }
    }

    private fun saveAndPromptPostSession(
        mode: String,
        durationMinutes: Int,
        targetMinutes: Int,
        status: String,
    ) {
        val snapshot = app.sessionStateManager.state.value
        val endedAt = System.currentTimeMillis()
        serviceScope.launch(Dispatchers.IO) {
            val recordId = app.repository.recordSession(
                StudySessionRecord(
                    startTime = snapshot.sessionStartedAt.takeIf { it > 0L } ?: (endedAt - durationMinutes * 60_000L),
                    endTime = endedAt,
                    durationMinutes = durationMinutes,
                    targetMinutes = targetMinutes,
                    mode = mode,
                    subjectTag = snapshot.subjectTag,
                    subjectColorHex = snapshot.subjectColorHex,
                    status = status,
                    strictModeUsed = snapshot.strictModeEnabled,
                    distractionsBlocked = snapshot.distractionsBlocked,
                    whatIDid = "",
                    channelsVisited = snapshot.channelsVisited.joinToString(", "),
                ),
            )
            val settings = app.preferences.getSettings()
            app.sessionStateManager.updateState {
                it.copy(
                    phase = SessionPhase.IDLE,
                    remainingSeconds = settings.selectedDurationMinutes * 60L,
                    totalSeconds = settings.selectedDurationMinutes * 60L,
                    elapsedSeconds = 0L,
                    lastCompletedSessionId = recordId,
                    pendingPostSessionRecordId = recordId,
                    strictModeEnabled = false,
                )
            }
            app.preferences.setStrictModeEnabled(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun startStandaloneRelaxBreak(durationMinutes: Int) {
        timerJob?.cancel()
        val totalSec = durationMinutes * 60L
        app.sessionStateManager.updateState {
            it.copy(
                phase = SessionPhase.RELAX_BREAK,
                totalSeconds = totalSec,
                remainingSeconds = totalSec,
            )
        }
        promoteToForeground(
            title = "Relax Break • Rest your eyes",
            body = "${formatTime(totalSec)} remaining",
        )
        timerJob = serviceScope.launch {
            var remaining = totalSec
            while (remaining > 0L) {
                delay(1000L)
                remaining -= 1L
                app.sessionStateManager.updateState { it.copy(remainingSeconds = remaining) }
                updateNotification(
                    title = "Relax Break • Rest your eyes",
                    body = "${formatTime(remaining)} remaining",
                )
            }
            resetToIdle()
        }
    }

    private fun resetToIdle() {
        serviceScope.launch {
            val settings = app.preferences.getSettings()
            val defaultSec = settings.selectedDurationMinutes * 60L
            app.sessionStateManager.updateState {
                it.copy(
                    phase = SessionPhase.IDLE,
                    modeName = settings.selectedModeName,
                    totalSeconds = defaultSec,
                    remainingSeconds = defaultSec,
                    elapsedSeconds = 0L,
                    studyGuardEnabled = settings.studyGuardEnabled,
                    strictModeEnabled = settings.strictModeEnabled,
                )
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun promoteToForeground(title: String, body: String) {
        val notification = buildNotification(title, body, ongoing = true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(title: String, body: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(title, body, ongoing = true))
        syncFloatingTimer(body.substringBefore(" "))
    }

    private fun syncFloatingTimer(timeText: String) {
        serviceScope.launch {
            val enabled = app.preferences.getSettings().floatingTimerEnabled
            if (!enabled || !Settings.canDrawOverlays(this@FocusTimerService)) {
                removeFloatingTimer()
                return@launch
            }
            if (floatingView == null) {
                showFloatingTimer(timeText)
            } else {
                floatingTimerText?.text = timeText
            }
        }
    }

    private fun showFloatingTimer(initialTime: String) {
        val wm = windowManager ?: return
        val density = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(14), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F5FFFFFF"))
                cornerRadius = dp(99).toFloat()
                setStroke(dp(1), Color.parseColor("#88B09E"))
            }
        }

        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#88B09E"))
            }
        }
        container.addView(dot, LinearLayout.LayoutParams(dp(8), dp(8)).apply { marginEnd = dp(8) })

        val tv = TextView(this).apply {
            text = initialTime
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Color.parseColor("#2D3134"))
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        floatingTimerText = tv
        container.addView(tv)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(16)
            y = dp(96)
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (touchX - event.rawX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (kotlin.math.abs(dx) > 6 || kotlin.math.abs(dy) > 6) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    runCatching { wm.updateViewLayout(container, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val intent = Intent(this@FocusTimerService, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                        startActivity(intent)
                    }
                    true
                }
                else -> false
            }
        }

        runCatching {
            wm.addView(container, params)
            floatingView = container
            floatingParams = params
        }
    }

    private fun removeFloatingTimer() {
        val view = floatingView ?: return
        runCatching { windowManager?.removeViewImmediate(view) }
        floatingView = null
        floatingTimerText = null
        floatingParams = null
    }

    private fun buildNotification(title: String, body: String, ongoing: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_kalm_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pendingIntent)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setAutoCancel(!ongoing)
            .setShowWhen(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()
    }

    private fun ensureNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Kalm Focus Timer",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shows active Focus and Relax Break timers."
        }
        nm.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        removeFloatingTimer()
        timerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "kalm_focus_timer"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START_STOPWATCH = "com.kalm.app.action.START_STOPWATCH"
        const val ACTION_FINISH_STOPWATCH = "com.kalm.app.action.FINISH_STOPWATCH"
        const val ACTION_START_TIMER = "com.kalm.app.action.START_TIMER"
        const val ACTION_START_POMODORO = "com.kalm.app.action.START_POMODORO"
        const val ACTION_STOP_FOCUS = "com.kalm.app.action.STOP_FOCUS"
        const val ACTION_START_RELAX_BREAK = "com.kalm.app.action.START_RELAX_BREAK"
        const val ACTION_END_BREAK = "com.kalm.app.action.END_BREAK"

        const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
        const val EXTRA_POMO_FOCUS_MIN = "extra_pomo_focus"
        const val EXTRA_POMO_BREAK_MIN = "extra_pomo_break"
        const val EXTRA_POMO_ROUNDS = "extra_pomo_rounds"
        const val EXTRA_SUBJECT_TAG = "extra_subject_tag"
        const val EXTRA_SUBJECT_COLOR = "extra_subject_color"
        const val EXTRA_STUDY_GUARD = "extra_study_guard"
        const val EXTRA_STRICT_MODE = "extra_strict_mode"
        const val EXTRA_ENDED_VIA_IMPULSE = "extra_ended_via_impulse"

        fun startStopwatch(
            context: Context,
            subjectTag: String,
            subjectColor: String,
            studyGuardEnabled: Boolean,
            strictModeEnabled: Boolean,
        ) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START_STOPWATCH
                putExtra(EXTRA_SUBJECT_TAG, subjectTag)
                putExtra(EXTRA_SUBJECT_COLOR, subjectColor)
                putExtra(EXTRA_STUDY_GUARD, studyGuardEnabled)
                putExtra(EXTRA_STRICT_MODE, strictModeEnabled)
            }
            context.startForegroundService(intent)
        }

        fun finishStopwatch(context: Context) {
            context.startService(
                Intent(context, FocusTimerService::class.java).apply { action = ACTION_FINISH_STOPWATCH },
            )
        }

        fun startTimer(
            context: Context,
            durationMinutes: Int,
            subjectTag: String,
            subjectColor: String,
            studyGuardEnabled: Boolean,
            strictModeEnabled: Boolean,
        ) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START_TIMER
                putExtra(EXTRA_DURATION_MINUTES, durationMinutes)
                putExtra(EXTRA_SUBJECT_TAG, subjectTag)
                putExtra(EXTRA_SUBJECT_COLOR, subjectColor)
                putExtra(EXTRA_STUDY_GUARD, studyGuardEnabled)
                putExtra(EXTRA_STRICT_MODE, strictModeEnabled)
            }
            context.startForegroundService(intent)
        }

        fun startPomodoroSequence(
            context: Context,
            focusMin: Int,
            breakMin: Int,
            rounds: Int,
            subjectTag: String,
            subjectColor: String,
            studyGuardEnabled: Boolean,
            strictModeEnabled: Boolean,
        ) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START_POMODORO
                putExtra(EXTRA_POMO_FOCUS_MIN, focusMin)
                putExtra(EXTRA_POMO_BREAK_MIN, breakMin)
                putExtra(EXTRA_POMO_ROUNDS, rounds)
                putExtra(EXTRA_SUBJECT_TAG, subjectTag)
                putExtra(EXTRA_SUBJECT_COLOR, subjectColor)
                putExtra(EXTRA_STUDY_GUARD, studyGuardEnabled)
                putExtra(EXTRA_STRICT_MODE, strictModeEnabled)
            }
            context.startForegroundService(intent)
        }

        fun stopFocus(context: Context, endedViaImpulse: Boolean = false) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_STOP_FOCUS
                putExtra(EXTRA_ENDED_VIA_IMPULSE, endedViaImpulse)
            }
            context.startService(intent)
        }

        fun startRelaxBreak(context: Context, durationMinutes: Int) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START_RELAX_BREAK
                putExtra(EXTRA_DURATION_MINUTES, durationMinutes)
            }
            context.startForegroundService(intent)
        }

        fun endBreak(context: Context) {
            context.startService(
                Intent(context, FocusTimerService::class.java).apply { action = ACTION_END_BREAK },
            )
        }

        fun formatTime(totalSeconds: Long): String {
            val clamped = totalSeconds.coerceAtLeast(0L)
            val hours = clamped / 3600L
            val mins = (clamped % 3600L) / 60L
            val secs = clamped % 60L
            return if (hours > 0L) {
                "%d:%02d:%02d".format(hours, mins, secs)
            } else {
                "%02d:%02d".format(mins, secs)
            }
        }
    }
}
