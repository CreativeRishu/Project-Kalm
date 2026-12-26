package com.kalm.app.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kalm.app.data.local.StudySessionRecord
import com.kalm.app.ui.theme.DeepCharcoal
import com.kalm.app.ui.theme.KalmCard
import com.kalm.app.ui.theme.MutedSlate
import com.kalm.app.ui.theme.SageGreen
import com.kalm.app.ui.theme.SageGreenDark
import com.kalm.app.ui.theme.SageGreenSoft
import com.kalm.app.ui.theme.SoftPeachDark
import com.kalm.app.ui.theme.SoftPeachSoft
import com.kalm.app.ui.theme.SoftSand
import com.kalm.app.ui.theme.SoftWhite
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class HistoryRange(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
}

private fun formatHoursMinutes(totalMinutes: Int): String {
    val hrs = totalMinutes / 60
    val mins = totalMinutes % 60
    return if (hrs > 0) "${hrs}h %02dm".format(mins) else "${mins}m"
}

@Composable
fun HistoryScreen(
    sessions: List<StudySessionRecord>,
    totalMinutesToday: Int,
    onUpdateSessionNote: (StudySessionRecord, String) -> Unit,
    onDeleteSession: (StudySessionRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeRange by remember { mutableStateOf(HistoryRange.DAY) }
    var editingSession by remember { mutableStateOf<StudySessionRecord?>(null) }

    val now = System.currentTimeMillis()
    val rangeStartMillis = remember(activeRange, now) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        when (activeRange) {
            HistoryRange.DAY -> cal.timeInMillis
            HistoryRange.WEEK -> {
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.timeInMillis
            }
            HistoryRange.MONTH -> {
                cal.add(Calendar.DAY_OF_YEAR, -27)
                cal.timeInMillis
            }
        }
    }

    val filteredSessions = remember(sessions, rangeStartMillis) {
        sessions.filter { it.startTime >= rangeStartMillis }
    }
    val rangeTotalMinutes = remember(filteredSessions) {
        filteredSessions.sumOf { it.durationMinutes }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Text(text = "History", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Sessions, focus time & distraction attempts",
            style = MaterialTheme.typography.bodyMedium,
        )

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Day / Week / Month Totals + Mode Breakdown
            item {
                KalmCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = SageGreenSoft,
                    borderColor = SageGreen.copy(alpha = 0.5f),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = when (activeRange) {
                                        HistoryRange.DAY -> "Focused Today"
                                        HistoryRange.WEEK -> "Last 7 Days"
                                        HistoryRange.MONTH -> "Last 28 Days"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SageGreenDark,
                                )
                                Text(
                                    text = if (activeRange == HistoryRange.DAY) {
                                        "${formatHoursMinutes(totalMinutesToday)} today"
                                    } else {
                                        formatHoursMinutes(rangeTotalMinutes)
                                    },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = DeepCharcoal,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HistoryRange.entries.forEach { range ->
                                    val selected = activeRange == range
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = if (selected) SageGreen else SoftWhite,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .clickable { activeRange = range },
                                    ) {
                                        Text(
                                            text = range.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) SoftWhite else DeepCharcoal,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }

                        val totalDistractions = filteredSessions.sumOf { it.distractionsBlocked }
                        Text(
                            text = "${filteredSessions.size} sessions • $totalDistractions distraction attempts blocked",
                            style = MaterialTheme.typography.labelMedium,
                            color = SageGreenDark,
                        )
                    }
                }
            }

            // 28-Day Sage Green Calendar Heatmap
            item {
                CalendarHeatmapCard(sessions = sessions)
            }

            // 10-Minute Daily Timeline Grid
            item {
                DailyTenMinuteGridCard(
                    sessions = sessions.filter {
                        val startOfToday = Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        it.endTime >= startOfToday
                    },
                )
            }

            if (filteredSessions.isEmpty()) {
                item {
                    KalmCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(text = "No sessions yet", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Complete a focus session to see its name, duration, and distractions blocked.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            } else {
                items(filteredSessions, key = { it.id }) { session ->
                    SessionRecordCard(
                        session = session,
                        onClick = { editingSession = session },
                    )
                }
            }
        }
    }

    editingSession?.let { target ->
        EditSessionDialog(
            session = target,
            onDismiss = { editingSession = null },
            onSave = { newNote ->
                onUpdateSessionNote(target, newNote)
                editingSession = null
            },
            onDelete = {
                onDeleteSession(target)
                editingSession = null
            },
        )
    }
}

@Composable
private fun CalendarHeatmapCard(sessions: List<StudySessionRecord>) {
    val dayTotals = remember(sessions) {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sessions.groupBy { fmt.format(Date(it.startTime)) }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
    }
    val days = remember {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -27)
        (0 until 28).map {
            val key = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            key
        }
    }

    KalmCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = "28-Day Heatmap", style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                days.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        week.forEach { dayKey ->
                            val mins = dayTotals[dayKey] ?: 0
                            val cellColor = when {
                                mins <= 0 -> SoftSand
                                mins < 60 -> SageGreen.copy(alpha = 0.28f)
                                mins < 180 -> SageGreen.copy(alpha = 0.56f)
                                mins < 300 -> SageGreen.copy(alpha = 0.82f)
                                else -> SageGreenDark
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(cellColor),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyTenMinuteGridCard(sessions: List<StudySessionRecord>) {
    val slotColors = remember(sessions) {
        val arr = Array<Color?>(144) { null }
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        sessions.forEach { session ->
            val color = runCatching {
                Color(AndroidColor.parseColor(session.subjectColorHex))
            }.getOrDefault(SageGreen)
            val startSlot = ((session.startTime - startOfDay) / 600_000L).toInt().coerceIn(0, 143)
            val endSlot = ((session.endTime - startOfDay) / 600_000L).toInt().coerceIn(startSlot, 143)
            for (s in startSlot..endSlot) {
                arr[s] = color
            }
        }
        arr
    }

    KalmCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = "Today's Timeline (00:00–24:00)", style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                for (hour in 0 until 24 step 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "%02d".format(hour),
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate,
                            modifier = Modifier.width(22.dp),
                        )
                        for (slot in (hour * 6) until ((hour + 2) * 6)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(slotColors[slot] ?: SoftSand),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionRecordCard(
    session: StudySessionRecord,
    onClick: () -> Unit,
) {
    val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    KalmCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.subjectTag.ifBlank { session.mode },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "${formatHoursMinutes(session.durationMinutes)} • ${dateFormat.format(Date(session.startTime))} • ${timeFormat.format(Date(session.startTime))} – ${timeFormat.format(Date(session.endTime))}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (session.distractionsBlocked > 0) SoftPeachSoft else SageGreenSoft,
                ) {
                    Text(
                        text = "${session.distractionsBlocked} distractions",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (session.distractionsBlocked > 0) SoftPeachDark else SageGreenDark,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            if (session.whatIDid.isNotBlank()) {
                Text(
                    text = session.whatIDid,
                    style = MaterialTheme.typography.bodyLarge,
                    color = DeepCharcoal,
                )
            }
        }
    }
}

@Composable
private fun EditSessionDialog(
    session: StudySessionRecord,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
) {
    var note by remember(session) { mutableStateOf(session.whatIDid) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = SoftWhite,
        title = { Text("Edit Session", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${session.subjectTag} • ${formatHoursMinutes(session.durationMinutes)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("What did you work on?") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(note) },
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SageGreen,
                    contentColor = SoftWhite,
                ),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) {
                    Text("Delete", color = SoftPeachDark)
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = DeepCharcoal)
                }
            }
        },
    )
}
