package com.rtc.companion.detection

import android.content.Context
import com.rtc.companion.domain.model.TimeBlock
import com.rtc.companion.domain.repository.AppRuleRepository
import com.rtc.companion.domain.repository.ScheduleRepository
import com.rtc.companion.domain.repository.SettingsRepository
import com.rtc.companion.domain.usecase.CurrentBlockResolver
import com.rtc.companion.domain.usecase.GateDecision
import com.rtc.companion.domain.usecase.GateDecisionEngine
import com.rtc.companion.overlay.SoftBlockOverlayService
import com.rtc.companion.util.TimeUtil
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Central gate: given a detected foreground package, decides ALLOW vs SOFT_BLOCK using the
 * [GateDecisionEngine] and, on SOFT_BLOCK, launches the [SoftBlockOverlayService].
 *
 * All detection sources (accessibility, usage-stats poller) call [onForegroundPackage].
 */
@Singleton
class GateEnforcer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appRuleRepository: AppRuleRepository,
    private val scheduleRepository: ScheduleRepository,
    private val settingsRepository: SettingsRepository,
) {
    private val engine = GateDecisionEngine()
    private val currentBlockResolver = CurrentBlockResolver()

    /** Debounce so we don't re-block the same package repeatedly within a short window. */
    @Volatile private var lastBlockedPackage: String? = null
    @Volatile private var lastBlockedAt: Long = 0L

    suspend fun onForegroundPackage(pkg: String) {
        if (pkg == context.packageName) return

        val (distracting, allowedIdsByApp) = appRuleRepository.gateSnapshot()
        if (pkg !in distracting) {
            lastBlockedPackage = null
            return
        }

        val blocks = scheduleRepository.blocksForActiveSchedule()
        val nowMinutes = TimeUtil.nowMinutes()
        val allowedBlocksByApp: Map<String, List<TimeBlock>> = allowedIdsByApp.mapValues { (_, ids) ->
            val idSet = ids.toSet()
            blocks.filter { it.id in idSet }
        }

        val decision = engine.decide(pkg, nowMinutes, distracting, allowedBlocksByApp)
        if (decision == GateDecision.SOFT_BLOCK) {
            if (shouldDebounce(pkg)) return
            val currentTitle = currentBlockResolver.current(nowMinutes, blocks)?.title
                ?: "your planned activity"
            val delay = settingsRepository.get().softBlockDelaySeconds
            SoftBlockOverlayService.start(context, currentTitle, delay)
        } else {
            lastBlockedPackage = null
        }
    }

    private fun shouldDebounce(pkg: String): Boolean {
        val now = System.currentTimeMillis()
        val debounced = pkg == lastBlockedPackage && (now - lastBlockedAt) < DEBOUNCE_MS
        lastBlockedPackage = pkg
        lastBlockedAt = now
        return debounced
    }

    private companion object {
        const val DEBOUNCE_MS = 3_000L
    }
}
