package com.kalm.app.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kalm.app.data.preferences.UnlockTaskType
import com.kalm.app.ui.theme.DeepCharcoal
import com.kalm.app.ui.theme.DustyLavender
import com.kalm.app.ui.theme.DustyLavenderDark
import com.kalm.app.ui.theme.DustyLavenderSoft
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
import com.kalm.app.ui.theme.WarmCream
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun EndStudyCooldownDialog(
    sessionLabel: String,
    onConfirmEnd: () -> Unit,
    onKeepStudying: () -> Unit,
) {
    var step by remember { mutableIntStateOf(0) } // 0 = Reminder, 1 = 60s Cooldown

    Dialog(
        onDismissRequest = { /* Unclosable by outside tap or back press */ },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = WarmCream,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = SoftPeachSoft,
                    border = BorderStroke(1.dp, SoftPeach),
                ) {
                    Text(
                        text = if (step == 0) "Mindful Check-in" else "60s Study Cooldown",
                        style = MaterialTheme.typography.labelMedium,
                        color = SoftPeachDark,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (step == 0) {
                    KalmCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = "Protect your focus?",
                                style = MaterialTheme.typography.headlineMedium,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "You're currently in \"$sessionLabel\". Ending study mode early breaks your flow—take a breath before deciding.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MutedSlate,
                                textAlign = TextAlign.Center,
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Button(
                                onClick = onKeepStudying,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(99.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SageGreen,
                                    contentColor = SoftWhite,
                                ),
                            ) {
                                Text("Keep Studying")
                            }

                            TextButton(onClick = { step = 1 }) {
                                Text(
                                    text = "End anyway (60s cooldown)",
                                    color = SoftPeachDark,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                } else {
                    PauseBreatheCooldown(
                        totalSeconds = 60,
                        onUnlocked = onConfirmEnd,
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    TextButton(onClick = onKeepStudying) {
                        Text(
                            text = "Nevermind, Keep Studying",
                            style = MaterialTheme.typography.labelLarge,
                            color = MutedSlate,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ImpulseBreakingDialog(
    configuredTask: UnlockTaskType,
    pauseBreatheSeconds: Int,
    reasonLabel: String,
    onUnlocked: () -> Unit,
    onCancel: () -> Unit,
) {
    val activeTask = remember(configuredTask) {
        if (configuredTask == UnlockTaskType.RANDOM) {
            listOf(
                UnlockTaskType.MINDFUL_TYPING,
                UnlockTaskType.PAUSE_BREATHE,
                UnlockTaskType.QUICK_MATH,
                UnlockTaskType.MEMORY_PATTERN,
            ).random()
        } else {
            configuredTask
        }
    }

    Dialog(
        onDismissRequest = { /* Unclosable by outside tap or back press */ },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = WarmCream,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = SoftPeachSoft,
                    border = BorderStroke(1.dp, SoftPeach),
                ) {
                    Text(
                        text = reasonLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = SoftPeachDark,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                when (activeTask) {
                    UnlockTaskType.MINDFUL_TYPING,
                    UnlockTaskType.RANDOM -> MindfulTypingChallenge(onUnlocked = onUnlocked)

                    UnlockTaskType.PAUSE_BREATHE -> PauseBreatheCooldown(
                        totalSeconds = pauseBreatheSeconds,
                        onUnlocked = onUnlocked,
                    )

                    UnlockTaskType.QUICK_MATH -> QuickMathChainChallenge(onUnlocked = onUnlocked)

                    UnlockTaskType.MEMORY_PATTERN -> MemoryPatternTapChallenge(onUnlocked = onUnlocked)
                }

                Spacer(modifier = Modifier.height(18.dp))

                TextButton(onClick = onCancel) {
                    Text(
                        text = "Nevermind, Keep Focusing",
                        style = MaterialTheme.typography.labelLarge,
                        color = MutedSlate,
                    )
                }
            }
        }
    }
}

@Composable
private fun MindfulTypingChallenge(onUnlocked: () -> Unit) {
    val targetSentence = remember {
        listOf(
            "I choose deep focus over fleeting distraction right now.",
            "My attention belongs to my goals, not endless scrolling.",
            "Pause and breathe before trading focus for a quick scroll.",
        ).random()
    }

    var typed by remember { mutableStateOf("") }
    var pasteWarning by remember { mutableStateOf(false) }

    KalmCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Mindful Typing Challenge",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Type this exact sentence (case-sensitive, paste disabled):",
                style = MaterialTheme.typography.bodyMedium,
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SageGreenSoft,
                border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = targetSentence,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = DeepCharcoal,
                    modifier = Modifier.padding(14.dp),
                )
            }

            OutlinedTextField(
                value = typed,
                onValueChange = { next ->
                    // Reject paste by disallowing multi-character insertions > 2 chars
                    if (next.length - typed.length > 2) {
                        pasteWarning = true
                    } else {
                        pasteWarning = false
                        typed = next
                    }
                },
                label = { Text("Type mindfully (${typed.length}/${targetSentence.length})") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (pasteWarning) {
                Text(
                    text = "Paste is disabled — type each character mindfully.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftPeachDark,
                )
            }

            Button(
                onClick = onUnlocked,
                enabled = typed == targetSentence,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SageGreen,
                    contentColor = SoftWhite,
                ),
            ) {
                Text("Unlock Strict Mode")
            }
        }
    }
}

@Composable
private fun PauseBreatheCooldown(
    totalSeconds: Int,
    onUnlocked: () -> Unit,
) {
    var remaining by remember(totalSeconds) { mutableIntStateOf(totalSeconds) }
    var resetNotice by remember { mutableStateOf(false) }

    // Reset countdown if the user leaves the screen
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        remaining = totalSeconds
        resetNotice = true
    }

    LaunchedEffect(remaining) {
        if (remaining > 0) {
            delay(1000L)
            remaining -= 1
        } else {
            onUnlocked()
        }
    }

    val progress = if (totalSeconds <= 0) 0f else remaining.toFloat() / totalSeconds.toFloat()

    KalmCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Pause & Breathe",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Stay on this screen until the cooldown completes. Leaving resets the timer.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(164.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 12.dp.toPx()
                    drawArc(
                        color = SoftSand,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = SoftPeach,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = "${remaining}s",
                    style = MaterialTheme.typography.headlineMedium,
                    color = DeepCharcoal,
                )
            }

            if (resetNotice) {
                Text(
                    text = "Timer reset because you left the screen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftPeachDark,
                )
            }
        }
    }
}

private data class MathProblem(val prompt: String, val answer: Int)

private fun generateMathProblem(): MathProblem {
    return if (Random.nextBoolean()) {
        val a = Random.nextInt(14, 89)
        val b = Random.nextInt(12, 79)
        MathProblem("$a + $b = ?", a + b)
    } else {
        val a = Random.nextInt(11, 24)
        val b = Random.nextInt(3, 9)
        MathProblem("$a × $b = ?", a * b)
    }
}

@Composable
private fun QuickMathChainChallenge(onUnlocked: () -> Unit) {
    val targetStreak = 4
    var streak by remember { mutableIntStateOf(0) }
    var problem by remember { mutableStateOf(generateMathProblem()) }
    var answerInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf(false) }

    KalmCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Quick Math Chain ($streak / $targetStreak)",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Solve $targetStreak problems in a row. One wrong answer resets your streak.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = DustyLavenderSoft,
                border = BorderStroke(1.dp, DustyLavender),
            ) {
                Text(
                    text = problem.prompt,
                    style = MaterialTheme.typography.headlineMedium,
                    color = DustyLavenderDark,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp),
                )
            }

            OutlinedTextField(
                value = answerInput,
                onValueChange = { answerInput = it.filter { ch -> ch.isDigit() } },
                label = { Text("Your answer") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (errorMsg) {
                Text(
                    text = "Incorrect — streak reset to 0.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftPeachDark,
                )
            }

            Button(
                onClick = {
                    val parsed = answerInput.toIntOrNull()
                    if (parsed == problem.answer) {
                        errorMsg = false
                        val nextStreak = streak + 1
                        if (nextStreak >= targetStreak) {
                            onUnlocked()
                        } else {
                            streak = nextStreak
                            problem = generateMathProblem()
                            answerInput = ""
                        }
                    } else {
                        streak = 0
                        errorMsg = true
                        problem = generateMathProblem()
                        answerInput = ""
                    }
                },
                enabled = answerInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DustyLavender,
                    contentColor = SoftWhite,
                ),
            ) {
                Text("Check Answer")
            }
        }
    }
}

