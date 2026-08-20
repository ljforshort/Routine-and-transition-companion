package com.rtc.companion.domain.model

/**
 * Framework-free domain models. These are the types the domain logic and ViewModels
 * operate on; the data layer maps them to and from Room entities.
 */

data class Schedule(
    val id: Long = 0,
    val name: String,
    val isActive: Boolean = false,
)

data class TimeBlock(
    val id: Long = 0,
    val scheduleId: Long = 0,
    val title: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val position: Int = 0,
) {
    /** True when [nowMinutes] falls in the half-open interval [startMinutes, endMinutes). */
    fun contains(nowMinutes: Int): Boolean =
        nowMinutes >= startMinutes && nowMinutes < endMinutes
}

data class DistractingApp(
    val packageName: String,
    val label: String,
)

data class AppRule(
    val packageName: String,
    val timeBlockId: Long,
)

data class SocialScript(
    val id: Long = 0,
    val title: String,
    val steps: List<String>,
    val isBuiltIn: Boolean = false,
)

data class Settings(
    val caregiverPinHash: String? = null,
    val softBlockDelaySeconds: Int = 15,
    val transitionLeadTimeMinutes: Int = 5,
    val ttsEnabled: Boolean = true,
    val ttsMuted: Boolean = false,
    val cloudSyncEnabled: Boolean = false,
    val setupComplete: Boolean = false,
)

/** An installed application on the device (used for the caregiver categorization list). */
data class InstalledApp(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
)
