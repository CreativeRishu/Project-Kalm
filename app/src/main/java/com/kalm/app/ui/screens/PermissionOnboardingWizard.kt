package com.kalm.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.kalm.app.ui.theme.SoftSand
import com.kalm.app.ui.theme.SoftWhite
import com.kalm.app.ui.theme.WarmCream
import com.kalm.app.ui.viewmodel.PermissionStatusState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class OnboardingStepMeta(
    val title: String,
    val disclosure: String,
    val icon: ImageVector,
    val isAccessibilityStep: Boolean = false,
)

@Composable
fun PermissionOnboardingWizard(
    permissions: PermissionStatusState,
    initialStep: Int,
    onRefreshPermissions: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val steps = remember {
        listOf(
            OnboardingStepMeta(
                title = "Stay Notified",
                disclosure = "Kalm shows a quiet, persistent countdown in your status bar so your Focus and Relax Break timers keep running reliably.",
                icon = Icons.Rounded.NotificationsNone,
            ),
            OnboardingStepMeta(
                title = "Kalm Focus Guard",
                disclosure = "Kalm inspects YouTube and your chosen blocked apps during Focus sessions and enforces daily leisure limits.",
                icon = Icons.Rounded.Shield,
                isAccessibilityStep = true,
            ),
            OnboardingStepMeta(
                title = "Display Over Other Apps",
                disclosure = "Allows Kalm to gently present the calm guard overlay whenever a blocked app or video opens.",
                icon = Icons.Rounded.Layers,
            ),
            OnboardingStepMeta(
                title = "Unrestricted Battery",
                disclosure = "Prevents Android from pausing your Focus timer in the background so your study rounds finish right on time.",
                icon = Icons.Rounded.BatteryChargingFull,
            ),
        )
    }

    val pagerState = rememberPagerState(
        initialPage = initialStep.coerceIn(0, 4),
        pageCount = { 5 },
    )

    var stepJustGranted by remember { mutableStateOf<Int?>(null) }
    var manualAdvanceNonce by remember { mutableIntStateOf(0) }

    fun isStepGranted(index: Int, state: PermissionStatusState): Boolean = when (index) {
        0 -> state.notificationsGranted
        1 -> state.accessibilityEnabled
        2 -> state.overlayGranted
        3 -> state.batteryUnrestricted
        else -> true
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

    // Automatically show a Sage Green checkmark (~500ms) and slide to the next step
    // whenever the active step's permission becomes granted.
    LaunchedEffect(permissions, pagerState.currentPage, manualAdvanceNonce) {
        val page = pagerState.currentPage
        if (page in 0..3 && isStepGranted(page, permissions) && stepJustGranted != page) {
            stepJustGranted = page
            delay(500L)
            stepJustGranted = null
            if (pagerState.currentPage == page) {
                pagerState.animateScrollToPage(page + 1)
            }
        }
    }

    val targetProgress = when (pagerState.currentPage) {
        0 -> 0.25f
        1 -> 0.50f
        2 -> 0.75f
        else -> 1.0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "wizardProgress",
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = WarmCream,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            // Slim pastel progress header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (pagerState.currentPage < 4) {
                        "Step ${pagerState.currentPage + 1} of 4"
                    } else {
                        "All Set"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = SageGreenDark,
                )
                Text(
                    text = "Kalm Setup",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(SoftSand),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(99.dp))
                        .background(SageGreen),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                if (page < 4) {
                    val step = steps[page]
                    val granted = isStepGranted(page, permissions) || stepJustGranted == page

                    PermissionStepCard(
                        step = step,
                        granted = granted,
                        onAllowClick = {
                            if (isStepGranted(page, permissions)) {
                                manualAdvanceNonce++
                            } else {
                                when (page) {
                                    0 -> {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            manualAdvanceNonce++
                                        }
                                    }
                                    1 -> context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                    2 -> {
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}"),
                                        )
                                        context.startActivity(intent)
                                    }
                                    3 -> {
                                        val intent = Intent(
                                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                            Uri.parse("package:${context.packageName}"),
                                        )
                                        runCatching { context.startActivity(intent) }
                                            .onFailure {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                                                )
                                            }
                                    }
                                }
                            }
                        },
                        onOpenAppInfo = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"),
                            )
                            context.startActivity(intent)
                        },
                    )
                } else {
                    AllSetCard(
                        onStartStudying = {
                            scope.launch { onComplete() }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStepCard(
    step: OnboardingStepMeta,
    granted: Boolean,
    onAllowClick: () -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    var hintExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KalmCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = SoftWhite,
            borderColor = if (granted) SageGreen else HairlineBorder,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedContent(targetState = granted, label = "stepIcon") { isGranted ->
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isGranted) SageGreenSoft else SoftPeachSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isGranted) Icons.Rounded.Check else step.icon,
                            contentDescription = null,
                            tint = if (isGranted) SageGreenDark else SoftPeachDark,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = step.title,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = step.disclosure,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedSlate,
                    textAlign = TextAlign.Center,
                )

                if (step.isAccessibilityStep) {
                    Spacer(modifier = Modifier.height(18.dp))

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SoftPeachSoft,
                        border = BorderStroke(1.dp, SoftPeach.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { hintExpanded = !hintExpanded },
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Android 13+ \"Restricted setting\"?",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SoftPeachDark,
                                )
                                Icon(
                                    imageVector = if (hintExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = SoftPeachDark,
                                )
                            }

                            AnimatedVisibility(visible = hintExpanded) {
                                Column {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "If Kalm is greyed out in Accessibility, open Settings → Apps → Kalm → tap the 3-dot menu (top right) → Allow restricted settings.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DeepCharcoal,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    TextButton(onClick = onOpenAppInfo) {
                                        Text(
                                            text = "Open Kalm App Info",
                                            color = SoftPeachDark,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = onAllowClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(99.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (granted) SageGreenSoft else SageGreen,
                        contentColor = if (granted) SageGreenDark else SoftWhite,
                    ),
                ) {
                    if (granted) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Granted",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = SageGreenDark,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    } else {
                        Text(
                            text = "Allow & Continue",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = SoftWhite,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AllSetCard(
    onStartStudying: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KalmCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = SoftWhite,
            borderColor = SageGreen,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(SageGreenSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = SageGreenDark,
                        modifier = Modifier.size(38.dp),
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "All Set!",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Your App Guard, overlay, notifications, and background timer are ready.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedSlate,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = onStartStudying,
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
                        text = "Start Studying",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = SoftWhite,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }
    }
}
