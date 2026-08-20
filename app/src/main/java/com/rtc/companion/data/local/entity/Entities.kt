package com.rtc.companion.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A named collection of [TimeBlockEntity]s. Exactly one schedule is active at a time. */
@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isActive: Boolean = false,
)

/**
 * A single scheduled activity within a schedule.
 * Times are stored as minutes-from-midnight for simple, timezone-free comparison.
 */
@Entity(
    tableName = "time_blocks",
    foreignKeys = [
        ForeignKey(
            entity = ScheduleEntity::class,
            parentColumns = ["id"],
            childColumns = ["scheduleId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("scheduleId")],
)
data class TimeBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scheduleId: Long,
    val title: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val position: Int,
)

/** An installed application the caregiver has marked as distracting. */
@Entity(tableName = "distracting_apps")
data class DistractingAppEntity(
    @PrimaryKey val packageName: String,
    val label: String,
)

/**
 * Many-to-many join expressing "this distracting app is allowed in this time block".
 * An app with no rows here is allowed in no block.
 */
@Entity(
    tableName = "app_rules",
    primaryKeys = ["packageName", "timeBlockId"],
    foreignKeys = [
        ForeignKey(
            entity = DistractingAppEntity::class,
            parentColumns = ["packageName"],
            childColumns = ["packageName"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TimeBlockEntity::class,
            parentColumns = ["id"],
            childColumns = ["timeBlockId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("timeBlockId")],
)
data class AppRuleEntity(
    val packageName: String,
    val timeBlockId: Long,
)

/** A step-by-step social script. Built-in scripts are not deletable via the caregiver UI. */
@Entity(tableName = "social_scripts")
data class SocialScriptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val steps: List<String>,
    val isBuiltIn: Boolean = false,
)

/** Single-row application settings. */
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 0,
    val caregiverPinHash: String? = null,
    val softBlockDelaySeconds: Int = 15,
    val transitionLeadTimeMinutes: Int = 5,
    val ttsEnabled: Boolean = true,
    val ttsMuted: Boolean = false,
    val cloudSyncEnabled: Boolean = false,
    val setupComplete: Boolean = false,
)
