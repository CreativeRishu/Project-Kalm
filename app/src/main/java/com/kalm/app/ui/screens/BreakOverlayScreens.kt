package com.kalm.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.kalm.app.data.preferences.BreathingRhythm
import com.kalm.app.service.FocusTimerService
import kotlinx.coroutines.delay
import com.kalm.app.ui.theme.DeepCharcoal
import com.kalm.app.ui.theme.DustyLavender
import com.kalm.app.ui.theme.DustyLavenderDark
import com.kalm.app.ui.theme.DustyLavenderSoft
import com.kalm.app.ui.theme.KalmCard
import com.kalm.app.ui.theme.MutedSlate
import com.kalm.app.ui.theme.SoftPeach
import com.kalm.app.ui.theme.SoftPeachDark
import com.kalm.app.ui.theme.SoftPeachSoft
import com.kalm.app.ui.theme.SoftWhite
import com.kalm.app.ui.theme.WarmCream

@Composable
fun BreakSelectorOverlay(
    modeName: String,
    breakMinutes: Int,
    isLongBreak: Boolean,
    onSelectRelaxBreak: () -> Unit,
    onSelectActiveRecall: () -> Unit,
    onSkipBreak: () -> Unit,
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
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(SoftPeachSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = SoftPeachDark,
                    modifier = Modifier.size(28.dp),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "$modeName Complete",
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Choose how you'd like to recharge.",
                style = MaterialTheme.typography.bodyMedium,
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Relax Break Card (Soft Peach)
            KalmCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onSelectRelaxBreak),
                containerColor = SoftPeachSoft,
                borderColor = SoftPeach,
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(SoftWhite),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelfImprovement,
                            contentDescription = null,
                            tint = SoftPeachDark,
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "${if (isLongBreak) "Long" else "Relax"} Break • $breakMinutes min",
                            style = MaterialTheme.typography.titleLarge,
                            color = DeepCharcoal,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Guided breathing circle. Keeps YouTube paused so you rest your eyes.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Active Recall Break Card (Dusty Lavender)
            KalmCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onSelectActiveRecall),
                containerColor = DustyLavenderSoft,
                borderColor = DustyLavender,
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(SoftWhite),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = null,
                            tint = DustyLavenderDark,
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Active Recall Break",
                            style = MaterialTheme.typography.titleLarge,
                            color = DeepCharcoal,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Jot down 3 things you just learned. Saved to History.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            TextButton(onClick = onSkipBreak) {
                Text(
                    text = "Skip Break",
                    style = MaterialTheme.typography.labelLarge,
                    color = MutedSlate,
                )
            }
        }
    }
}

@Composable
fun RelaxBreakOverlay(
    remainingSeconds: Long,
    rhythm: BreathingRhythm,
    hapticEnabled: Boolean,
    onEndBreak: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var cueText by remember { mutableStateOf("Breathe in") }
    var targetScale by remember { mutableFloatStateOf(1.12f) }
    var animDurationMs by remember { mutableStateOf(rhythm.inhaleSec * 1000) }

    LaunchedEffect(rhythm) {
        while (true) {
            cueText = "Breathe in (${rhythm.inhaleSec}s)"
            animDurationMs = rhythm.inhaleSec * 1000
            targetScale = 1.12f
            if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            delay(rhythm.inhaleSec * 1000L)

            cueText = "Hold (${rhythm.holdSec}s)"
            animDurationMs = 300
            targetScale = 1.12f
            if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            delay(rhythm.holdSec * 1000L)

            cueText = "Breathe out (${rhythm.exhaleSec}s)"
            animDurationMs = rhythm.exhaleSec * 1000
            targetScale = 0.72f
            if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            delay(rhythm.exhaleSec * 1000L)
        }
    }

    val breathScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = animDurationMs, easing = FastOutSlowInEasing),
        label = "breathScale",
    )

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
            Text(
                text = "Relax Break",
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "YouTube is paused so your eyes can rest.",
                style = MaterialTheme.typography.bodyMedium,
            )

            Spacer(modifier = Modifier.height(48.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(220.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .scale(breathScale)
                        .clip(CircleShape)
                        .background(SoftPeachSoft),
                )
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .scale(breathScale * 0.94f)
                        .clip(CircleShape)
                        .background(SoftPeach.copy(alpha = 0.55f)),
                )
                Text(
                    text = cueText,
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepCharcoal,
                )
            }

            Spacer(modifier = Modifier.height(42.dp))

            Surface(
                shape = RoundedCornerShape(99.dp),
                color = SoftPeachSoft,
                border = BorderStroke(1.dp, SoftPeach),
            ) {
                Text(
                    text = "${FocusTimerService.formatTime(remainingSeconds)} remaining",
                    style = MaterialTheme.typography.titleMedium,
                    color = SoftPeachDark,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            TextButton(onClick = onEndBreak) {
                Text(
                    text = "Finish Break Early",
                    style = MaterialTheme.typography.labelLarge,
                    color = MutedSlate,
                )
            }
        }
    }
}

@Composable
fun ActiveRecallBreakOverlay(
    onSaveAndFinish: (String, String, String) -> Unit,
    onSkip: () -> Unit,
) {
    var noteOne by remember { mutableStateOf("") }
    var noteTwo by remember { mutableStateOf("") }
    var noteThree by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = WarmCream,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = DustyLavenderSoft,
                border = BorderStroke(1.dp, DustyLavender),
            ) {
                Text(
                    text = "Active Recall Break",
                    style = MaterialTheme.typography.labelMedium,
                    color = DustyLavenderDark,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "3 things I just learned...",
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Writing from memory strengthens retention. Saved with a timestamp to History.",
                style = MaterialTheme.typography.bodyMedium,
            )

            Spacer(modifier = Modifier.height(22.dp))

            KalmCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = SoftWhite,
                borderColor = DustyLavender.copy(alpha = 0.7f),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    OutlinedTextField(
                        value = noteOne,
                        onValueChange = { noteOne = it },
                        label = { Text("1. Core concept or formula") },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = noteTwo,
                        onValueChange = { noteTwo = it },
                        label = { Text("2. Something that clicked") },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = noteThree,
                        onValueChange = { noteThree = it },
                        label = { Text("3. Question to revisit later") },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { onSaveAndFinish(noteOne, noteTwo, noteThree) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DustyLavender,
                    contentColor = SoftWhite,
                ),
            ) {
                Text(
                    text = "Save Takeaways to History",
                    style = MaterialTheme.typography.titleMedium.copy(color = SoftWhite),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                TextButton(onClick = onSkip) {
                    Text(
                        text = "Skip for now",
                        style = MaterialTheme.typography.labelLarge,
                        color = MutedSlate,
                    )
                }
            }
        }
    }
}
