package com.rtc.companion.domain

import com.rtc.companion.domain.model.TimeBlock
import com.rtc.companion.domain.usecase.CurrentBlockResolver
import com.rtc.companion.domain.usecase.OutputMode
import com.rtc.companion.domain.usecase.PermissionEvaluator
import com.rtc.companion.domain.usecase.PermissionState
import com.rtc.companion.domain.usecase.DetectionSource
import com.rtc.companion.domain.usecase.Feature
import com.rtc.companion.domain.usecase.PinHash
import com.rtc.companion.domain.usecase.PinVerifier
import com.rtc.companion.domain.usecase.Role
import com.rtc.companion.domain.usecase.RoleGuard
import com.rtc.companion.domain.usecase.ScheduleConflictDetector
import com.rtc.companion.domain.usecase.ScheduleReorder
import com.rtc.companion.domain.usecase.SoftBlockState
import com.rtc.companion.domain.usecase.TransitionWarningEvaluator
import com.rtc.companion.domain.usecase.TtsController
import com.rtc.companion.domain.usecase.TtsSettings
import net.jqwik.api.Arbitraries
import net.jqwik.api.Arbitrary
import net.jqwik.api.ForAll
import net.jqwik.api.Property
import net.jqwik.api.Provide
import net.jqwik.api.constraints.IntRange
import net.jqwik.api.constraints.NotEmpty

/** Feature: routine-transition-companion, Property 4: Overlap conflict detection. */
class ScheduleConflictDetectorPropertyTest {
    private val detector = ScheduleConflictDetector()

    @Property(tries = 300)
    fun `conflict iff half-open intervals intersect`(
        @ForAll @IntRange(min = 0, max = 1000) aStart: Int,
        @ForAll @IntRange(min = 1, max = 400) aLen: Int,
        @ForAll @IntRange(min = 0, max = 1000) bStart: Int,
        @ForAll @IntRange(min = 1, max = 400) bLen: Int,
    ) {
        val a = TimeBlock(id = 1, title = "A", startMinutes = aStart, endMinutes = aStart + aLen)
        val b = TimeBlock(id = 2, title = "B", startMinutes = bStart, endMinutes = bStart + bLen)
        val expected = a.startMinutes < b.endMinutes && b.startMinutes < a.endMinutes
        assert(detector.conflicts(a, listOf(b)).isNotEmpty() == expected)
    }

    @Property(tries = 100)
    fun `a block never conflicts with itself`(
        @ForAll @IntRange(min = 0, max = 1000) start: Int,
        @ForAll @IntRange(min = 1, max = 400) len: Int,
    ) {
        val a = TimeBlock(id = 7, title = "A", startMinutes = start, endMinutes = start + len)
        assert(detector.conflicts(a, listOf(a)).isEmpty())
    }
}

/** Feature: routine-transition-companion, Property 10: Current block resolution. */
class CurrentBlockResolverPropertyTest {
    private val resolver = CurrentBlockResolver()

    @Property(tries = 300)
    fun `resolves the containing block or none`(
        @ForAll @IntRange(min = 0, max = 1439) now: Int,
    ) {
        val blocks = listOf(
            TimeBlock(id = 1, title = "Morning", startMinutes = 480, endMinutes = 600),
            TimeBlock(id = 2, title = "Lunch", startMinutes = 720, endMinutes = 780),
        )
        val current = resolver.current(now, blocks)
        val expected = blocks.firstOrNull { now >= it.startMinutes && now < it.endMinutes }
        assert(current == expected)
    }
}

/** Feature: routine-transition-companion, Property 6: Reorder preserves the block set. */
class ScheduleReorderPropertyTest {
    @Property(tries = 200)
    fun `reorder preserves the set and applies order`(@ForAll("permutations") ids: List<Long>) {
        val blocks = ids.map { TimeBlock(id = it, title = "B$it", startMinutes = 0, endMinutes = 1) }
        val shuffled = ids.shuffled()
        val result = ScheduleReorder.reorder(blocks, shuffled)
        assert(result.map { it.id } == shuffled)
        assert(result.map { it.id }.toSet() == blocks.map { it.id }.toSet())
        result.forEachIndexed { index, block -> assert(block.position == index) }
    }

    @Provide
    fun permutations(): Arbitrary<List<Long>> =
        Arbitraries.longs().between(1, 50).list().ofMinSize(1).ofMaxSize(8).uniqueElements()
}

/** Feature: routine-transition-companion, Property 7: Transition warning issuance. */
class TransitionWarningEvaluatorPropertyTest {
    private val evaluator = TransitionWarningEvaluator()

    @Property(tries = 300)
    fun `warns iff a not-yet-warned block starts within lead time`(
        @ForAll @IntRange(min = 0, max = 1400) now: Int,
        @ForAll @IntRange(min = 1, max = 30) lead: Int,
        @ForAll @IntRange(min = 0, max = 60) offset: Int,
    ) {
        val start = (now + offset).coerceAtMost(1439)
        val block = TimeBlock(id = 1, title = "Next", startMinutes = start, endMinutes = start + 30)
        val warning = evaluator.due(now, lead, listOf(block), emptySet())

        val remaining = start - now
        if (remaining in 1..lead) {
            assert(warning != null)
            assert(warning!!.nextTitle == "Next")
            assert(warning.remainingMinutes == remaining)
        } else {
            assert(warning == null)
        }
    }

