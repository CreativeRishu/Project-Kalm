package com.kalm.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kalm.app.data.local.BlockedAppEntity
import com.kalm.app.data.local.BlockedWebsiteEntity
import com.kalm.app.data.local.ChannelWhitelistEntity
import com.kalm.app.data.remote.YouTubeChannelSearchRepository
import com.kalm.app.data.remote.YouTubeChannelSearchResult
import com.kalm.app.data.repository.KalmRepository
import com.kalm.app.domain.SessionPhase
import com.kalm.app.domain.SessionStateManager
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class ChannelsViewModel(
    private val repository: KalmRepository,
    sessionStateManager: SessionStateManager,
    private val searchRepository: YouTubeChannelSearchRepository,
) : ViewModel() {

    val channels: StateFlow<List<ChannelWhitelistEntity>> = repository.channelsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val blockedApps: StateFlow<List<BlockedAppEntity>> = repository.blockedAppsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val blockedWebsites: StateFlow<List<BlockedWebsiteEntity>> = repository.blockedWebsitesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val isStrictLocked: StateFlow<Boolean> = sessionStateManager.state
        .map { it.phase == SessionPhase.FOCUSING && it.strictModeEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<YouTubeChannelSearchResult>>(emptyList())
    val searchResults: StateFlow<List<YouTubeChannelSearchResult>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    init {
        viewModelScope.launch {
            _searchQuery
                .debounce(500L)
                .map { it.trim() }
                .distinctUntilChanged()
                .collectLatest { query ->
                    if (query.isEmpty()) {
                        _searchResults.value = emptyList()
                        _searchError.value = null
                        _isSearching.value = false
                    } else {
                        _isSearching.value = true
                        _searchError.value = null
                        val apiKey = repository.preferences.getSettings().youtubeApiKey
                        searchRepository.searchChannels(query, apiKey)
                            .onSuccess { results ->
                                _searchResults.value = results
                            }
                            .onFailure { err ->
                                _searchResults.value = emptyList()
                                _searchError.value = err.message ?: "Unable to search YouTube"
                            }
                        _isSearching.value = false
                    }
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _searchResults.value = emptyList()
        _searchError.value = null
    }

    fun addSearchedChannel(result: YouTubeChannelSearchResult) {
        if (isStrictLocked.value) return
        val keywords = buildList {
            add(result.title)
            if (result.handle.isNotBlank()) add(result.handle)
            if (result.channelId.isNotBlank()) add(result.channelId)
        }.joinToString(", ")

        viewModelScope.launch {
            repository.addChannel(
                name = result.title,
                keywords = keywords,
                handle = result.handle,
                channelId = result.channelId,
                thumbnailUrl = result.thumbnailUrl,
            )
        }
    }

    fun addChannel(name: String, keywords: String) {
        if (isStrictLocked.value || name.isBlank()) return
        val normalizedKeywords = keywords.trim().ifEmpty { name.trim() }
        viewModelScope.launch {
            repository.addChannel(name = name, keywords = normalizedKeywords)
        }
    }

    fun updateChannel(channel: ChannelWhitelistEntity, newName: String, newKeywords: String) {
        if (isStrictLocked.value || newName.isBlank()) return
        viewModelScope.launch {
            repository.updateChannel(
                channel.copy(
                    channelName = newName.trim(),
                    keywords = newKeywords.trim().ifEmpty { newName.trim() },
                ),
            )
        }
    }

    fun toggleChannelEnabled(channel: ChannelWhitelistEntity) {
        if (isStrictLocked.value) return
        viewModelScope.launch {
            repository.updateChannel(channel.copy(isEnabled = !channel.isEnabled))
        }
    }

    fun deleteChannel(channel: ChannelWhitelistEntity) {
        if (isStrictLocked.value) return
        viewModelScope.launch {
            repository.deleteChannel(channel)
        }
    }

    fun addOrUpdateBlockedApp(packageName: String, appName: String, dailyLimitMinutes: Int) {
        if (isStrictLocked.value) return
        viewModelScope.launch {
            repository.upsertBlockedApp(
                BlockedAppEntity(
                    packageName = packageName,
                    appName = appName,
                    isEnabled = true,
                    dailyLimitMinutes = dailyLimitMinutes.coerceIn(5, 240),
                ),
            )
        }
    }

    fun toggleBlockedApp(app: BlockedAppEntity) {
        if (isStrictLocked.value) return
        viewModelScope.launch {
            repository.upsertBlockedApp(app.copy(isEnabled = !app.isEnabled))
        }
    }

    fun updateBlockedAppLimit(app: BlockedAppEntity, minutes: Int) {
        if (isStrictLocked.value) return
        viewModelScope.launch {
            repository.upsertBlockedApp(app.copy(dailyLimitMinutes = minutes.coerceIn(5, 240)))
        }
    }

    fun updateBlockedAppMaxExtensions(app: BlockedAppEntity, maxExtensions: Int) {
        if (isStrictLocked.value) return
        viewModelScope.launch {
            repository.upsertBlockedApp(app.copy(maxDailyExtensions = maxExtensions.coerceIn(1, 6)))
        }
    }

    fun deleteBlockedApp(app: BlockedAppEntity) {
        if (isStrictLocked.value) return
        viewModelScope.launch {
            repository.deleteBlockedApp(app)
        }
    }

    fun addBlockedWebsite(domain: String) {
        if (isStrictLocked.value || domain.isBlank()) return
        viewModelScope.launch {
            repository.upsertBlockedWebsite(BlockedWebsiteEntity(domain = domain))
        }
    }

    fun toggleBlockedWebsite(site: BlockedWebsiteEntity) {
        if (isStrictLocked.value) return
        viewModelScope.launch {
            repository.upsertBlockedWebsite(site.copy(isEnabled = !site.isEnabled))
        }
    }

    fun deleteBlockedWebsite(site: BlockedWebsiteEntity) {
        if (isStrictLocked.value) return
        viewModelScope.launch {
            repository.deleteBlockedWebsite(site)
        }
    }
}
