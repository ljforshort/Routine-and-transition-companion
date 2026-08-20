package com.rtc.companion.domain.repository

import com.rtc.companion.domain.model.AppRule
import com.rtc.companion.domain.model.DistractingApp
import com.rtc.companion.domain.model.InstalledApp
import com.rtc.companion.domain.model.Schedule
import com.rtc.companion.domain.model.Settings
import com.rtc.companion.domain.model.SocialScript
import com.rtc.companion.domain.model.TimeBlock
import kotlinx.coroutines.flow.Flow

interface ScheduleRepository {
    fun observeActiveSchedule(): Flow<Schedule?>
    fun observeSchedules(): Flow<List<Schedule>>
    fun observeBlocks(scheduleId: Long): Flow<List<TimeBlock>>
    suspend fun getActiveScheduleWithBlocks(): Pair<Schedule, List<TimeBlock>>?
    suspend fun blocksForActiveSchedule(): List<TimeBlock>
    suspend fun upsertSchedule(schedule: Schedule): Long
    suspend fun setActive(scheduleId: Long)
    suspend fun deleteSchedule(schedule: Schedule)
    /** Persists a block; returns its id. */
    suspend fun upsertBlock(block: TimeBlock): Long
    suspend fun deleteBlock(block: TimeBlock)
    /** Applies an ordering, updating the persisted `position` of each block. */
    suspend fun reorderBlocks(scheduleId: Long, orderedBlockIds: List<Long>)
}

interface AppRuleRepository {
    fun observeDistractingApps(): Flow<List<DistractingApp>>
    fun observeRules(): Flow<List<AppRule>>
    /** All installed, launchable applications on the device. */
    suspend fun installedApps(): List<InstalledApp>
    suspend fun markDistracting(app: DistractingApp)
    suspend fun unmarkDistracting(packageName: String)
    /** Replaces the set of allowed blocks for [packageName]. */
    suspend fun setAllowedBlocks(packageName: String, timeBlockIds: List<Long>)
    suspend fun allowedBlockIds(packageName: String): List<Long>
    /** Snapshot used by the gate engine: distracting packages and their allowed block ids. */
    suspend fun gateSnapshot(): Pair<Set<String>, Map<String, List<Long>>>
}

interface SocialScriptRepository {
    fun observeAll(): Flow<List<SocialScript>>
    suspend fun getById(id: Long): SocialScript?
    suspend fun upsert(script: SocialScript): Long
    /** Deletes a custom script; built-in scripts are ignored. */
    suspend fun deleteCustom(id: Long)
}

interface SettingsRepository {
    fun observe(): Flow<Settings>
    suspend fun get(): Settings
    suspend fun update(transform: (Settings) -> Settings)
    suspend fun caregiverPinHash(): String?
}

sealed interface SyncResult {
    data object Success : SyncResult
    data class Failure(val message: String) : SyncResult
}

interface SyncRepository {
    /** Pushes/pulls the local snapshot. Never mutates local data on failure. */
    suspend fun sync(): SyncResult
    /** Last surfaced sync status message, or null if never attempted. */
    fun observeStatus(): Flow<String?>
}
