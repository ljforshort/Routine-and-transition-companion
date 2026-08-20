package com.rtc.companion.domain.usecase

import com.rtc.companion.domain.model.TimeBlock

enum class GateDecision { ALLOW, SOFT_BLOCK }

/**
 * Decides whether a foreground application should be allowed or soft-blocked.
 *
 * Property 5 (Gate decision correctness): returns SOFT_BLOCK iff the application is a
 * Distracting_App and the current time lies within none of its assigned allowed
 * Time_Blocks; otherwise ALLOW. A Distracting_App with no assigned blocks is never allowed.
 *
 * Pure and framework-free so it can be validated with property tests on the JVM.
 */
class GateDecisionEngine {

    fun decide(
        pkg: String,
        nowMinutes: Int,
        distractingApps: Set<String>,
        allowedBlocksByApp: Map<String, List<TimeBlock>>,
    ): GateDecision {
        if (pkg !in distractingApps) return GateDecision.ALLOW
        val allowedBlocks = allowedBlocksByApp[pkg].orEmpty()
        val insideAllowed = allowedBlocks.any { it.contains(nowMinutes) }
        return if (insideAllowed) GateDecision.ALLOW else GateDecision.SOFT_BLOCK
    }
}
