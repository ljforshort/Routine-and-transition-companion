package com.rtc.companion.ui.role

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rtc.companion.domain.repository.SettingsRepository
import com.rtc.companion.domain.usecase.PinVerifier
import com.rtc.companion.domain.usecase.Role
import com.rtc.companion.domain.usecase.RoleGuard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class RoleUiState(
    val role: Role = Role.USER,
    val pinPromptVisible: Boolean = false,
    val pinError: String? = null,
)

/**
 * Owns the active [Role] and mediates entry into Caregiver_Mode (Requirement 2). Defaults
 * to User_Mode; a correct PIN enters Caregiver_Mode, an incorrect one is denied and stays
 * in User_Mode (Requirements 2.2, 2.3, 2.4, 2.7).
 */
@HiltViewModel
class RoleViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val guard = RoleGuard(Role.USER)
    private val verifier = PinVerifier()

    private val _state = MutableStateFlow(RoleUiState())
    val state: StateFlow<RoleUiState> = _state.asStateFlow()

    fun requestCaregiverMode() {
        _state.update { it.copy(pinPromptVisible = true, pinError = null) }
    }

    fun cancelPinPrompt() {
        _state.update { it.copy(pinPromptVisible = false, pinError = null) }
    }

    fun submitPin(entered: String) {
        viewModelScope.launch {
            val storedHash = settingsRepository.caregiverPinHash()
            // PBKDF2 verification is deliberately slow; keep it off the main thread.
            val ok = withContext(Dispatchers.Default) { verifier.verify(entered, storedHash) }
            val newRole = guard.enterCaregiver(ok)
            if (ok) {
                _state.update { it.copy(role = newRole, pinPromptVisible = false, pinError = null) }
            } else {
                _state.update { it.copy(pinError = "Incorrect PIN") }
            }
        }
    }

    fun exitCaregiverMode() {
        val newRole = guard.exitCaregiver()
        _state.update { it.copy(role = newRole, pinPromptVisible = false, pinError = null) }
    }

    fun canEdit(): Boolean = guard.canEditSchedulesAndRules()
}
