package com.kalm.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kalm.app.data.preferences.KalmSettings
import com.kalm.app.domain.FocusMode
import com.kalm.app.domain.FocusSessionState
import com.kalm.app.domain.SessionPhase
import com.kalm.app.service.FocusTimerService
import com.kalm.app.ui.theme.DeepCharcoal
import com.kalm.app.ui.theme.HairlineBorder
import com.kalm.app.ui.theme.KalmCard
import com.kalm.app.ui.theme.MutedSlate
import com.kalm.app.ui.theme.SageGreen
import com.kalm.app.ui.theme.SageGreenDark
import com.kalm.app.ui.theme.SageGreenSoft
import com.kalm.app.ui.theme.SoftPeach
import com.kalm.app.ui.theme.SoftPeachDark
import com.kalm.app.ui.theme.SoftPeachSoft
import com.kalm.app.ui.theme.SoftSand
import com.kalm.app.ui.theme.SoftWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FocusScreen(
    sessionState: FocusSessionState,
    settings: KalmSettings,
    selectedTimerMinutes: Int,
    pomoFocusMin: Int,
    pomoBreakMin: Int,
    pomoRounds: Int,
    sessionGoalText: String,
    onSessionGoalChanged: (String) -> Unit,
    onSelectFocusMode: (FocusMode) -> Unit,
    onSelectTimerMinutes: (Int) -> Unit,
    onSelectPomodoroConfig: (Int, Int, Int) -> Unit,
    onUpdateLeisureLimit: (Int, Boolean) -> Unit,
    onUpdateLeisureMaxExtensions: (Int) -> Unit,
    onToggleStudyGuard: (Boolean) -> Unit,
    onToggleFloatingTimer: (Boolean) -> Unit,
    onToggleStrictMode: (Boolean) -> Unit,
    onStartSession: () -> Unit,
    onFinishStopwatch: () -> Unit,
    onStopSession: () -> Unit,
    onRequestStrictUnlock: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFocusing = sessionState.phase == SessionPhase.FOCUSING
    val animatedProgress by animateFloatAsState(
        targetValue = sessionState.progressFraction,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "timerProgress",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header + Status + Settings Gear
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(text = "Kalm", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = if (isFocusing) sessionState.modeName else "Calm focus & app guard",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                StatusPill(sessionState = sessionState)
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = DeepCharcoal,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3-Mode Selector Pill (Stopwatch / Timer / Pomodoro)
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = SoftWhite,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FocusMode.entries.forEach { mode ->
                    val selected = sessionState.focusMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (selected) SageGreenSoft else Color.Transparent)
                            .clickable(enabled = !isFocusing) { onSelectFocusMode(mode) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) SageGreenDark else MutedSlate,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Circular Timer Ring
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(220.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 14.dp.toPx()
                drawArc(
                    color = SoftSand,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                drawArc(
                    color = if (isFocusing) SageGreen else SageGreen.copy(alpha = 0.72f),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val displaySeconds = if (sessionState.focusMode == FocusMode.STOPWATCH && isFocusing) {
                    sessionState.elapsedSeconds
                } else {
                    sessionState.remainingSeconds
                }
                Text(
                    text = FocusTimerService.formatTime(displaySeconds),
                    style = MaterialTheme.typography.displayLarge,
                )
                Spacer(modifier = Modifier.height(4.dp))
                val subtitle = when {
                    isFocusing && sessionState.focusMode == FocusMode.POMODORO_SEQUENCE ->
                        "Round ${sessionState.currentRound}/${sessionState.totalRounds} • ${sessionState.subjectTag}"
                    isFocusing && sessionState.focusMode == FocusMode.STOPWATCH ->
                        "Deep Study • ${sessionState.subjectTag}"
                    isFocusing -> "${sessionState.modeName} • ${sessionState.subjectTag}"
                    else -> sessionState.modeName
                }
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (!isFocusing) {
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = sessionGoalText,
                onValueChange = onSessionGoalChanged,
                label = { Text("What is this session for?") },
                placeholder = { Text("e.g. Organic Chemistry Ch. 4, Mock Review...") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SoftWhite,
                    unfocusedContainerColor = SoftWhite,
                    focusedBorderColor = SageGreen,
                    unfocusedBorderColor = HairlineBorder,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Completely Adjustable Study / Break Sliders (when IDLE)
        if (!isFocusing && sessionState.focusMode != FocusMode.STOPWATCH) {
            Spacer(modifier = Modifier.height(18.dp))
            KalmCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (sessionState.focusMode == FocusMode.TIMER) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Study Duration", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = formatMinutesLabel(selectedTimerMinutes),
                                style = MaterialTheme.typography.labelLarge,
                                color = SageGreenDark,
                            )
                        }
                        Slider(
                            value = selectedTimerMinutes.toFloat(),
                            onValueChange = { onSelectTimerMinutes(it.roundToInt()) },
                            valueRange = 5f..360f,
                            colors = SliderDefaults.colors(
                                thumbColor = SageGreen,
                                activeTrackColor = SageGreen,
                                inactiveTrackColor = SoftSand,
                            ),
                        )
                    } else {
                        // Fully adjustable Pomodoro: Study Time, Break Time, and Rounds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Study Time", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "$pomoFocusMin min",
                                style = MaterialTheme.typography.labelLarge,
                                color = SageGreenDark,
                            )
                        }
                        Slider(
                            value = pomoFocusMin.toFloat(),
                            onValueChange = { onSelectPomodoroConfig(it.roundToInt(), pomoBreakMin, pomoRounds) },
                            valueRange = 5f..120f,
                            colors = SliderDefaults.colors(
                                thumbColor = SageGreen,
                                activeTrackColor = SageGreen,
                                inactiveTrackColor = SoftSand,
                            ),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Break Time", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "$pomoBreakMin min",
                                style = MaterialTheme.typography.labelLarge,
                                color = SageGreenDark,
                            )
                        }
                        Slider(
                            value = pomoBreakMin.toFloat(),
                            onValueChange = { onSelectPomodoroConfig(pomoFocusMin, it.roundToInt(), pomoRounds) },
                            valueRange = 1f..45f,
                            colors = SliderDefaults.colors(
                                thumbColor = SageGreen,
                                activeTrackColor = SageGreen,
                                inactiveTrackColor = SoftSand,
                            ),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Rounds ($pomoRounds × ${pomoFocusMin}m = ${formatMinutesLabel(pomoRounds * pomoFocusMin)})",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StepperCircleButton("-") {
                                    onSelectPomodoroConfig(pomoFocusMin, pomoBreakMin, (pomoRounds - 1).coerceAtLeast(1))
                                }
                                StepperCircleButton("+") {
                                    onSelectPomodoroConfig(pomoFocusMin, pomoBreakMin, (pomoRounds + 1).coerceAtMost(10))
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Study Guard & Strict Mode Toggle Pills
        KalmCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TogglePillRow(
                    icon = {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SageGreenSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = SageGreenDark,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    title = "App Guard",
                    subtitle = "Blocks Shorts, non-whitelisted YouTube & chosen apps",
                    checked = sessionState.studyGuardEnabled,
                    enabled = !(isFocusing && sessionState.strictModeEnabled),
                    accentColor = SageGreen,
                    onCheckedChange = onToggleStudyGuard,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(HairlineBorder),
                )

                TogglePillRow(
                    icon = {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SoftPeachSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = SoftPeachDark,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    title = "Strict Mode",
                    subtitle = "Locks guard & requires cooldown to end",
                    checked = sessionState.strictModeEnabled,
                    enabled = !isFocusing,
                    accentColor = SoftPeach,
                    onCheckedChange = onToggleStrictMode,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(HairlineBorder),
                )

                TogglePillRow(
                    icon = {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SageGreenSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = SageGreenDark,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    title = "Floating Timer Window",
                    subtitle = "Optional draggable clock pill over other apps",
                    checked = settings.floatingTimerEnabled,
                    enabled = true,
                    accentColor = SageGreen,
                    onCheckedChange = onToggleFloatingTimer,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Leisure YouTube Limit & Streak Card (No limit for educational channels)
        LeisureLimitCard(
            settings = settings,
            enabled = !isFocusing,
            onUpdateLimit = onUpdateLeisureLimit,
            onUpdateMaxExtensions = onUpdateLeisureMaxExtensions,
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Primary Action Button
        if (!isFocusing) {
            Button(
                onClick = onStartSession,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SageGreen,
                    contentColor = SoftWhite,
                ),
            ) {
                Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Start Session",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = SoftWhite,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        } else if (sessionState.strictModeEnabled) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .clickable(onClick = onRequestStrictUnlock),
                shape = RoundedCornerShape(99.dp),
                color = SoftPeachSoft,
                border = BorderStroke(1.dp, SoftPeach),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = SoftPeachDark,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Strict Mode • Tap to Unlock",
                        style = MaterialTheme.typography.labelLarge,
                        color = SoftPeachDark,
                    )
                }
            }
        } else if (sessionState.focusMode == FocusMode.STOPWATCH) {
            Button(
                onClick = onFinishStopwatch,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SageGreen,
                    contentColor = SoftWhite,
                ),
            ) {
                Icon(imageVector = Icons.Rounded.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Finish & Save Session",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = SoftWhite,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        } else {
            Button(
                onClick = onStopSession,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SoftPeachSoft,
                    contentColor = SoftPeachDark,
                ),
                border = BorderStroke(1.dp, SoftPeach),
            ) {
                Icon(imageVector = Icons.Rounded.Stop, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "End Session Early",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = SoftPeachDark,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun LeisureLimitCard(
    settings: KalmSettings,
    enabled: Boolean,
    onUpdateLimit: (Int, Boolean) -> Unit,
    onUpdateMaxExtensions: (Int) -> Unit,
) {
    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val usedMin = if (settings.leisureLastDate == todayStr) {
        (settings.leisureUsedSecondsToday / 60L).toInt()
    } else {
        0
    }
    val progress = (usedMin.toFloat() / settings.dailyLeisureLimitMinutes.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    KalmCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily Leisure YouTube Limit", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Educational channels have no limit",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = SageGreenSoft,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = SageGreenDark,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "${settings.leisureStreakDays}d streak",
                            style = MaterialTheme.typography.labelMedium,
                            color = SageGreenDark,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${usedMin}m / ${settings.dailyLeisureLimitMinutes}m used today",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (usedMin >= settings.dailyLeisureLimitMinutes) SoftPeachDark else DeepCharcoal,
                )
                Switch(
                    checked = settings.leisureLimitEnabled,
                    onCheckedChange = { onUpdateLimit(settings.dailyLeisureLimitMinutes, it) },
                    enabled = enabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SoftWhite,
                        checkedTrackColor = SageGreen,
                        uncheckedThumbColor = SoftWhite,
                        uncheckedTrackColor = SoftSand,
                    ),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(SoftSand),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (usedMin >= settings.dailyLeisureLimitMinutes) SoftPeach else SageGreen),
                )
            }

            if (settings.leisureLimitEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = SageGreenSoft,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(99.dp))
                            .clickable(enabled = enabled && settings.dailyLeisureLimitMinutes > 5) {
                                onUpdateLimit((settings.dailyLeisureLimitMinutes - 5).coerceAtLeast(5), true)
                            },
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "− 5 min",
                                style = MaterialTheme.typography.labelLarge,
                                color = SageGreenDark,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = SoftPeachSoft,
                        border = BorderStroke(1.dp, SoftPeach),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(99.dp))
                            .clickable(enabled = enabled && settings.dailyLeisureLimitMinutes < 240) {
                                onUpdateLimit((settings.dailyLeisureLimitMinutes + 10).coerceAtMost(240), true)
                            },
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+ 10 min (Unlock)",
                                style = MaterialTheme.typography.labelLarge,
                                color = SoftPeachDark,
                            )
                        }
                    }
                }

                Text(
                    text = "+5m extensions per day (${settings.leisureMaxDailyExtensions}×)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..6).forEach { count ->
                        val selected = settings.leisureMaxDailyExtensions == count
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (selected) SageGreenSoft else SoftSand,
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable(enabled = enabled) {
                                    onUpdateMaxExtensions(count)
                                },
                        ) {
                            Text(
                                text = "${count}×",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) SageGreenDark else DeepCharcoal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperCircleButton(label: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = SoftSand,
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = label, style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
        }
    }
}

private fun formatMinutesLabel(minutes: Int): String {
    val hrs = minutes / 60
    val mins = minutes % 60
    return if (hrs > 0 && mins > 0) "${hrs}h ${mins}m"
    else if (hrs > 0) "${hrs}h"
    else "${mins}m"
}

@Composable
private fun StatusPill(sessionState: FocusSessionState) {
    val (bg, border, textColor, label) = when {
        sessionState.phase == SessionPhase.FOCUSING && sessionState.strictModeEnabled ->
            listOf(SoftPeachSoft, SoftPeach, SoftPeachDark, "Strict Lock")
        sessionState.phase == SessionPhase.FOCUSING && sessionState.studyGuardEnabled ->
            listOf(SageGreenSoft, SageGreen, SageGreenDark, "App Guard")
        sessionState.phase == SessionPhase.FOCUSING ->
            listOf(SageGreenSoft, SageGreen, SageGreenDark, "Focusing")
        else ->
            listOf(SoftWhite, HairlineBorder, MutedSlate, "Leisure")
    }

    Surface(
        shape = RoundedCornerShape(99.dp),
        color = bg as Color,
        border = BorderStroke(1.dp, border as Color),
    ) {
        Text(
            text = label as String,
            style = MaterialTheme.typography.labelMedium,
            color = textColor as Color,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun TogglePillRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            icon()
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SoftWhite,
                checkedTrackColor = accentColor,
                uncheckedThumbColor = SoftWhite,
                uncheckedTrackColor = SoftSand,
                uncheckedBorderColor = HairlineBorder,
            ),
        )
    }
}
