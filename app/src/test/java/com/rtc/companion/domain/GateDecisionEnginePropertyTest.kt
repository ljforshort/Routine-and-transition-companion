package com.rtc.companion.domain

import com.rtc.companion.domain.model.TimeBlock
import com.rtc.companion.domain.usecase.GateDecision
import com.rtc.companion.domain.usecase.GateDecisionEngine
import net.jqwik.api.ForAll
import net.jqwik.api.Property
import net.jqwik.api.constraints.IntRange

/**
 * Feature: routine-transition-companion, Property 5: Gate decision correctness.
 * SOFT_BLOCK iff the app is distracting and now is inside none of its allowed blocks.
 */
class GateDecisionEnginePropertyTest {

    private val engine = GateDecisionEngine()

    @Property(tries = 200)
    fun `non-distracting apps are always allowed`(
        @ForAll @IntRange(min = 0, max = 1439) now: Int,
    ) {
        val decision = engine.decide(
            pkg = "com.example.safe",
            nowMinutes = now,
            distractingApps = setOf("com.example.game"),
            allowedBlocksByApp = emptyMap(),
        )
        assert(decision == GateDecision.ALLOW)
    }

    @Property(tries = 200)
    fun `distracting app with no allowed blocks is never allowed`(
        @ForAll @IntRange(min = 0, max = 1439) now: Int,
    ) {
        val decision = engine.decide(
            pkg = "com.example.game",
            nowMinutes = now,
            distractingApps = setOf("com.example.game"),
            allowedBlocksByApp = mapOf("com.example.game" to emptyList()),
        )
        assert(decision == GateDecision.SOFT_BLOCK)
    }

    @Property(tries = 300)
    fun `soft-block iff outside all allowed windows`(
        @ForAll @IntRange(min = 0, max = 1439) now: Int,
        @ForAll @IntRange(min = 0, max = 700) start: Int,
        @ForAll @IntRange(min = 1, max = 700) length: Int,
    ) {
        val pkg = "com.example.game"
        val end = (start + length).coerceAtMost(1440)
        if (end <= start) return
        val block = TimeBlock(id = 1, title = "Play", startMinutes = start, endMinutes = end)

        val decision = engine.decide(
            pkg = pkg,
            nowMinutes = now,
            distractingApps = setOf(pkg),
            allowedBlocksByApp = mapOf(pkg to listOf(block)),
        )

        val inside = now in start until end
        val expected = if (inside) GateDecision.ALLOW else GateDecision.SOFT_BLOCK
        assert(decision == expected) { "now=$now start=$start end=$end -> $decision, expected $expected" }
    }
}
