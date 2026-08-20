package com.rtc.companion.domain.usecase

import com.rtc.companion.domain.model.TimeBlock

data class TransitionWarning(val nextTitle: String, val remainingMinutes: Int, val blockId: Long)

/**
 * Determines whether a transition warning is due.
 *
 * Property 7 (Transition warning issuance): a warning is due iff there exists a
 * not-yet-warned upcoming block whose start is within the lead time; when due, the warning
 * references that block's title and remaining minutes; at most one warning per transition.
 */
class TransitionWarningEvaluator {

    fun due(
        nowMinutes: Int,
        leadTimeMinutes: Int,
        blocks: List<TimeBlock>,
        alreadyIssuedBlockIds: Set<Long>,
    ): TransitionWarning? {
        val next = blocks
            .filter { it.startMinutes > nowMinutes && it.id !in alreadyIssuedBlockIds }
            .minByOrNull { it.startMinutes }
            ?: return null
        val remaining = next.startMinutes - nowMinutes
        return if (remaining in 1..leadTimeMinutes) {
            TransitionWarning(next.title, remaining, next.id)
        } else {
            null
        }
    }
}
