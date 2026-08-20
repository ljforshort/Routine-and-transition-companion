package com.rtc.companion.domain.usecase

import com.rtc.companion.domain.model.TimeBlock

/**
 * Detects overlapping time blocks.
 *
 * Property 4 (Overlap conflict detection): two half-open intervals [startA, endA) and
 * [startB, endB) overlap iff startA < endB && startB < endA.
 */
class ScheduleConflictDetector {

    fun overlaps(a: TimeBlock, b: TimeBlock): Boolean =
        a.startMinutes < b.endMinutes && b.startMinutes < a.endMinutes

    /** Blocks in [existing] that conflict with [candidate], excluding the candidate itself. */
    fun conflicts(candidate: TimeBlock, existing: List<TimeBlock>): List<TimeBlock> =
        existing.filter { it.id != candidate.id && overlaps(candidate, it) }
}

/**
 * Resolves which block is "now".
 *
 * Property 10 (Current block resolution): marks as current exactly the block whose
 * half-open interval contains the time, or none when the time falls in a gap.
 */
class CurrentBlockResolver {

    fun current(nowMinutes: Int, blocks: List<TimeBlock>): TimeBlock? =
        blocks.firstOrNull { it.contains(nowMinutes) }
}

/**
 * Reorders blocks.
 *
 * Property 6 (Reorder preserves the block set): applying a permutation of block ids yields
 * a list containing exactly the same set of blocks, in the requested order, with updated
 * [TimeBlock.position].
 */
object ScheduleReorder {

    fun reorder(blocks: List<TimeBlock>, orderedIds: List<Long>): List<TimeBlock> {
        require(orderedIds.toSet() == blocks.map { it.id }.toSet()) {
            "orderedIds must be a permutation of the existing block ids"
        }
        val byId = blocks.associateBy { it.id }
        return orderedIds.mapIndexed { index, id ->
            byId.getValue(id).copy(position = index)
        }
    }
}
