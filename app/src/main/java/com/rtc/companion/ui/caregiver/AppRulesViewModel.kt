package com.rtc.companion.ui.caregiver

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rtc.companion.domain.model.DistractingApp
import com.rtc.companion.domain.model.InstalledApp
import com.rtc.companion.domain.model.TimeBlock
import com.rtc.companion.domain.repository.AppRuleRepository
import com.rtc.companion.domain.repository.ScheduleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppRulesUiState(
    val installedApps: List<InstalledApp> = emptyList(),
    val distractingPackages: Set<String> = emptySet(),
    val blocks: List<TimeBlock> = emptyList(),
    val loading: Boolean = true,
    /** Package currently open in the "allowed blocks" editor, or null. */
    val editingPackage: String? = null,
    val editingAllowedBlockIds: Set<Long> = emptySet(),
)

@HiltViewModel
class AppRulesViewModel @Inject constructor(
    private val appRuleRepository: AppRuleRepository,
    private val scheduleRepository: ScheduleRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AppRulesUiState())
    val state: StateFlow<AppRulesUiState> = _state.asStateFlow()

    init {
        // Reactive: distracting apps + active-schedule blocks.
        viewModelScope.launch {
            val active = scheduleRepository.getActiveScheduleWithBlocks()
            val blocksFlow = if (active != null) {
                scheduleRepository.observeBlocks(active.first.id)
            } else {
                scheduleRepository.observeActiveSchedule().let {
                    // fall back to empty until an active schedule appears
                    kotlinx.coroutines.flow.flowOf(emptyList())
                }
            }
            combine(
                appRuleRepository.observeDistractingApps(),
                blocksFlow,
            ) { distracting, blocks -> distracting to blocks }
                .collect { (distracting, blocks) ->
                    _state.update {
                        it.copy(
                            distractingPackages = distracting.map(DistractingApp::packageName).toSet(),
                            blocks = blocks,
                        )
                    }
                }
        }
        loadInstalledApps()
    }

    private fun loadInstalledApps() {
        viewModelScope.launch {
            val apps = appRuleRepository.installedApps()
            _state.update { it.copy(installedApps = apps, loading = false) }
        }
    }

    fun toggleDistracting(app: InstalledApp, distracting: Boolean) {
        viewModelScope.launch {
            if (distracting) {
                appRuleRepository.markDistracting(DistractingApp(app.packageName, app.label))
            } else {
                appRuleRepository.unmarkDistracting(app.packageName)
            }
        }
    }

    fun openAllowedBlocksEditor(packageName: String) {
        viewModelScope.launch {
            val allowed = appRuleRepository.allowedBlockIds(packageName).toSet()
            _state.update { it.copy(editingPackage = packageName, editingAllowedBlockIds = allowed) }
        }
    }

    fun toggleAllowedBlock(blockId: Long, allowed: Boolean) {
        _state.update {
            val next = it.editingAllowedBlockIds.toMutableSet()
            if (allowed) next.add(blockId) else next.remove(blockId)
            it.copy(editingAllowedBlockIds = next)
        }
    }

    fun saveAllowedBlocks() {
        val pkg = _state.value.editingPackage ?: return
        val ids = _state.value.editingAllowedBlockIds.toList()
        viewModelScope.launch {
            appRuleRepository.setAllowedBlocks(pkg, ids)
            _state.update { it.copy(editingPackage = null, editingAllowedBlockIds = emptySet()) }
        }
    }

    fun cancelAllowedBlocksEditor() {
        _state.update { it.copy(editingPackage = null, editingAllowedBlockIds = emptySet()) }
    }
}
