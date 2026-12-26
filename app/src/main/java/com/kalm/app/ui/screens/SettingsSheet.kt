package com.kalm.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kalm.app.data.preferences.BreathingRhythm
import com.kalm.app.data.preferences.KalmSettings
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
import com.kalm.app.ui.theme.SoftSand
import com.kalm.app.ui.theme.SoftWhite
import com.kalm.app.ui.theme.WarmCream
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsBottomSheet(
    settings: KalmSettings,
    isStrictLocked: Boolean,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var focusMinutes by remember(settings) { mutableIntStateOf(settings.selectedDurationMinutes) }
    var shortBreakMinutes by remember(settings) { mutableIntStateOf(settings.shortBreakMinutes) }
    var longBreakMinutes by remember(settings) { mutableIntStateOf(settings.longBreakMinutes) }
    var cyclesBeforeLongBreak by remember(settings) { mutableIntStateOf(settings.cyclesBeforeLongBreak) }
    var autoStartNext by remember(settings) { mutableStateOf(settings.autoStartNext) }

    var overlayHeading by remember(settings) { mutableStateOf(settings.overlayHeading) }
    var overlayMessage by remember(settings) { mutableStateOf(settings.overlayMessage) }

    var blockShorts by remember(settings) { mutableStateOf(settings.blockShorts) }
    var blockNonWhitelisted by remember(settings) { mutableStateOf(settings.blockNonWhitelistedChannels) }
    var blockSettingsStrict by remember(settings) { mutableStateOf(settings.blockSettingsInStrictMode) }

    var breathingRhythm by remember(settings) { mutableStateOf(settings.breathingRhythm) }
    var hapticFeedback by remember(settings) { mutableStateOf(settings.hapticFeedbackEnabled) }
    var customPin by remember(settings) { mutableStateOf(settings.customPin) }
    var unlockTaskType by remember(settings) { mutableStateOf(settings.unlockTaskType) }
    var pauseBreatheSeconds by remember(settings) { mutableIntStateOf(settings.pauseBreatheSeconds) }
    var youtubeApiKey by remember(settings) { mutableStateOf(settings.youtubeApiKey) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WarmCream,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Kalm Settings",
                style = MaterialTheme.typography.headlineMedium,
            )

            // 1. Pomodoro Defaults
            KalmCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = "Pomodoro Defaults", style = MaterialTheme.typography.titleMedium)

                    SliderSettingRow(
                        label = "Focus Duration",
                        valueText = "$focusMinutes min",
                        value = focusMinutes.toFloat(),
                        range = 1f..180f,
                        onValueChange = { focusMinutes = it.roundToInt() },
                    )
                    SliderSettingRow(
                        label = "Short Break",
                        valueText = "$shortBreakMinutes min",
                        value = shortBreakMinutes.toFloat(),
                        range = 1f..30f,
                        onValueChange = { shortBreakMinutes = it.roundToInt() },
                    )
                    SliderSettingRow(
                        label = "Long Break",
                        valueText = "$longBreakMinutes min",
                        value = longBreakMinutes.toFloat(),
                        range = 5f..60f,
                        onValueChange = { longBreakMinutes = it.roundToInt() },
                    )

                    Text(text = "Cycles before long break", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4, 5, 6).forEach { count ->
                            val selected = cyclesBeforeLongBreak == count
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (selected) SageGreenSoft else SoftWhite,
                                border = BorderStroke(1.dp, if (selected) SageGreen else HairlineBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { cyclesBeforeLongBreak = count },
                            ) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) SageGreenDark else DeepCharcoal,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }

                    SettingSwitchRow(
                        title = "Auto-start breaks",
                        checked = autoStartNext,
                        enabled = true,
                        onCheckedChange = { autoStartNext = it },
                    )
                }
            }

            // 2. Overlay Heading & Calm Message
            KalmCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = "Guard Overlay", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = overlayHeading,
                        onValueChange = { overlayHeading = it },
                        label = { Text("Overlay Heading") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = overlayMessage,
                        onValueChange = { overlayMessage = it },
                        label = { Text("Calm Message") },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // 3. Block Rules
            KalmCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = "Block Rules", style = MaterialTheme.typography.titleMedium)
                    SettingSwitchRow(
                        title = "Block YouTube Shorts",
                        checked = blockShorts,
                        enabled = !isStrictLocked,
                        onCheckedChange = { blockShorts = it },
                    )
                    SettingSwitchRow(
                        title = "Block non-whitelisted channels",
                        checked = blockNonWhitelisted,
                        enabled = !isStrictLocked,
                        onCheckedChange = { blockNonWhitelisted = it },
                    )
                    SettingSwitchRow(
                        title = "Block Android Settings in Strict Mode",
                        checked = blockSettingsStrict,
                        enabled = !isStrictLocked,
                        onCheckedChange = { blockSettingsStrict = it },
                    )
                }
            }

            // 4. Breathing, Haptics, PIN & Impulse-Breaking Task
            KalmCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = "Breathing & Strict Unlock", style = MaterialTheme.typography.titleMedium)

                    Text(text = "Breathing cue rhythm", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BreathingRhythm.entries.forEach { rhythm ->
                            val selected = breathingRhythm == rhythm
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (selected) SageGreenSoft else SoftWhite,
                                border = BorderStroke(1.dp, if (selected) SageGreen else HairlineBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { breathingRhythm = rhythm },
                            ) {
                                Text(
                                    text = rhythm.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) SageGreenDark else DeepCharcoal,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    SettingSwitchRow(
                        title = "Haptic feedback",
                        checked = hapticFeedback,
                        enabled = true,
                        onCheckedChange = { hapticFeedback = it },
                    )

                    OutlinedTextField(
                        value = customPin,
                        onValueChange = { input ->
                            customPin = input.filter { it.isDigit() }.take(4)
                        },
                        label = { Text("4-Digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(text = "Strict Mode unlock task", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UnlockTaskType.entries.forEach { task ->
                            val selected = unlockTaskType == task
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (selected) DustyLavenderSoft else SoftWhite,
                                border = BorderStroke(1.dp, if (selected) DustyLavender else HairlineBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable(enabled = !isStrictLocked) { unlockTaskType = task },
                            ) {
                                Text(
                                    text = task.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) DustyLavenderDark else DeepCharcoal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    Text(text = "Pause & Breathe cooldown", style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(30, 60, 120).forEach { sec ->
                            val selected = pauseBreatheSeconds == sec
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (selected) DustyLavenderSoft else SoftWhite,
                                border = BorderStroke(1.dp, if (selected) DustyLavender else HairlineBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable(enabled = !isStrictLocked) { pauseBreatheSeconds = sec },
                            ) {
                                Text(
                                    text = "${sec}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) DustyLavenderDark else DeepCharcoal,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = youtubeApiKey,
                        onValueChange = { youtubeApiKey = it },
                        label = { Text("YouTube Data API v3 Key (Optional)") },
                        placeholder = { Text("Leave blank to use built-in channel search") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Button(
                onClick = {
                    onSave(
                        focusMinutes,
                        shortBreakMinutes,
                        longBreakMinutes,
                        cyclesBeforeLongBreak,
                        autoStartNext,
                        overlayHeading,
                        overlayMessage,
                        blockShorts,
                        blockNonWhitelisted,
                        blockSettingsStrict,
                        breathingRhythm,
                        hapticFeedback,
                        customPin,
                        unlockTaskType,
                        pauseBreatheSeconds,
                        youtubeApiKey,
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SageGreen,
                    contentColor = SoftWhite,
                ),
            ) {
                Text(
                    text = "Save Settings",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = SoftWhite,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
    }
}

@Composable
private fun SliderSettingRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    var localFloat by remember(value) { mutableFloatStateOf(value) }
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "${localFloat.roundToInt()} min",
                style = MaterialTheme.typography.labelLarge,
                color = SageGreenDark,
            )
        }
        Slider(
            value = localFloat,
            onValueChange = { localFloat = it },
            onValueChangeFinished = { onValueChange(localFloat) },
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = SageGreen,
                activeTrackColor = SageGreen,
                inactiveTrackColor = SoftSand,
            ),
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) DeepCharcoal else MutedSlate,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SoftWhite,
                checkedTrackColor = SageGreen,
                uncheckedThumbColor = SoftWhite,
                uncheckedTrackColor = SoftSand,
            ),
        )
    }
}
