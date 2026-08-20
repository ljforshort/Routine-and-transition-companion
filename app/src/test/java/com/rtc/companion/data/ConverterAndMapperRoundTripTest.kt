package com.rtc.companion.data

import com.rtc.companion.data.local.Converters
import com.rtc.companion.domain.model.Schedule
import com.rtc.companion.domain.model.SocialScript
import com.rtc.companion.domain.model.TimeBlock
import net.jqwik.api.ForAll
import net.jqwik.api.Property
import net.jqwik.api.constraints.Size

/**
 * Feature: routine-transition-companion, Property 3: Persistence round-trip.
 *
 * Exercises the two things that can lose data on the way to Room: the [Converters] used for
 * social-script steps, and the entity <-> domain mappers. (Full DAO round-trips run as
 * instrumented tests where an Android runtime is available.)
 */
class ConverterAndMapperRoundTripTest {

    private val converters = Converters()

    @Property(tries = 200)
    fun `step list survives converter round-trip`(
        @ForAll @Size(max = 10) steps: List<String>,
    ) {
        // The converter reserves the unit-separator char; exclude it from generated input.
        val safe = steps.map { it.replace("\u001F", "") }.filter { it.isNotEmpty() }
        val encoded = converters.fromStepList(safe)
        val decoded = converters.toStepList(encoded)
        assert(decoded == safe)
    }

    @Property(tries = 200)
    fun `time block maps to entity and back`(
        @ForAll title: String,
        @ForAll start: Int,
        @ForAll end: Int,
    ) {
        val block = TimeBlock(id = 3, scheduleId = 1, title = title, startMinutes = start, endMinutes = end, position = 2)
        val round = block.toEntity().toDomain()
        assert(round == block)
    }

    @Property(tries = 100)
    fun `schedule maps to entity and back`(@ForAll name: String, @ForAll active: Boolean) {
        val schedule = Schedule(id = 9, name = name, isActive = active)
        assert(schedule.toEntity().toDomain() == schedule)
    }

    @Property(tries = 100)
    fun `social script maps to entity and back`(@ForAll title: String, @ForAll builtIn: Boolean) {
        val script = SocialScript(id = 2, title = title, steps = listOf("a", "b"), isBuiltIn = builtIn)
        assert(script.toEntity().toDomain() == script)
    }
}
