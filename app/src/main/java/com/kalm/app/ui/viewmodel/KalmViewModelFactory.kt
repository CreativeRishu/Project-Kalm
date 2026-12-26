package com.kalm.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.kalm.app.KalmApplication

class KalmViewModelFactory(private val app: KalmApplication) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(FocusViewModel::class.java) -> {
                FocusViewModel(app.repository, app.sessionStateManager) as T
            }
            modelClass.isAssignableFrom(ChannelsViewModel::class.java) -> {
                ChannelsViewModel(app.repository, app.sessionStateManager, app.youtubeSearchRepository) as T
            }
            modelClass.isAssignableFrom(HistoryViewModel::class.java) -> {
                HistoryViewModel(app.repository) as T
            }
            modelClass.isAssignableFrom(SetupViewModel::class.java) -> {
                SetupViewModel(app.repository, app.sessionStateManager, app.cloudSyncManager) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
