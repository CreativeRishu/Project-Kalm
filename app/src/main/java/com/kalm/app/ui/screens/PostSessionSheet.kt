package com.kalm.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.kalm.app.ui.theme.DustyLavender
import com.kalm.app.ui.theme.DustyLavenderDark
import com.kalm.app.ui.theme.DustyLavenderSoft
import com.kalm.app.ui.theme.HairlineBorder
import com.kalm.app.ui.theme.MutedSlate
import com.kalm.app.ui.theme.SageGreen
import com.kalm.app.ui.theme.SageGreenDark
import com.kalm.app.ui.theme.SageGreenSoft
import com.kalm.app.ui.theme.SoftWhite
import com.kalm.app.ui.theme.WarmCream

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostSessionBottomSheet(
    channelChips: List<String>,
    onSaveNote: (String) -> Unit,
    onOpenActiveRecall: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var note by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WarmCream,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "What did you work on?",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "Log a quick summary for your study timeline.",
                style = MaterialTheme.typography.bodyMedium,
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Topics, chapters, or problems solved") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (channelChips.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    channelChips.take(8).forEach { chip ->
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = SageGreenSoft,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable {
                                    note = if (note.isBlank()) chip else "$note • $chip"
                                },
                        ) {
                            Text(
                                text = "+ $chip",
                                style = MaterialTheme.typography.labelMedium,
                                color = SageGreenDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onSaveNote(note) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SageGreen,
                    contentColor = SoftWhite,
                ),
            ) {
                Text("Save Session Log")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = DustyLavenderSoft,
                    border = BorderStroke(1.dp, DustyLavender),
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { onOpenActiveRecall() },
                ) {
                    Text(
                        text = "Write Active Recall Note",
                        style = MaterialTheme.typography.labelLarge,
                        color = DustyLavenderDark,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }

                TextButton(onClick = onDismiss) {
                    Text("Skip", color = MutedSlate)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
