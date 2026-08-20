package com.rtc.companion.ui.caregiver

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rtc.companion.data.remote.SyncWorker
import com.rtc.companion.domain.model.Settings
import com.rtc.companion.domain.repository.SettingsRepository
import com.rtc.companion.domain.repository.SyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: SettingsRepository,
    private val syncRepository: SyncRepository,
) : ViewModel() {

    val settings: StateFlow<Settings> =
        repository.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings())

    val syncStatus: StateFlow<String?> =
        syncRepository.observeStatus().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setSoftBlockDelay(seconds: Int) = update { it.copy(softBlockDelaySeconds = seconds.coerceIn(0, 120)) }

    fun setTransitionLeadTime(minutes: Int) = update { it.copy(transitionLeadTimeMinutes = minutes.coerceIn(1, 60)) }

    fun setTtsEnabled(enabled: Boolean) = update { it.copy(ttsEnabled = enabled) }

    fun setCloudSyncEnabled(enabled: Boolean) {
        update { it.copy(cloudSyncEnabled = enabled) }
        if (enabled) SyncWorker.enqueue(context)
    }

    /** Manual "sync now"; only performs an attempt when sync is enabled (Requirement 12.2). */
    fun syncNow() {
        viewModelScope.launch { syncRepository.sync() }
    }

    private fun update(transform: (Settings) -> Settings) {
        viewModelScope.launch { repository.update(transform) }
    }
}
