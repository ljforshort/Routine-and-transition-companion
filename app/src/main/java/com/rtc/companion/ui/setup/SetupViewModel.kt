package com.rtc.companion.ui.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rtc.companion.domain.repository.SettingsRepository
import com.rtc.companion.domain.usecase.Feature
import com.rtc.companion.domain.usecase.PermissionEvaluator
import com.rtc.companion.domain.usecase.PermissionState
import com.rtc.companion.domain.usecase.PinHash
import com.rtc.companion.permission.PermissionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class SetupUiState(
    val pinCreated: Boolean = false,
    val permissions: PermissionState = PermissionState(),
    val pinError: String? = null,
) {
    val availableFeatures: Set<Feature> get() = PermissionEvaluator.availableFeatures(permissions)
    val hasDetection: Boolean get() = Feature.DETECTION in availableFeatures
    val hasSoftBlock: Boolean get() = Feature.SOFT_BLOCK in availableFeatures
    val hasWarnings: Boolean get() = Feature.TRANSITION_WARNINGS in availableFeatures
}

@HiltViewModel
class SetupViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val permissionManager: PermissionManager,
) : ViewModel() {

    private val _state = MutableStateFlow(SetupUiState())
    val state: StateFlow<SetupUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = settingsRepository.get()
            _state.update { it.copy(pinCreated = settings.caregiverPinHash != null) }
        }
        refreshPermissions()
    }

    /** Re-check permission status; call from the hosting screen's onResume (Requirement 1.7). */
    fun refreshPermissions() {
        _state.update { it.copy(permissions = permissionManager.currentState()) }
    }

    /** Creates the caregiver PIN (Requirement 2.5). */
    fun createPin(pin: String, confirm: String) {
        when {
            pin.length < 4 -> _state.update { it.copy(pinError = "Use at least 4 digits") }
            pin != confirm -> _state.update { it.copy(pinError = "PINs do not match") }
            else -> viewModelScope.launch {
                // PBKDF2 derivation is deliberately slow; keep it off the main thread.
                val hash = withContext(Dispatchers.Default) { PinHash.hash(pin) }
                settingsRepository.update { it.copy(caregiverPinHash = hash) }
                _state.update { it.copy(pinCreated = true, pinError = null) }
            }
        }
    }

    /** Marks first-run setup complete so the app defaults to User_Mode (Requirement 2.2). */
    fun completeSetup(onDone: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(setupComplete = true) }
            onDone()
        }
    }

    fun usageAccessIntent() = permissionManager.usageAccessSettingsIntent()
    fun accessibilityIntent() = permissionManager.accessibilitySettingsIntent()
    fun overlayIntent() = permissionManager.overlaySettingsIntent()
    fun homeLauncherIntent() = permissionManager.homeLauncherSettingsIntent()
}
