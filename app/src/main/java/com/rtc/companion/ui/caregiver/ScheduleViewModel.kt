package com.rtc.companion.ui.caregiver

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rtc.companion.domain.model.Schedule
import com.rtc.companion.domain.model.TimeBlock
import com.rtc.companion.domain.repository.ScheduleRepository
import com.rtc.companion.domain.usecase.ScheduleConflictDetector
import com.rtc.companion.domain.usecase.ScheduleReorder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScheduleUiState(
    val schedule: Schedule? = null,
    val blocks: List<TimeBlock> = emptyList(),
    val conflictMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val repository: ScheduleRepository,
) : ViewModel() {

    private val conflictDetector = ScheduleConflictDetector()

    private val activeSchedule = MutableStateFlow<Schedule?>(null)

    private val _conflict = MutableStateFlow<String?>(null)

    val blocks: StateFlow<List<TimeBlock>> = activeSchedule
        .flatMapLatest { schedule ->
            if (schedule == null) flowOf(emptyList()) else repository.observeBlocks(schedule.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conflictMessage: StateFlow<String?> = _conflict.asStateFlow()

    init {
        viewModelScope.launch {
            // Ensure an active schedule exists; create a default one on first use.
            val existing = repository.getActiveScheduleWithBlocks()
            val schedule = if (existing != null) {
                existing.first
            } else {
                val id = repository.upsertSchedule(Schedule(name = "Daily schedule", isActive = true))
                repository.setActive(id)
                repository.observeActiveSchedule() // triggers reactive read
                Schedule(id = id, name = "Daily schedule", isActive = true)
            }
            activeSchedule.value = schedule
        }
    }

    /**
     * Validates and persists a block. Saving is blocked while a conflict exists
     * (Requirement 3.6). Returns true when saved.
     */
    fun saveBlock(
        existingId: Long?,
        title: String,
        startMinutes: Int,
        endMinutes: Int,
        onResult: (Boolean) -> Unit,
    ) {
        val schedule = activeSchedule.value ?: run { onResult(false); return }
        if (title.isBlank()) {
            _conflict.value = "Please enter a title."
            onResult(false); return
        }
        if (endMinutes <= startMinutes) {
            _conflict.value = "End time must be after the start time."
            onResult(false); return
        }
        val candidate = TimeBlock(
            id = existingId ?: 0,
            scheduleId = schedule.id,
            title = title.trim(),
            startMinutes = startMinutes,
            endMinutes = endMinutes,
            position = blocks.value.size,
        )
        val conflicts = conflictDetector.conflicts(candidate, blocks.value)
        if (conflicts.isNotEmpty()) {
            _conflict.value = "This time overlaps: ${conflicts.joinToString { it.title }}. Please resolve it."
            onResult(false); return
        }
        viewModelScope.launch {
            repository.upsertBlock(candidate)
            _conflict.value = null
            onResult(true)
        }
    }

    fun deleteBlock(block: TimeBlock) {
        viewModelScope.launch { repository.deleteBlock(block) }
    }

    /** Moves a block up or down and persists the new ordering. */
    fun move(block: TimeBlock, up: Boolean) {
        val schedule = activeSchedule.value ?: return
        val current = blocks.value.sortedBy { it.position }
        val index = current.indexOfFirst { it.id == block.id }
        if (index < 0) return
        val target = if (up) index - 1 else index + 1
        if (target !in current.indices) return
        val reorderedIds = current.map { it.id }.toMutableList().apply {
            val tmp = this[index]; this[index] = this[target]; this[target] = tmp
        }
        viewModelScope.launch {
            // ScheduleReorder validates the permutation, then persist positions.
            ScheduleReorder.reorder(current, reorderedIds)
            repository.reorderBlocks(schedule.id, reorderedIds)
        }
    }

    fun dismissConflict() { _conflict.value = null }
}
