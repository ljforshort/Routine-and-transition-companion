package com.rtc.companion.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rtc.companion.domain.model.Settings
import com.rtc.companion.domain.model.TimeBlock
import com.rtc.companion.domain.repository.ScheduleRepository
import com.rtc.companion.domain.repository.SettingsRepository
import com.rtc.companion.domain.usecase.CurrentBlockResolver
import com.rtc.companion.util.TimeUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val blocks: List<TimeBlock> = emptyList(),
    val currentBlockId: Long? = null,
    val currentTitle: String = "Nothing scheduled right now",
    val ttsMuted: Boolean = false,
    val ttsEnabled: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val resolver = CurrentBlockResolver()

    // Emits every minute (and immediately) so the current block updates on boundary crossing.
    private val minuteTicker: Flow<Int> = flow {
        while (true) {
            emit(TimeUtil.nowMinutes())
            delay(60_000L - (System.currentTimeMillis() % 60_000L))
        }
    }

    private val blocksFlow: Flow<List<TimeBlock>> =
        scheduleRepository.observeActiveSchedule().flatMapLatest { schedule ->
            if (schedule == null) flowOf(emptyList()) else scheduleRepository.observeBlocks(schedule.id)
        }

    val state: StateFlow<HomeUiState> =
        combine(blocksFlow, minuteTicker, settingsRepository.observe()) { blocks, nowMinutes, settings ->
            buildState(blocks, nowMinutes, settings)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    private fun buildState(blocks: List<TimeBlock>, nowMinutes: Int, settings: Settings): HomeUiState {
        val current = resolver.current(nowMinutes, blocks)
        return HomeUiState(
            blocks = blocks.sortedBy { it.position },
            currentBlockId = current?.id,
            currentTitle = current?.title ?: "Free time",
            ttsMuted = settings.ttsMuted,
            ttsEnabled = settings.ttsEnabled,
        )
    }

    fun toggleMute() {
        viewModelScope.launch {
            settingsRepository.update { it.copy(ttsMuted = !it.ttsMuted) }
        }
    }
}
