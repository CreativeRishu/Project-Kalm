package com.kalm.app.ui.viewmodel

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kalm.app.data.preferences.KalmSettings
import com.kalm.app.data.remote.CloudSyncManager
import com.kalm.app.data.repository.KalmRepository
import com.kalm.app.domain.SessionStateManager
import com.kalm.app.service.YouTubeGuardService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionStatusState(
    val accessibilityEnabled: Boolean = false,
    val overlayGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val batteryUnrestricted: Boolean = false,
) {
    val readyCount: Int
        get() = listOf(
            accessibilityEnabled,
            overlayGranted,
            notificationsGranted,
            batteryUnrestricted,
        ).count { it }
}

class SetupViewModel(
    private val repository: KalmRepository,
    private val sessionStateManager: SessionStateManager,
    private val cloudSyncManager: CloudSyncManager,
) : ViewModel() {

    private val _permissions = MutableStateFlow(PermissionStatusState())
    val permissions: StateFlow<PermissionStatusState> = _permissions.asStateFlow()

    val settings: StateFlow<KalmSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KalmSettings(),
    )

    fun refresh(context: Context) {
        val expectedComponent = ComponentName(context, YouTubeGuardService::class.java)
        val enabledServicesSetting = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ).orEmpty()
        val accessibilityEnabled = enabledServicesSetting
            .split(':')
            .any { entry ->
                val trimmed = entry.trim()
                trimmed.equals(expectedComponent.flattenToString(), ignoreCase = true) ||
                    trimmed.equals(expectedComponent.flattenToShortString(), ignoreCase = true) ||
                    (trimmed.contains(context.packageName) && trimmed.contains(YouTubeGuardService::class.java.simpleName))
            }

        val overlayGranted = Settings.canDrawOverlays(context)

        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryUnrestricted = pm.isIgnoringBatteryOptimizations(context.packageName)

        _permissions.value = PermissionStatusState(
            accessibilityEnabled = accessibilityEnabled,
            overlayGranted = overlayGranted,
            notificationsGranted = notificationsGranted,
            batteryUnrestricted = batteryUnrestricted,
        )
    }

    fun setOnboardingCompleted(completed: Boolean) {
        viewModelScope.launch {
            repository.preferences.setOnboardingCompleted(completed)
        }
    }

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    val isFirebaseConfigured: Boolean
        get() = cloudSyncManager.isFirebaseConfigured()

    fun signInWithGmail(email: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _authError.value = null
            _syncMessage.value = null
            repository.signInOrRegisterGmail(email, password)
                .onSuccess {
                    cloudSyncManager.signInAndSync(email.trim().lowercase(), password, repository)
                        .onSuccess { msg -> _syncMessage.value = msg }
                        .onFailure { err -> _syncMessage.value = err.message }
                    onSuccess()
                }
                .onFailure { _authError.value = it.message ?: "Sign in failed" }
        }
    }

    fun syncCloudNow() {
        viewModelScope.launch {
            _syncMessage.value = null
            cloudSyncManager.pushBackupToCloud(repository)
                .onSuccess { _syncMessage.value = it }
                .onFailure { _syncMessage.value = it.message }
        }
    }

    fun exportBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = repository.exportFullBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray())
                }
            }.onSuccess {
                _syncMessage.value = "Backup exported to file"
            }.onFailure {
                _syncMessage.value = it.message ?: "Export failed"
            }
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IllegalStateException("Could not read file")
                repository.importFullBackupJson(json).getOrThrow()
            }.onSuccess { msg ->
                _syncMessage.value = msg
            }.onFailure {
                _syncMessage.value = it.message ?: "Import failed"
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            cloudSyncManager.signOut()
            repository.signOut()
            _syncMessage.value = null
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun updateOverlayMessage(message: String) {
        viewModelScope.launch {
            repository.preferences.setOverlayMessage(message)
            val resolved = message.trim().ifEmpty { KalmSettings.DEFAULT_OVERLAY_MESSAGE }
            sessionStateManager.updateState { it.copy(overlayMessage = resolved) }
        }
    }
}