@Composable
private fun MemoryPatternTapChallenge(onUnlocked: () -> Unit) {
    val sequenceLength = 5
    var sequence by remember {
        mutableStateOf((1..6).shuffled().take(sequenceLength))
    }
    var highlightedCircle by remember { mutableStateOf<Int?>(null) }
    var isPlayingBack by remember { mutableStateOf(true) }
    var playbackNonce by remember { mutableIntStateOf(0) }
    val userTaps = remember { mutableStateListOf<Int>() }
    var errorNotice by remember { mutableStateOf(false) }

    LaunchedEffect(playbackNonce, sequence) {
        isPlayingBack = true
        userTaps.clear()
        delay(450L)
        for (num in sequence) {
            highlightedCircle = num
            delay(550L)
            highlightedCircle = null
            delay(220L)
        }
        isPlayingBack = false
    }

    KalmCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Memory Pattern Tap",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = if (isPlayingBack) {
                    "Watch the glowing pastel sequence..."
                } else {
                    "Tap the $sequenceLength circles in order (${userTaps.size}/$sequenceLength)"
                },
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                listOf(listOf(1, 2, 3), listOf(4, 5, 6)).forEach { rowNums ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        rowNums.forEach { num ->
                            val isLit = highlightedCircle == num
                            val isTapped = userTaps.contains(num)
                            val bg = when {
                                isLit -> SageGreen
                                isTapped -> DustyLavenderSoft
                                else -> SoftSand
                            }
                            val textColor = when {
                                isLit -> SoftWhite
                                isTapped -> DustyLavenderDark
                                else -> DeepCharcoal
                            }
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .clickable(enabled = !isPlayingBack) {
                                        val expected = sequence[userTaps.size]
                                        if (num == expected) {
                                            errorNotice = false
                                            userTaps.add(num)
                                            if (userTaps.size == sequence.size) {
                                                onUnlocked()
                                            }
                                        } else {
                                            errorNotice = true
                                            sequence = (1..6).shuffled().take(sequenceLength)
                                            playbackNonce++
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "$num",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = textColor,
                                )
                            }
                        }
                    }
                }
            }

            if (errorNotice) {
                Text(
                    text = "Wrong tap — watch the new sequence.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftPeachDark,
                )
            }
        }
    }
}
