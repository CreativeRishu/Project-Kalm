package com.kalm.app.ui.screens

import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kalm.app.data.local.BlockedAppEntity
import com.kalm.app.data.local.BlockedWebsiteEntity
import com.kalm.app.data.local.ChannelWhitelistEntity
import com.kalm.app.data.remote.YouTubeChannelSearchResult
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

private enum class GuardSubTab(val label: String) {
    YOUTUBE("YouTube"),
    APPS("Apps"),
    WEBSITES("Websites"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChannelsScreen(
    channels: List<ChannelWhitelistEntity>,
    blockedApps: List<BlockedAppEntity>,
    blockedWebsites: List<BlockedWebsiteEntity>,
    isStrictLocked: Boolean,
    searchQuery: String,
    searchResults: List<YouTubeChannelSearchResult>,
    isSearching: Boolean,
    searchError: String?,
    onSearchQueryChanged: (String) -> Unit,
    onClearSearch: () -> Unit,
    onAddSearchedChannel: (YouTubeChannelSearchResult) -> Unit,
    onAddChannel: (String, String) -> Unit,
    onUpdateChannel: (ChannelWhitelistEntity, String, String) -> Unit,
    onToggleChannel: (ChannelWhitelistEntity) -> Unit,
    onDeleteChannel: (ChannelWhitelistEntity) -> Unit,
    onAddBlockedApp: (String, String, Int) -> Unit,
    onToggleBlockedApp: (BlockedAppEntity) -> Unit,
    onUpdateBlockedAppLimit: (BlockedAppEntity, Int) -> Unit,
    onUpdateBlockedAppMaxExtensions: (BlockedAppEntity, Int) -> Unit,
    onDeleteBlockedApp: (BlockedAppEntity) -> Unit,
    onAddBlockedWebsite: (String) -> Unit,
    onToggleBlockedWebsite: (BlockedWebsiteEntity) -> Unit,
    onDeleteBlockedWebsite: (BlockedWebsiteEntity) -> Unit,
    onRequestUnlockChannels: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeSubTab by remember { mutableStateOf(GuardSubTab.YOUTUBE) }
    var showSearchAddSheet by remember { mutableStateOf(false) }
    var showAppPickerSheet by remember { mutableStateOf(false) }
    var showAddWebsiteDialog by remember { mutableStateOf(false) }
    var showManualAddDialog by remember { mutableStateOf(false) }
    var editingChannel by remember { mutableStateOf<ChannelWhitelistEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "App Guard", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = when (activeSubTab) {
                        GuardSubTab.YOUTUBE -> "Allowed study channels on YouTube"
                        GuardSubTab.APPS -> "Blocked during study • open on breaks"
                        GuardSubTab.WEBSITES -> "Blocked websites in Chrome & browsers"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Button(
                onClick = {
                    when (activeSubTab) {
                        GuardSubTab.YOUTUBE -> {
                            onClearSearch()
                            showSearchAddSheet = true
                        }
                        GuardSubTab.APPS -> showAppPickerSheet = true
                        GuardSubTab.WEBSITES -> showAddWebsiteDialog = true
                    }
                },
                enabled = !isStrictLocked,
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SageGreen,
                    contentColor = SoftWhite,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Add")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Pill sub-tabs: YouTube Channels | Blocked Apps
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
                GuardSubTab.entries.forEach { tab ->
                    val selected = activeSubTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (selected) SageGreenSoft else Color.Transparent)
                            .clickable { activeSubTab = tab }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) SageGreenDark else MutedSlate,
                        )
                    }
                }
            }
        }

        if (isStrictLocked) {
            Spacer(modifier = Modifier.height(14.dp))
            KalmCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = SoftPeachSoft,
                borderColor = SoftPeach,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = SoftPeachDark,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Strict Mode active — editing is locked.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftPeachDark,
                        )
                    }
                    TextButton(onClick = onRequestUnlockChannels) {
                        Text(
                            text = "Unlock",
                            color = SoftPeachDark,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (activeSubTab == GuardSubTab.YOUTUBE) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(channels, key = { it.id }) { channel ->
                    KalmCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    if (channel.thumbnailUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = channel.thumbnailUrl,
                                            contentDescription = channel.channelName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(SageGreenSoft),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(SageGreenSoft),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = channel.channelName.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = SageGreenDark,
                                            )
                                        }
                                    }

                                    Column {
                                        Text(
                                            text = channel.channelName,
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                        if (channel.handle.isNotBlank()) {
                                            Text(
                                                text = channel.handle,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MutedSlate,
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { editingChannel = channel },
                                        enabled = !isStrictLocked,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit channel",
                                            tint = if (isStrictLocked) MutedSlate.copy(alpha = 0.4f) else MutedSlate,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteChannel(channel) },
                                        enabled = !isStrictLocked,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete channel",
                                            tint = if (isStrictLocked) MutedSlate.copy(alpha = 0.4f) else SoftPeachDark,
                                        )
                                    }
                                    Switch(
                                        checked = channel.isEnabled,
                                        onCheckedChange = { onToggleChannel(channel) },
                                        enabled = !isStrictLocked,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = SoftWhite,
                                            checkedTrackColor = SageGreen,
                                            uncheckedThumbColor = SoftWhite,
                                            uncheckedTrackColor = SoftSand,
                                        ),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                channel.parsedKeywords().forEach { keyword ->
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = if (channel.isEnabled) SageGreenSoft else SoftSand,
                                        border = BorderStroke(1.dp, HairlineBorder),
                                    ) {
                                        Text(
                                            text = keyword,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (channel.isEnabled) SageGreenDark else MutedSlate,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (activeSubTab == GuardSubTab.APPS) {
            // Blocked Apps Tab
            if (blockedApps.isEmpty()) {
                KalmCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(text = "No blocked apps yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap Add to pick apps to block during study (they open during Pomodoro breaks and follow daily limits in normal mode).",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(blockedApps, key = { it.packageName }) { appItem ->
                        KalmCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = appItem.appName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "Daily limit: ${appItem.dailyLimitMinutes}m • ${(appItem.usedSecondsToday / 60L)}m used",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onDeleteBlockedApp(appItem) },
                                            enabled = !isStrictLocked,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Remove app",
                                                tint = SoftPeachDark,
                                            )
                                        }
                                        Switch(
                                            checked = appItem.isEnabled,
                                            onCheckedChange = { onToggleBlockedApp(appItem) },
                                            enabled = !isStrictLocked,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = SoftWhite,
                                                checkedTrackColor = SageGreen,
                                                uncheckedThumbColor = SoftWhite,
                                                uncheckedTrackColor = SoftSand,
                                            ),
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(15, 30, 60, 120).forEach { limit ->
                                        val selected = appItem.dailyLimitMinutes == limit
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = if (selected) SageGreenSoft else SoftSand,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(99.dp))
                                                .clickable(enabled = !isStrictLocked) {
                                                    onUpdateBlockedAppLimit(appItem, limit)
                                                },
                                        ) {
                                            Text(
                                                text = "${limit}m",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) SageGreenDark else DeepCharcoal,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "+5m extensions per day (${appItem.maxDailyExtensions}x)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MutedSlate,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    (1..6).forEach { count ->
                                        val selected = appItem.maxDailyExtensions == count
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = if (selected) SageGreenSoft else SoftSand,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(99.dp))
                                                .clickable(enabled = !isStrictLocked) {
                                                    onUpdateBlockedAppMaxExtensions(appItem, count)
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
            }
        } else {
            // Blocked Websites Tab
            if (blockedWebsites.isEmpty()) {
                KalmCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(text = "No blocked websites yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap Add to block domains like instagram.com, reddit.com, or x.com in browsers while studying.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(blockedWebsites, key = { it.domain }) { site ->
                        KalmCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = site.domain,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onDeleteBlockedWebsite(site) },
                                        enabled = !isStrictLocked,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove website",
                                            tint = SoftPeachDark,
                                        )
                                    }
                                    Switch(
                                        checked = site.isEnabled,
                                        onCheckedChange = { onToggleBlockedWebsite(site) },
                                        enabled = !isStrictLocked,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = SoftWhite,
                                            checkedTrackColor = SageGreen,
                                            uncheckedThumbColor = SoftWhite,
                                            uncheckedTrackColor = SoftSand,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddWebsiteDialog) {
        var domainInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddWebsiteDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = SoftWhite,
            title = { Text("Block Website", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = domainInput,
                    onValueChange = { domainInput = it },
                    label = { Text("Domain") },
                    placeholder = { Text("e.g. instagram.com, reddit.com") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddBlockedWebsite(domainInput)
                        showAddWebsiteDialog = false
                    },
                    enabled = domainInput.isNotBlank(),
                    shape = RoundedCornerShape(99.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SageGreen,
                        contentColor = SoftWhite,
                    ),
                ) {
                    Text("Block")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddWebsiteDialog = false }) {
                    Text("Cancel", color = DeepCharcoal)
                }
            },
        )
    }

    if (showSearchAddSheet) {
        SearchAddChannelSheet(
            query = searchQuery,
            results = searchResults,
            existingChannels = channels,
            isSearching = isSearching,
            searchError = searchError,
            onQueryChanged = onSearchQueryChanged,
            onAddResult = onAddSearchedChannel,
            onOpenManualFallback = {
                showSearchAddSheet = false
                showManualAddDialog = true
            },
            onDismiss = { showSearchAddSheet = false },
        )
    }

    if (showAppPickerSheet) {
        AppPickerBottomSheet(
            existingPackages = blockedApps.map { it.packageName }.toSet(),
            onAddApp = { pkg, name ->
                onAddBlockedApp(pkg, name, 30)
            },
            onDismiss = { showAppPickerSheet = false },
        )
    }

    if (showManualAddDialog) {
        ChannelEditorDialog(
            title = "Add by Name / Handle",
            initialName = "",
            initialKeywords = "",
            onDismiss = { showManualAddDialog = false },
            onSave = { name, keywords ->
                onAddChannel(name, keywords)
                showManualAddDialog = false
            },
        )
    }

    editingChannel?.let { target ->
        ChannelEditorDialog(
            title = "Edit Study Channel",
            initialName = target.channelName,
            initialKeywords = target.keywords,
            onDismiss = { editingChannel = null },
            onSave = { name, keywords ->
                onUpdateChannel(target, name, keywords)
                editingChannel = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppPickerBottomSheet(
    existingPackages: Set<String>,
    onAddApp: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filter by remember { mutableStateOf("") }

    val installedApps = remember {
        val pm = context.packageManager
        pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { info ->
                pm.getLaunchIntentForPackage(info.packageName) != null &&
                    info.packageName != context.packageName &&
                    info.packageName != "com.google.android.youtube"
            }
            .map { info ->
                info.packageName to pm.getApplicationLabel(info).toString()
            }
            .sortedBy { it.second.lowercase() }
    }

    val filtered = remember(filter, installedApps) {
        if (filter.isBlank()) installedApps
        else installedApps.filter { it.second.contains(filter, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WarmCream,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "Select Apps to Guard", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search installed apps...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
            ) {
                items(filtered, key = { it.first }) { (pkg, name) ->
                    val added = existingPackages.contains(pkg)
                    KalmCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = name, style = MaterialTheme.typography.titleMedium)
                                Text(text = pkg, style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                            }
                            Button(
                                onClick = { onAddApp(pkg, name) },
                                enabled = !added,
                                shape = RoundedCornerShape(99.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (added) SageGreenSoft else SageGreen,
                                    contentColor = if (added) SageGreenDark else SoftWhite,
                                ),
                            ) {
                                Text(if (added) "Added" else "Add")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchAddChannelSheet(
    query: String,
    results: List<YouTubeChannelSearchResult>,
    existingChannels: List<ChannelWhitelistEntity>,
    isSearching: Boolean,
    searchError: String?,
    onQueryChanged: (String) -> Unit,
    onAddResult: (YouTubeChannelSearchResult) -> Unit,
    onOpenManualFallback: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WarmCream,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "Add YouTube Channel", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Type a channel name (e.g. Physics Wallah, Mohit Tyagi) to add it instantly.",
                style = MaterialTheme.typography.bodyMedium,
            )

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChanged,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search YouTube channels...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (isSearching) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = SageGreen)
                }
            } else if (searchError != null) {
                Text(
                    text = searchError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftPeachDark,
                )
            } else if (results.isNotEmpty()) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                ) {
                    items(results, key = { it.channelId.ifBlank { it.title } }) { item ->
                        val alreadyAdded = existingChannels.any {
                            (item.channelId.isNotBlank() && it.channelId == item.channelId) ||
                                it.channelName.equals(item.title, ignoreCase = true)
                        }
                        KalmCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    AsyncImage(
                                        model = item.thumbnailUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(SageGreenSoft),
                                    )
                                    Column {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        val meta = listOf(item.handle, item.subscriberCountText)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • ")
                                        if (meta.isNotBlank()) {
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Button(
                                    onClick = { onAddResult(item) },
                                    enabled = !alreadyAdded,
                                    shape = RoundedCornerShape(99.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (alreadyAdded) SageGreenSoft else SageGreen,
                                        contentColor = if (alreadyAdded) SageGreenDark else SoftWhite,
                                    ),
                                ) {
                                    Text(if (alreadyAdded) "Added" else "Add")
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                TextButton(onClick = onOpenManualFallback) {
                    Text(
                        text = "Add by name/handle manually (offline)",
                        color = MutedSlate,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelEditorDialog(
    title: String,
    initialName: String,
    initialKeywords: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var keywords by remember { mutableStateOf(initialKeywords) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = SoftWhite,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Channel Name") },
                    placeholder = { Text("e.g. Khan Academy") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = keywords,
                    onValueChange = { keywords = it },
                    label = { Text("Match Keywords (comma-separated)") },
                    placeholder = { Text("Khan Academy, @khanacademy, Sal Khan") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, keywords) },
                enabled = name.isNotBlank(),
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
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = DeepCharcoal)
            }
        },
    )
}
