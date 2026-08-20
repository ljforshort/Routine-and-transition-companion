package com.rtc.companion.data.remote

import kotlinx.serialization.Serializable

/**
 * Minimal transport DTO for the optional cloud backup. The remote backend and auth are
 * intentionally abstracted; the local Room store is always authoritative.
 */
@Serializable
data class SyncSnapshot(
    val schedules: List<SyncSchedule> = emptyList(),
    val distractingApps: List<SyncDistractingApp> = emptyList(),
    val appRules: List<SyncAppRule> = emptyList(),
    val socialScripts: List<SyncScript> = emptyList(),
)

@Serializable
data class SyncSchedule(
    val name: String,
    val isActive: Boolean,
    val blocks: List<SyncBlock>,
)

@Serializable
data class SyncBlock(
    val title: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val position: Int,
)

@Serializable
data class SyncDistractingApp(val packageName: String, val label: String)

@Serializable
data class SyncAppRule(val packageName: String, val timeBlockPosition: Int)

@Serializable
data class SyncScript(val title: String, val steps: List<String>, val isBuiltIn: Boolean)
