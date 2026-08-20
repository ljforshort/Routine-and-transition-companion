package com.rtc.companion.ui.scripts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rtc.companion.domain.model.SocialScript
import com.rtc.companion.domain.repository.SocialScriptRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SocialScriptViewModel @Inject constructor(
    private val repository: SocialScriptRepository,
) : ViewModel() {

    val scripts: StateFlow<List<SocialScript>> =
        repository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Creates or updates a custom script (Requirements 10.2, 10.3, 10.7). */
    fun save(id: Long?, title: String, steps: List<String>, onDone: () -> Unit = {}) {
        val cleanedSteps = steps.map { it.trim() }.filter { it.isNotEmpty() }
        if (title.isBlank() || cleanedSteps.isEmpty()) return
        viewModelScope.launch {
            repository.upsert(
                SocialScript(
                    id = id ?: 0,
                    title = title.trim(),
                    steps = cleanedSteps,
                    isBuiltIn = false,
                )
            )
            onDone()
        }
    }

    /** Deletes a custom script; built-in scripts are protected by the DAO (Requirement 10.4). */
    fun delete(script: SocialScript) {
        if (script.isBuiltIn) return
        viewModelScope.launch { repository.deleteCustom(script.id) }
    }
}
