package com.rtc.companion.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rtc.companion.detection.DetectionForegroundService
import com.rtc.companion.detection.DetectionSourceResolver
import com.rtc.companion.domain.repository.SettingsRepository
import com.rtc.companion.domain.usecase.DetectionSource
import com.rtc.companion.warning.TransitionWarningScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SetupGate { LOADING, NEEDS_SETUP, READY }

/**
 * Top-level state: decides whether first-run setup is needed and, once setup is complete,
 * starts the detection service and (re)schedules transition warnings (Requirements 2.2, 5.5,
 * 7.1).
 */
@HiltViewModel
class AppViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val detectionSourceResolver: DetectionSourceResolver,
    private val warningScheduler: TransitionWarningScheduler,
) : ViewModel() {

    private val _gate = MutableStateFlow(SetupGate.LOADING)
    val gate: StateFlow<SetupGate> = _gate.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = settingsRepository.get()
            if (settings.setupComplete) {
                _gate.value = SetupGate.READY
                startBackgroundWork()
            } else {
                _gate.value = SetupGate.NEEDS_SETUP
            }
        }
    }

    fun onSetupComplete() {
        _gate.value = SetupGate.READY
        startBackgroundWork()
    }

    private fun startBackgroundWork() {
        if (detectionSourceResolver.current() != DetectionSource.NONE) {
            DetectionForegroundService.start(context)
        }
        warningScheduler.startObserving()
        warningScheduler.rescheduleAll()
    }
}
