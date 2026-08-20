package com.rtc.companion.data.local

import androidx.room.TypeConverter

/**
 * Room type converters. Social script steps are stored as a single string using a
 * newline-free unit separator so that step text may contain any printable character.
 */
class Converters {

    @TypeConverter
    fun fromStepList(steps: List<String>?): String =
        steps?.joinToString(SEPARATOR) ?: ""

    @TypeConverter
    fun toStepList(raw: String?): List<String> =
        if (raw.isNullOrEmpty()) emptyList() else raw.split(SEPARATOR)

    private companion object {
        // ASCII Unit Separator (0x1F) — never appears in normal text input.
        const val SEPARATOR = "\u001F"
    }
}
