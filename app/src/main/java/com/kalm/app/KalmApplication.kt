package com.kalm.app

import android.app.Application
import com.kalm.app.data.local.KalmDatabase
import com.kalm.app.data.preferences.KalmPreferences
import com.kalm.app.data.remote.CloudSyncManager
import com.kalm.app.data.remote.YouTubeChannelSearchRepository
import com.kalm.app.data.repository.KalmRepository
import com.kalm.app.domain.SessionStateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class KalmApplication : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val database by lazy { KalmDatabase.getInstance(this) }
    val preferences by lazy { KalmPreferences(this) }
    val repository by lazy {
        KalmRepository(
            channelDao = database.channelWhitelistDao(),
            blockedAppDao = database.blockedAppDao(),
            blockedWebsiteDao = database.blockedWebsiteDao(),
            userAccountDao = database.userAccountDao(),
            sessionDao = database.studySessionDao(),
            recallDao = database.recallNoteDao(),
            preferences = preferences,
        )
    }
    val sessionStateManager by lazy { SessionStateManager() }
    val youtubeSearchRepository by lazy { YouTubeChannelSearchRepository() }
    val cloudSyncManager by lazy { CloudSyncManager(this) }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch(Dispatchers.IO) {
            repository.ensureDefaultChannels()
            preferences.settingsFlow.collectLatest { settings ->
                sessionStateManager.updateState { current ->
                    val base = current.copy(
                        overlayHeading = settings.overlayHeading,
                        overlayMessage = settings.overlayMessage,
                        blockShorts = settings.blockShorts,
                        blockNonWhitelistedChannels = settings.blockNonWhitelistedChannels,
                        blockSettingsInStrictMode = settings.blockSettingsInStrictMode,
                    )
                    if (current.phase == com.kalm.app.domain.SessionPhase.IDLE) {
                        base.copy(
                            modeName = settings.selectedModeName,
                            totalSeconds = settings.selectedDurationMinutes * 60L,
                            remainingSeconds = settings.selectedDurationMinutes * 60L,
                            studyGuardEnabled = settings.studyGuardEnabled,
                            strictModeEnabled = settings.strictModeEnabled,
                        )
                    } else {
                        base
                    }
                }
            }
        }
    }
}
