package com.rtc.companion.warning

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.rtc.companion.domain.repository.ScheduleRepository
import com.rtc.companion.domain.repository.SettingsRepository
import com.rtc.companion.di.AppCoroutineScope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Schedules an exact alarm [leadTime] minutes before each Time_Block start (Requirement
 * 7.1, 7.2). Reschedules whenever the schedule or lead time changes and on boot. Each
 * alarm carries its block id so the [TransitionWarningReceiver] can evaluate and re-arm it
 * for the next day.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class TransitionWarningScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scheduleRepository: ScheduleRepository,
    private val settingsRepository: SettingsRepository,
    @AppCoroutineScope private val appScope: CoroutineScope,
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /** Track scheduled block ids so removed blocks can have their alarms cancelled. */
    private var scheduledBlockIds: Set<Long> = emptySet()
    private var observing = false

    /**
     * Reactively reschedules whenever the active schedule's blocks or the lead-time setting
     * changes (Requirements 7.1, 7.5). Idempotent — safe to call multiple times.
     */
    fun startObserving() {
        if (observing) return
        observing = true
        val blocksFlow = scheduleRepository.observeActiveSchedule().flatMapLatest { schedule ->
            if (schedule == null) flowOf(emptyList()) else scheduleRepository.observeBlocks(schedule.id)
        }
        val leadFlow = settingsRepository.observe().map { it.transitionLeadTimeMinutes }
        blocksFlow.combine(leadFlow) { blocks, lead -> blocks to lead }
            .onEach { (blocks, lead) ->
                val currentIds = blocks.map { it.id }.toSet()
                // Cancel alarms for blocks that no longer exist.
                (scheduledBlockIds - currentIds).forEach { cancelForBlock(it) }
                blocks.forEach { scheduleForBlock(it.id, it.startMinutes, lead) }
                scheduledBlockIds = currentIds
            }
            .launchIn(appScope)
    }

    /** Recomputes and schedules all block alarms. Safe to call repeatedly. */
    fun rescheduleAll() {
        appScope.launch {
            val blocks = scheduleRepository.blocksForActiveSchedule()
            val leadMinutes = settingsRepository.get().transitionLeadTimeMinutes
            blocks.forEach { block ->
                scheduleForBlock(block.id, block.startMinutes, leadMinutes)
            }
            scheduledBlockIds = blocks.map { it.id }.toSet()
        }
    }

    /** Schedules (or re-schedules) the alarm for a single block's next occurrence. */
    fun scheduleForBlock(blockId: Long, blockStartMinutes: Int, leadMinutes: Int) {
        val triggerMinutes = blockStartMinutes - leadMinutes
        val triggerAt = nextOccurrenceMillis(triggerMinutes)
        val pending = pendingIntent(blockId)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    fun cancelForBlock(blockId: Long) {
        alarmManager.cancel(pendingIntent(blockId))
    }

    private fun pendingIntent(blockId: Long): PendingIntent {
        val intent = Intent(context, TransitionWarningReceiver::class.java).apply {
            action = TransitionWarningReceiver.ACTION_WARN
            putExtra(TransitionWarningReceiver.EXTRA_BLOCK_ID, blockId)
        }
        return PendingIntent.getBroadcast(
            context,
            blockId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Next wall-clock millis for [minutesFromMidnight]; if already passed today, tomorrow. */
    private fun nextOccurrenceMillis(minutesFromMidnight: Int): Long {
        val normalized = ((minutesFromMidnight % 1440) + 1440) % 1440
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, normalized / 60)
            set(Calendar.MINUTE, normalized % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}