    @Property(tries = 100)
    fun `already-issued blocks are not warned again`(
        @ForAll @IntRange(min = 0, max = 1400) now: Int,
    ) {
        val block = TimeBlock(id = 5, title = "Next", startMinutes = now + 3, endMinutes = now + 30)
        val warning = evaluator.due(now, 10, listOf(block), setOf(5L))
        assert(warning == null)
    }
}

/** Feature: routine-transition-companion, Properties 1 & 2: PIN access and role gating. */
class RolePropertyTest {
    private val verifier = PinVerifier()

    // Fewer tries than other properties: PBKDF2 is deliberately slow, so each try costs
    // three key derivations.
    @Property(tries = 15)
    fun `caregiver access granted iff pin matches`(
        @ForAll @NotEmpty pin: String,
        @ForAll @NotEmpty other: String,
    ) {
        val stored = PinHash.hash(pin)
        val guard = RoleGuard(Role.USER)

        val correct = verifier.verify(pin, stored)
        assert(correct)
        guard.enterCaregiver(correct)
        assert(guard.role == Role.CAREGIVER)
        assert(guard.canEditSchedulesAndRules())

        val guard2 = RoleGuard(Role.USER)
        val wrong = verifier.verify(other, stored)
        guard2.enterCaregiver(wrong)
        if (other != pin) {
            assert(!wrong)
            assert(guard2.role == Role.USER)
            assert(!guard2.canEditSchedulesAndRules())
        }
    }

    @org.junit.jupiter.api.Test
    fun `empty or malformed input is rejected without throwing`() {
        val stored = PinHash.hash("1234")
        // Empty PIN must be denied, not crash (JDK PBKDF2 rejects empty passwords).
        assert(!verifier.verify("", stored))
        // A wrong PIN of the same length is denied.
        assert(!verifier.verify("4321", stored))
        // Missing or malformed stored hashes are denied.
        assert(!verifier.verify("1234", null))
        assert(!verifier.verify("1234", "not-a-valid-hash"))
        // The correct PIN still succeeds.
        assert(verifier.verify("1234", stored))
    }

    @org.junit.jupiter.api.Test
    fun `same pin produces different hashes due to random salt`() {
        assert(PinHash.hash("1234") != PinHash.hash("1234"))
    }

    @Property(tries = 50)
    fun `user mode blocks editing`(@ForAll dummy: Int) {
        val guard = RoleGuard(Role.USER)
        assert(!guard.canEditSchedulesAndRules())
        guard.enterCaregiver(true)
        assert(guard.canEditSchedulesAndRules())
        guard.exitCaregiver()
        assert(!guard.canEditSchedulesAndRules())
    }
}

/** Feature: routine-transition-companion, Properties 12 & 13: detection source & features. */
class PermissionEvaluatorPropertyTest {
    @Property(tries = 200)
    fun `feature availability follows required permissions`(
        @ForAll usage: Boolean,
        @ForAll accessibility: Boolean,
        @ForAll overlay: Boolean,
        @ForAll notifications: Boolean,
    ) {
        val state = PermissionState(usage, accessibility, overlay, notifications)
        val features = PermissionEvaluator.availableFeatures(state)
        val detection = usage || accessibility
        assert((Feature.DETECTION in features) == detection)
        assert((Feature.SOFT_BLOCK in features) == (overlay && detection))
        assert((Feature.TRANSITION_WARNINGS in features) == notifications)
    }

    @Property(tries = 200)
    fun `detection source falls back accessibility then usage then none`(
        @ForAll usage: Boolean,
        @ForAll accessibility: Boolean,
        @ForAll overlay: Boolean,
        @ForAll notifications: Boolean,
    ) {
        val state = PermissionState(usage, accessibility, overlay, notifications)
        val expected = when {
            accessibility -> DetectionSource.ACCESSIBILITY
            usage -> DetectionSource.USAGE_STATS
            else -> DetectionSource.NONE
        }
        assert(PermissionEvaluator.resolveSource(state) == expected)
    }
}

/** Feature: routine-transition-companion, Properties 8 & 9: TTS gating and fallback. */
class TtsControllerPropertyTest {
    private val controller = TtsController()

    @Property(tries = 100)
    fun `speech iff enabled and not muted and engine available`(
        @ForAll enabled: Boolean,
        @ForAll muted: Boolean,
        @ForAll available: Boolean,
    ) {
        val mode = controller.outputMode(TtsSettings(enabled, muted, available))
        val expectSpeech = available && enabled && !muted
        assert((mode == OutputMode.VISUAL_AND_SPEECH) == expectSpeech)
        if (!available) assert(mode == OutputMode.VISUAL_ONLY)
    }
}

/** Feature: routine-transition-companion, Property 11: Soft-block continue delay. */
class SoftBlockStatePropertyTest {
    @Property(tries = 200)
    fun `continue enabled iff elapsed at least delay`(
        @ForAll @IntRange(min = 0, max = 120) delay: Int,
        @ForAll @IntRange(min = 0, max = 240) elapsed: Int,
    ) {
        val state = SoftBlockState(delaySeconds = delay, elapsedSeconds = elapsed)
        assert(state.continueEnabled == (elapsed >= delay))
        assert(state.remainingSeconds == (delay - elapsed).coerceAtLeast(0))
    }
}
