package com.rtc.companion.warning

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rtc.companion.domain.repository.ScheduleRepository
import com.rtc.companion.domain.repository.SettingsRepository
import com.rtc.companion.domain.usecase.TransitionWarningEvaluator
import com.rtc.companion.util.TimeUtil
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Fires when a scheduled block alarm triggers. Confirms the warning is due via the pure
 * [TransitionWarningEvaluator] (at most one per transition — Requirement 7.6), delivers it,
 * then re-arms the alarm for the same block tomorrow.
 */
@AndroidEntryPoint
class TransitionWarningReceiver : BroadcastReceiver() {

    @Inject lateinit var scheduleRepository: ScheduleRepository
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var notifier: WarningNotifier
    @Inject lateinit var scheduler: TransitionWarningScheduler
    @Inject @com.rtc.companion.di.AppCoroutineScope lateinit var appScope: CoroutineScope

    private val evaluator = TransitionWarningEvaluator()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_WARN) return
        val blockId = intent.getLongExtra(EXTRA_BLOCK_ID, -1L)
        if (blockId < 0) return
        val pending = goAsync()

        appScope.launch {
            try {
                val blocks = scheduleRepository.blocksForActiveSchedule()
                val settings = settingsRepository.get()
                val nowMinutes = TimeUtil.nowMinutes()

                // Evaluate against blocks that have not started yet; the fired block should
                // be the imminent one. alreadyIssued is empty because each alarm fires once
                // per day for its block.
                val warning = evaluator.due(
                    nowMinutes = nowMinutes,
                    leadTimeMinutes = settings.transitionLeadTimeMinutes,
                    blocks = blocks,
                    alreadyIssuedBlockIds = emptySet(),
                )
                if (warning != null && warning.blockId == blockId) {
                    notifier.notifyTransition(
                        nextTitle = warning.nextTitle,
                        remainingMinutes = warning.remainingMinutes,
                        ttsEnabled = settings.ttsEnabled,
                        ttsMuted = settings.ttsMuted,
                    )
                }

                // Re-arm this block for tomorrow.
                blocks.firstOrNull { it.id == blockId }?.let { block ->
                    scheduler.scheduleForBlock(
                        block.id,
                        block.startMinutes,
                        settings.transitionLeadTimeMinutes,
                    )
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_WARN = "com.rtc.companion.action.TRANSITION_WARN"
        const val EXTRA_BLOCK_ID = "extra_block_id"
    }
}
