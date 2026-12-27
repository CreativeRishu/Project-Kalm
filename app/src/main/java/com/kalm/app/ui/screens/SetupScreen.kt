package com.kalm.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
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
import com.kalm.app.ui.theme.SoftWhite
import com.kalm.app.ui.viewmodel.PermissionStatusState

@Composable
fun SetupScreen(
    permissions: PermissionStatusState,
    currentOverlayMessage: String,
    signedInEmail: String,
    streakDays: Int,
    authError: String?,
    syncMessage: String?,
    isFirebaseConfigured: Boolean,
    onRefreshPermissions: () -> Unit,
    onSaveOverlayMessage: (String) -> Unit,
    onOpenPermissionWizard: () -> Unit,
    onSignInGmail: (String, String) -> Unit,
    onSyncCloudNow: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onSignOut: () -> Unit,
    onClearAuthError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var messageDraft by remember(currentOverlayMessage) { mutableStateOf(currentOverlayMessage) }
    var gmailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onRefreshPermissions()
    }

    LaunchedEffect(Unit) {
        onRefreshPermissions()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        onRefreshPermissions()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Setup & Account",
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = "Sync settings & streaks with Gmail, and check permissions",
            style = MaterialTheme.typography.bodyMedium,
        )

        // Gmail & Password Account Sync Card
        KalmCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (signedInEmail.isNotBlank()) "Signed in" else "Google Gmail Sign In",
                    style = MaterialTheme.typography.titleMedium,
                )
                if (signedInEmail.isNotBlank()) {
                    Text(
                        text = "$signedInEmail • ${streakDays}-day streak synced",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SageGreenDark,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isFirebaseConfigured) {
                            Button(
                                onClick = onSyncCloudNow,
                                shape = RoundedCornerShape(99.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SageGreen,
                                    contentColor = SoftWhite,
                                ),
                            ) {
                                Text("Sync Cloud")
                            }
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                        ) {
                            Text("Sign Out", color = DeepCharcoal)
                        }
                    }
                } else {
                    Text(
                        text = "Sign in or create an account with your @gmail.com & password to keep settings and streaks saved.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = gmailInput,
                        onValueChange = {
                            gmailInput = it
                            onClearAuthError()
                        },
                        label = { Text("Gmail Address") },
                        placeholder = { Text("you@gmail.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            onClearAuthError()
                        },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (authError != null) {
                        Text(
                            text = authError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftPeachDark,
                        )
                    }
                    Button(
                        onClick = { onSignInGmail(gmailInput, passwordInput) },
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SageGreen,
                            contentColor = SoftWhite,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Sign In / Save Account")
                    }
                }

                // Export / Import JSON Backup (works across all devices anytime)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("kalm-backup.json") },
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Export JSON", color = DeepCharcoal)
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json")) },
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Import JSON", color = DeepCharcoal)
                    }
                }

                if (syncMessage != null) {
                    Text(
                        text = syncMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SageGreenDark,
                    )
                }
            }
        }

        KalmCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = if (permissions.readyCount == 4) SageGreenSoft else SoftPeachSoft,
            borderColor = if (permissions.readyCount == 4) SageGreen else SoftPeach,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (permissions.readyCount == 4) "All systems ready" else "Setup incomplete",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (permissions.readyCount == 4) SageGreenDark else SoftPeachDark,
                    )
                    Text(
                        text = "${permissions.readyCount} / 4 active",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (permissions.readyCount == 4) SageGreenDark else SoftPeachDark,
                    )
                }

                OutlinedButton(
                    onClick = onOpenPermissionWizard,
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Open Permission Wizard",
                        style = MaterialTheme.typography.labelLarge,
                        color = DeepCharcoal,
                    )
                }
            }
        }

        PermissionRowCard(
            title = "Accessibility Service",
            description = "Monitors YouTube & blocked apps during Focus and daily limits.",
            granted = permissions.accessibilityEnabled,
            actionLabel = "Enable",
            onAction = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            },
        )

        PermissionRowCard(
            title = "Display Over Other Apps",
            description = "Shows the calm Kalm overlay when a blocked app or video opens.",
            granted = permissions.overlayGranted,
            actionLabel = "Allow",
            onAction = {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                )
                context.startActivity(intent)
            },
        )

        PermissionRowCard(
            title = "Notifications",
            description = "Shows the live Focus countdown in your status bar.",
            granted = permissions.notificationsGranted,
            actionLabel = "Grant",
            onAction = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        )

        PermissionRowCard(
            title = "Unrestricted Battery",
            description = "Prevents Android from pausing the timer in the background.",
            granted = permissions.batteryUnrestricted,
            actionLabel = "Optimize",
            onAction = {
                val intent = Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}"),
                )
                runCatching { context.startActivity(intent) }
                    .onFailure {
                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
            },
        )

        // Editable calm overlay message
        KalmCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Calm Overlay Message",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Shown when a non-whitelisted video or Shorts opens during Focus.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = messageDraft,
                    onValueChange = { messageDraft = it },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        onClick = { onSaveOverlayMessage(messageDraft) },
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SageGreen,
                            contentColor = SoftWhite,
                        ),
                    ) {
                        Text("Save Message")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun PermissionRowCard(
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    KalmCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (granted) SageGreenSoft else SoftPeachSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (granted) SageGreenDark else SoftPeachDark,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(text = title, style = MaterialTheme.typography.titleMedium)
                    Text(text = description, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (granted) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = SageGreenSoft,
                ) {
                    Text(
                        text = "Ready",
                        style = MaterialTheme.typography.labelMedium,
                        color = SageGreenDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = DeepCharcoal,
                    )
                }
            }
        }
    }
}
