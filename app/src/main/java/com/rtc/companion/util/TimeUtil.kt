package com.rtc.companion.util

import java.util.Calendar

/** Helpers for working with minutes-from-midnight time values. */
object TimeUtil {

    /** The current wall-clock time expressed as minutes from midnight (0..1439). */
    fun nowMinutes(now: Calendar = Calendar.getInstance()): Int =
        now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

    /** Formats minutes-from-midnight as "H:MM" in 24-hour form, e.g. 485 -> "8:05". */
    fun format(minutes: Int): String {
        val m = ((minutes % 1440) + 1440) % 1440
        val h = m / 60
        val min = m % 60
        return "%d:%02d".format(h, min)
    }

    fun range(startMinutes: Int, endMinutes: Int): String =
        "${format(startMinutes)} – ${format(endMinutes)}"
}
