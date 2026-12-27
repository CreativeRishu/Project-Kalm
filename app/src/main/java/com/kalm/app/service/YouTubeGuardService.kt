package com.kalm.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.kalm.app.KalmApplication
import com.kalm.app.MainActivity
import com.kalm.app.data.local.BlockedAppEntity
import com.kalm.app.data.local.BlockedWebsiteEntity
import com.kalm.app.data.local.ChannelWhitelistEntity
import com.kalm.app.data.preferences.KalmSettings
import com.kalm.app.domain.FocusSessionState
import com.kalm.app.domain.SessionPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class YouTubeGuardService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var messageTextView: TextView? = null
    private var countdownTextView: TextView? = null
    private var subtitleTextView: TextView? = null
    private var extendButton: TextView? = null
    private var emergencyExitLink: TextView? = null
    private var pendingExtendAction: (() -> Unit)? = null

    private var leisureTickerJob: Job? = null
    private var extendCooldownJob: Job? = null

    @Volatile
    private var cachedChannels: List<ChannelWhitelistEntity> = emptyList()

    @Volatile
    private var cachedBlockedApps: Map<String, BlockedAppEntity> = emptyMap()

    @Volatile
    private var cachedBlockedWebsites: List<BlockedWebsiteEntity> = emptyList()

    @Volatile
    private var cachedSettings: KalmSettings = KalmSettings()

    @Volatile
    private var lastWhitelistedChannelName: String? = null

    @Volatile
    private var isWatchingNonEduInLeisure: Boolean = false

    @Volatile
    private var activeBlockedLeisurePkg: String? = null

    @Volatile
    private var lastEvalMs: Long = 0L

    @Volatile
    private var lastSuppressUntilMs: Long = 0L

    @Volatile
    private var lastBlockedTrackMs: Long = 0L

    private val app: KalmApplication
        get() = application as KalmApplication

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        serviceScope.launch {
            app.repository.channelsFlow.collectLatest { channels ->
                cachedChannels = channels.filter { it.isEnabled }
                evaluateActiveWindow(force = true)
            }
        }

        serviceScope.launch {
            app.repository.blockedAppsFlow.collectLatest { apps ->
                cachedBlockedApps = apps.filter { it.isEnabled }.associateBy { it.packageName }
                evaluateActiveWindow(force = true)
            }
        }

        serviceScope.launch {
            app.repository.blockedWebsitesFlow.collectLatest { sites ->
                cachedBlockedWebsites = sites.filter { it.isEnabled }
                evaluateActiveWindow(force = true)
            }
        }

        serviceScope.launch {
            app.repository.settingsFlow.collectLatest { settings ->
                cachedSettings = settings
                evaluateActiveWindow(force = true)
            }
        }

        serviceScope.launch {
            app.sessionStateManager.state.collectLatest { state ->
                updateOverlayCountdown(state)
                emergencyExitLink?.visibility = if (state.strictModeEnabled) View.VISIBLE else View.GONE
                evaluateActiveWindow(force = true)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return

        // Ignore transient system/IME/own-overlay events so the overlay never strobes or flashes.
        if (
            pkg == packageName ||
            pkg == "com.android.systemui" ||
            pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("keyboard", ignoreCase = true)
        ) {
            return
        }

        if (pkg != YOUTUBE_PACKAGE &&
            pkg != SETTINGS_PACKAGE &&
            !cachedBlockedApps.containsKey(pkg) &&
            !BROWSER_PACKAGES.contains(pkg)
        ) {
            isWatchingNonEduInLeisure = false
            activeBlockedLeisurePkg = null
            lastWhitelistedChannelName = null
            stopLeisureTicker()
            hideOverlay()
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastEvalMs < EVAL_THROTTLE_MS) {
            return
        }
        lastEvalMs = now
        evaluateActiveWindow(fallbackRoot = event.source)
    }

    override fun onInterrupt() {
        stopLeisureTicker()
        hideOverlay()
    }

    override fun onDestroy() {
        stopLeisureTicker()
        hideOverlay()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun evaluateActiveWindow(
        fallbackRoot: AccessibilityNodeInfo? = null,
        force: Boolean = false,
    ) {
        if (System.currentTimeMillis() < lastSuppressUntilMs) {
            return
        }

        val root = rootInActiveWindow ?: fallbackRoot ?: return
        val activePkg = root.packageName?.toString() ?: return

        // Never tear down overlay if the active root is SystemUI or our own overlay
        if (activePkg == packageName || activePkg == "com.android.systemui") {
            return
        }

        val state = app.sessionStateManager.state.value

        if (activePkg == SETTINGS_PACKAGE) {
            isWatchingNonEduInLeisure = false
            stopLeisureTicker()
            if (state.isSettingsBlocked) {
                showOverlay(
                    headline = state.overlayHeading,
                    subtext = "Android Settings are locked during Strict Mode.",
                    state = state,
                )
            } else {
                hideOverlay()
            }
            return
        }

        val blockedApp = cachedBlockedApps[activePkg]
        if (blockedApp != null) {
            isWatchingNonEduInLeisure = false
            // Allow blocked apps during Pomodoro breaks (RELAX_BREAK)
            if (state.phase == SessionPhase.RELAX_BREAK) {
                activeBlockedLeisurePkg = null
                stopLeisureTicker()
                hideOverlay()
                return
            }

            if (state.isYouTubeStudyGuardActive) {
                activeBlockedLeisurePkg = null
                stopLeisureTicker()
                trackBlockedDistraction()
                showOverlay(
                    headline = state.overlayHeading,
                    subtext = "${blockedApp.appName} is paused while you study.",
                    state = state,
                )
                return
            }

            // Leisure mode: track daily limit + bonus +5m extensions for this blocked app (3 AM rollover)
            val todayStr = KalmSettings.studyDayKey()
            val isNewExtDay = blockedApp.lastExtensionDate != todayStr
            val maxExt = if (isNewExtDay) 1 else blockedApp.maxDailyExtensions
            val usedToday = if (blockedApp.lastUsedDate == todayStr) blockedApp.usedSecondsToday else 0L
            val bonusMin = if (isNewExtDay) 0 else blockedApp.bonusMinutesToday
            val usedExt = if (isNewExtDay) 0 else blockedApp.extensionsUsedToday
            val extensionsLeft = (maxExt - usedExt).coerceAtLeast(0)
            val limitSec = (blockedApp.dailyLimitMinutes + bonusMin) * 60L

            if (usedToday >= limitSec) {
                activeBlockedLeisurePkg = null
                stopLeisureTicker()
                showOverlay(
                    headline = "${blockedApp.appName} limit reached",
                    subtext = "You've reached your ${blockedApp.dailyLimitMinutes}m daily limit.",
                    state = state,
                    customBadgeText = "${extensionsLeft} × +5m extensions left today",
                    extendLabel = if (extensionsLeft > 0) "Extend +5 min ($extensionsLeft left)" else null,
                    onExtend = if (extensionsLeft > 0) {
                        {
                            serviceScope.launch {
                                app.repository.grantBlockedAppFiveMinExtension(blockedApp.packageName, todayStr)
                                lastSuppressUntilMs = System.currentTimeMillis() + 1200L
                                hideOverlay()
                            }
                        }
                    } else null,
                )
            } else {
                activeBlockedLeisurePkg = blockedApp.packageName
                startLeisureTicker()
                hideOverlay()
            }
            return
        }

        // Browser Website Blocking during Focus (allowed during Pomodoro breaks)
        if (BROWSER_PACKAGES.contains(activePkg)) {
            isWatchingNonEduInLeisure = false
            activeBlockedLeisurePkg = null
            stopLeisureTicker()
            if (state.isYouTubeStudyGuardActive && cachedBlockedWebsites.isNotEmpty()) {
                val matchedSite = findBlockedWebsiteInBrowser(root)
                if (matchedSite != null) {
                    trackBlockedDistraction()
                    showOverlay(
                        headline = state.overlayHeading,
                        subtext = "${matchedSite.domain} is blocked while studying.",
                        state = state,
                    )
                    return
                }
            }
            hideOverlay()
            return
        }

        if (activePkg != YOUTUBE_PACKAGE) {
            isWatchingNonEduInLeisure = false
            activeBlockedLeisurePkg = null
            lastWhitelistedChannelName = null
            stopLeisureTicker()
            hideOverlay()
            return
        }

        // During Pomodoro Relax Break: allow YouTube / breaks per user preference
        if (state.phase == SessionPhase.RELAX_BREAK) {
            isWatchingNonEduInLeisure = false
            activeBlockedLeisurePkg = null
            stopLeisureTicker()
            hideOverlay()
            return
        }

        val inspection = inspectYouTubeTree(root)
        val matchedChannel = findMatchedWhitelistedChannel(inspection.visibleTexts)

        // Study Guard active during Focus session
        if (state.isYouTubeStudyGuardActive) {
            isWatchingNonEduInLeisure = false
            stopLeisureTicker()

            if (state.blockShorts && inspection.isShorts) {
                lastWhitelistedChannelName = null
                trackBlockedDistraction()
                showOverlay(
                    headline = state.overlayHeading,
                    subtext = "${state.overlayMessage} (Shorts blocked)",
                    state = state,
                )
                return
            }

            if (state.blockNonWhitelistedChannels && inspection.isVideoOrChannel) {
                if (matchedChannel != null) {
                    lastWhitelistedChannelName = matchedChannel.channelName
                    app.sessionStateManager.recordChannelVisited(matchedChannel.channelName)
                    hideOverlay()
                } else if (inspection.isFullscreenPlayer && lastWhitelistedChannelName != null) {
                    // In YouTube landscape fullscreen, channel metadata is hidden from the tree;
                    // preserve the active whitelisted study channel instead of falsely blocking/flashing.
                    hideOverlay()
                } else {
                    lastWhitelistedChannelName = null
                    trackBlockedDistraction()
                    showOverlay(
                        headline = state.overlayHeading,
                        subtext = state.overlayMessage,
                        state = state,
                    )
                }
            } else {
                // Hysteresis: if overlay is already showing on YouTube, do NOT flicker-hide it
                // on transient player/control layout frames where metadata briefly disappears.
                if (overlayView == null) {
                    lastWhitelistedChannelName = null
                    hideOverlay()
                }
            }
            return
        }

        // Leisure Mode: Educational channels have NO limit; non-whitelisted YouTube counts toward daily limit.
        val settings = cachedSettings
        if (settings.leisureLimitEnabled && (inspection.isShorts || inspection.isVideoOrChannel)) {
            if (matchedChannel != null && !inspection.isShorts) {
                isWatchingNonEduInLeisure = false
                stopLeisureTicker()
                hideOverlay()
            } else {
                val todayStr = KalmSettings.studyDayKey()
                val isNewExtDay = settings.leisureExtensionDate != todayStr
                val maxExt = if (isNewExtDay) 1 else settings.leisureMaxDailyExtensions
                val bonusMin = if (isNewExtDay) 0 else settings.leisureBonusMinutesToday
                val usedExt = if (isNewExtDay) 0 else settings.leisureExtensionsUsedToday
                val extensionsLeft = (maxExt - usedExt).coerceAtLeast(0)
                val limitSec = (settings.dailyLeisureLimitMinutes + bonusMin) * 60L
                val usedToday = if (settings.leisureLastDate == todayStr) settings.leisureUsedSecondsToday else 0L

                if (usedToday >= limitSec) {
                    isWatchingNonEduInLeisure = false
                    stopLeisureTicker()
                    showOverlay(
                        headline = "Leisure limit reached",
                        subtext = "You used ${settings.dailyLeisureLimitMinutes}m today. Study channels are still unlimited.",
                        state = state,
                        customBadgeText = "${settings.leisureStreakDays}-day streak • $extensionsLeft × +5m left",
                        extendLabel = if (extensionsLeft > 0) "Extend +5 min ($extensionsLeft left)" else null,
                        onExtend = if (extensionsLeft > 0) {
                            {
                                serviceScope.launch {
                                    app.preferences.grantLeisureFiveMinExtension(todayStr)
                                    lastSuppressUntilMs = System.currentTimeMillis() + 1200L
                                    hideOverlay()
                                }
                            }
                        } else null,
                    )
                } else {
                    isWatchingNonEduInLeisure = true
                    startLeisureTicker()
                    hideOverlay()
                }
            }
        } else {
            isWatchingNonEduInLeisure = false
            stopLeisureTicker()
            hideOverlay()
        }
    }

    private fun startLeisureTicker() {
        if (leisureTickerJob?.isActive == true) return
        leisureTickerJob = serviceScope.launch {
            while (isWatchingNonEduInLeisure || activeBlockedLeisurePkg != null) {
                delay(5000L)
                val todayStr = KalmSettings.studyDayKey()
                if (isWatchingNonEduInLeisure) {
                    app.preferences.recordLeisureYouTubeSeconds(5L, todayStr)
                }
                activeBlockedLeisurePkg?.let { pkg ->
                    app.repository.recordBlockedAppUsage(pkg, 5L, todayStr)
                }
            }
        }
    }

    private fun stopLeisureTicker() {
        leisureTickerJob?.cancel()
        leisureTickerJob = null
    }

    private fun findMatchedWhitelistedChannel(visibleTexts: List<String>): ChannelWhitelistEntity? {
        return cachedChannels.firstOrNull { channel ->
            val keys = buildList {
                addAll(channel.parsedKeywords())
                if (channel.channelName.isNotBlank()) add(channel.channelName.trim())
                if (channel.handle.isNotBlank()) add(channel.handle.trim())
            }
            visibleTexts.any { text ->
                keys.any { keyword ->
                    keyword.isNotBlank() && text.contains(keyword, ignoreCase = true)
                }
            }
        }
    }

    private fun findBlockedWebsiteInBrowser(root: AccessibilityNodeInfo): BlockedWebsiteEntity? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < 400) {
            val node = queue.removeFirst()
            visited++
            val viewId = node.viewIdResourceName?.lowercase().orEmpty()
            val text = node.text?.toString()?.trim().orEmpty()
            val isUrlNode = viewId.contains("url_bar") ||
                viewId.contains("location_bar") ||
                viewId.contains("url_view") ||
                viewId.contains("omnibox") ||
                (text.contains(".") && !text.contains(" "))
            if (isUrlNode && text.isNotEmpty()) {
                val match = cachedBlockedWebsites.firstOrNull { site ->
                    text.contains(site.domain, ignoreCase = true)
                }
                if (match != null) return match
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.addLast(it) }
            }
        }
        return null
    }

    private data class TreeInspectionResult(
        val isShorts: Boolean,
        val isVideoOrChannel: Boolean,
        val isFullscreenPlayer: Boolean,
        val visibleTexts: List<String>,
    )

    private fun inspectYouTubeTree(root: AccessibilityNodeInfo): TreeInspectionResult {
        var isShorts = false
        var isVideoOrChannel = false
        var isFullscreenPlayer = false
        val texts = ArrayList<String>(96)
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0

        while (queue.isNotEmpty() && visited < MAX_INSPECTED_NODES) {
            val node = queue.removeFirst()
            visited++

            val viewId = node.viewIdResourceName?.lowercase().orEmpty()
            val text = node.text?.toString()?.trim().orEmpty()
            val desc = node.contentDescription?.toString()?.trim().orEmpty()

            if (text.isNotEmpty()) texts.add(text)
            if (desc.isNotEmpty()) texts.add(desc)

            if (
                viewId.contains("reel") ||
                viewId.contains("shorts_player") ||
                viewId.contains("shorts_container") ||
                viewId.contains("shorts_lockup") ||
                (node.isSelected &&
                    (text.equals("Shorts", ignoreCase = true) || desc.equals("Shorts", ignoreCase = true))) ||
                desc.contains("Use this sound", ignoreCase = true) ||
                desc.contains("Original sound", ignoreCase = true) ||
                desc.equals("Remix", ignoreCase = true)
            ) {
                isShorts = true
            }

            if (
                viewId.contains("watch_player") ||
                viewId.contains("player_view") ||
                viewId.contains("next_gen_watch_layout") ||
                viewId.contains("video_metadata_layout") ||
                viewId.contains("channel_name") ||
                viewId.contains("owner_name") ||
                viewId.contains("channel_header") ||
                viewId.contains("channel_title") ||
                viewId.contains("c4_tabbed_header") ||
                viewId.contains("subscribe_button") ||
                viewId.contains("watch_while_time_bar") ||
                desc.contains("Enter fullscreen", ignoreCase = true) ||
                desc.contains("Miniplayer", ignoreCase = true) ||
                desc.contains("Like this video", ignoreCase = true) ||
                desc.contains("Save to playlist", ignoreCase = true) ||
                text.equals("Subscribe", ignoreCase = true)
            ) {
                isVideoOrChannel = true
            }

            if (desc.contains("Exit fullscreen", ignoreCase = true) ||
                viewId.contains("fullscreen_button")
            ) {
                isFullscreenPlayer = true
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.addLast(it) }
            }
        }

        return TreeInspectionResult(
            isShorts = isShorts,
            isVideoOrChannel = isVideoOrChannel,
            isFullscreenPlayer = isFullscreenPlayer,
            visibleTexts = texts,
        )
    }

    private fun trackBlockedDistraction() {
        val now = System.currentTimeMillis()
        if (overlayView == null && now - lastBlockedTrackMs > 2500L) {
            lastBlockedTrackMs = now
            app.sessionStateManager.recordDistractionBlocked()
        }
    }

    private fun showOverlay(
        headline: String,
        subtext: String,
        state: FocusSessionState,
        customBadgeText: String? = null,
        extendLabel: String? = null,
        onExtend: (() -> Unit)? = null,
    ) {
        pendingExtendAction = onExtend
        if (overlayView != null) {
            messageTextView?.text = headline
            subtitleTextView?.text = subtext
            if (customBadgeText != null) {
                countdownTextView?.text = customBadgeText
            } else {
                updateOverlayCountdown(state)
            }
            extendButton?.apply {
                if (extendLabel != null && onExtend != null) {
                    text = extendLabel
                    visibility = View.VISIBLE
                } else {
                    visibility = View.GONE
                }
            }
            return
        }

        val wm = windowManager ?: return
        val rootContainer = buildOverlayView(headline, subtext, state, customBadgeText, extendLabel)

        val primaryType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        val layoutParams = createOverlayLayoutParams(primaryType)

        try {
            wm.addView(rootContainer, layoutParams)
            overlayView = rootContainer
        } catch (_: Exception) {
            if (Settings.canDrawOverlays(this)) {
                try {
                    val fallbackParams = createOverlayLayoutParams(
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    )
                    wm.addView(rootContainer, fallbackParams)
                    overlayView = rootContainer
                } catch (_: Exception) {
                    overlayView = null
                }
            }
        }
    }

    private fun createOverlayLayoutParams(windowType: Int): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
        }
    }

    private fun buildOverlayView(
        headline: String,
        subtext: String,
        state: FocusSessionState,
        customBadgeText: String?,
        extendLabel: String?,
    ): View {
        val density = resources.displayMetrics.density
        val screenWidthPx = resources.displayMetrics.widthPixels
        fun dp(value: Int): Int = (value * density).toInt()

        // Deeper dark tint (~88% black) so the background app is heavily dimmed
        val backdrop = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#E0000000"))
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
            requestFocus()
            setOnKeyListener { _, keyCode, event ->
                keyCode == KeyEvent.KEYCODE_BACK &&
                    (event.action == KeyEvent.ACTION_UP || event.action == KeyEvent.ACTION_DOWN)
            }
        }

        // Compact half-size popup card (max 300dp wide)
        val cardWidth = minOf(dp(300), (screenWidthPx * 0.80f).toInt())
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(22), dp(20), dp(18))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFFFFF"))
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), Color.parseColor("#EAE3D9"))
            }
            isClickable = true
        }

        val iconBadge = TextView(this).apply {
            text = "✦"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(Color.parseColor("#D98E73"))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFFDF0EB"))
                shape = GradientDrawable.OVAL
                setStroke(dp(1), Color.parseColor("#FFF2B8A2"))
            }
        }
        card.addView(
            iconBadge,
            LinearLayout.LayoutParams(dp(42), dp(42)).apply { bottomMargin = dp(12) },
        )

        val messageView = TextView(this).apply {
            text = headline
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(Color.parseColor("#2D3134"))
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        messageTextView = messageView
        card.addView(
            messageView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(6) },
        )

        val subView = TextView(this).apply {
            text = subtext
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Color.parseColor("#6C757D"))
            gravity = Gravity.CENTER
            setLineSpacing(dp(2).toFloat(), 1f)
        }
        subtitleTextView = subView
        card.addView(
            subView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(14) },
        )

        val countdownView = TextView(this).apply {
            text = customBadgeText ?: formatCountdownLabel(state)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(Color.parseColor("#2D3134"))
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(6), dp(14), dp(6))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFEAF2EE"))
                cornerRadius = dp(99).toFloat()
            }
        }
        countdownTextView = countdownView
        card.addView(
            countdownView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(16) },
        )

        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val backButton = TextView(this).apply {
            text = "Go Back"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Color.parseColor("#2D3134"))
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(11), dp(12), dp(11))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F3EFE8"))
                cornerRadius = dp(99).toFloat()
                setStroke(dp(1), Color.parseColor("#EAE3D9"))
            }
            setOnClickListener {
                lastSuppressUntilMs = System.currentTimeMillis() + 800L
                hideOverlay()
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        }

        val homeButton = TextView(this).apply {
            text = "Home"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Color.WHITE)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(11), dp(12), dp(11))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#88B09E"))
                cornerRadius = dp(99).toFloat()
            }
            setOnClickListener {
                lastSuppressUntilMs = System.currentTimeMillis() + 900L
                hideOverlay()
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
        }

        actionsRow.addView(
            backButton,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(8)
            },
        )
        actionsRow.addView(
            homeButton,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )

        card.addView(
            actionsRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(8) },
        )

        val extendBtn = TextView(this).apply {
            text = extendLabel ?: "Extend +5 min"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Color.parseColor("#678F7D"))
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(9), dp(14), dp(9))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFEAF2EE"))
                cornerRadius = dp(99).toFloat()
                setStroke(dp(1), Color.parseColor("#88B09E"))
            }
            visibility = if (extendLabel != null && pendingExtendAction != null) View.VISIBLE else View.GONE
            setOnClickListener {
                if (extendCooldownJob?.isActive == true) return@setOnClickListener
                val action = pendingExtendAction ?: return@setOnClickListener
                isEnabled = false
                subtitleTextView?.text = "Extending pauses your goal. Wait 20s to confirm +5 min."
                extendCooldownJob = serviceScope.launch {
                    for (sec in 20 downTo 1) {
                        text = "Wait ${sec}s to confirm +5 min..."
                        delay(1000L)
                    }
                    action.invoke()
                }
            }
        }
        extendButton = extendBtn
        card.addView(
            extendBtn,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(6) },
        )

        val whitelistLink = TextView(this).apply {
            text = "Open Whitelist"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Color.parseColor("#8E7BAE"))
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(6), dp(12), dp(4))
            setOnClickListener {
                lastSuppressUntilMs = System.currentTimeMillis() + 900L
                hideOverlay()
                app.sessionStateManager.requestOpenWhitelist()
                val intent = Intent(this@YouTubeGuardService, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(MainActivity.EXTRA_OPEN_WHITELIST, true)
                }
                startActivity(intent)
            }
        }
        card.addView(
            whitelistLink,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ),
        )

        val emergencyLink = TextView(this).apply {
            text = "Emergency Exit"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(Color.parseColor("#D98E73"))
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(4), dp(12), dp(4))
            visibility = if (state.strictModeEnabled) View.VISIBLE else View.GONE
            setOnClickListener {
                lastSuppressUntilMs = System.currentTimeMillis() + 900L
                hideOverlay()
                app.sessionStateManager.requestEmergencyExit()
                val intent = Intent(this@YouTubeGuardService, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(MainActivity.EXTRA_EMERGENCY_EXIT, true)
                }
                startActivity(intent)
            }
        }
        emergencyExitLink = emergencyLink
        card.addView(
            emergencyLink,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ),
        )

        val cardParams = FrameLayout.LayoutParams(
            cardWidth,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER,
        )
        backdrop.addView(card, cardParams)
        return backdrop
    }

    private fun updateOverlayCountdown(state: FocusSessionState) {
        countdownTextView?.text = formatCountdownLabel(state)
    }

    private fun formatCountdownLabel(state: FocusSessionState): String {
        val time = FocusTimerService.formatTime(
            if (state.focusMode == com.kalm.app.domain.FocusMode.STOPWATCH) {
                state.elapsedSeconds
            } else {
                state.remainingSeconds
            },
        )
        return if (state.isYouTubeFullyBlocked) {
            "$time left in Relax Break"
        } else {
            "$time • ${state.modeName}"
        }
    }

    private fun hideOverlay() {
        extendCooldownJob?.cancel()
        extendCooldownJob = null
        val view = overlayView ?: return
        try {
            windowManager?.removeViewImmediate(view)
        } catch (_: Exception) {
        } finally {
            overlayView = null
            messageTextView = null
            countdownTextView = null
            subtitleTextView = null
            extendButton = null
            emergencyExitLink = null
            pendingExtendAction = null
        }
    }

    companion object {
        private const val YOUTUBE_PACKAGE = "com.google.android.youtube"
        private const val SETTINGS_PACKAGE = "com.android.settings"
        private val BROWSER_PACKAGES = setOf(
            "com.android.chrome",
            "com.sec.android.app.sbrowser",
            "org.mozilla.firefox",
            "com.brave.browser",
            "com.microsoft.emmx",
            "com.opera.browser",
            "com.UCMobile.intl",
            "com.kiwibrowser.browser",
        )
        private const val MAX_INSPECTED_NODES = 1200
        private const val EVAL_THROTTLE_MS = 180L
    }
}
