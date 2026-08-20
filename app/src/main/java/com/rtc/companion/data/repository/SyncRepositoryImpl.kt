package com.rtc.companion.data.repository

import com.rtc.companion.data.local.dao.AppRuleDao
import com.rtc.companion.data.local.dao.DistractingAppDao
import com.rtc.companion.data.local.dao.ScheduleDao
import com.rtc.companion.data.local.dao.SocialScriptDao
import com.rtc.companion.data.local.dao.TimeBlockDao
import com.rtc.companion.data.remote.SyncBlock
import com.rtc.companion.data.remote.SyncDistractingApp
import com.rtc.companion.data.remote.SyncSchedule
import com.rtc.companion.data.remote.SyncSnapshot
import com.rtc.companion.domain.repository.SettingsRepository
import com.rtc.companion.domain.repository.SyncRepository
import com.rtc.companion.domain.repository.SyncResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Optional cloud sync (Requirement 12). The Room store is always authoritative:
 * - sync only runs when enabled in settings (Property 14 gating);
 * - a failed sync never mutates local data and surfaces a status message (12.4).
 *
 * The actual network client is abstracted behind [uploader]; a default no-network stub is
 * provided so the app builds and runs offline.
 */
@Singleton
class SyncRepositoryImpl @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val scheduleDao: ScheduleDao,
    private val timeBlockDao: TimeBlockDao,
    private val distractingAppDao: DistractingAppDao,
    private val appRuleDao: AppRuleDao,
    private val socialScriptDao: SocialScriptDao,
    private val uploader: SnapshotUploader,
) : SyncRepository {

    private val status = MutableStateFlow<String?>(null)

    override fun observeStatus(): Flow<String?> = status.asStateFlow()

    override suspend fun sync(): SyncResult {
        if (!settingsRepository.get().cloudSyncEnabled) {
            // Gating: no attempt when disabled (Requirement 12.3).
            val msg = "Cloud sync is off"
            status.value = msg
            return SyncResult.Failure(msg)
        }

        val snapshot = buildSnapshot()
        return runCatching { uploader.upload(snapshot) }
            .fold(
                onSuccess = {
                    status.value = "Last synced just now"
                    SyncResult.Success
                },
                onFailure = { e ->
                    // Local data is untouched; surface the error (Requirement 12.4).
                    val msg = "Sync failed: ${e.message ?: "unknown error"}"
                    status.value = msg
                    SyncResult.Failure(msg)
                },
            )
    }

    private suspend fun buildSnapshot(): SyncSnapshot {
        val active = scheduleDao.getActive()
        val syncSchedules = if (active != null) {
            val blocks = timeBlockDao.forSchedule(active.id).map {
                SyncBlock(it.title, it.startMinutes, it.endMinutes, it.position)
            }
            listOf(SyncSchedule(active.name, active.isActive, blocks))
        } else {
            emptyList()
        }
        val distracting = distractingAppDao.getAll().map { SyncDistractingApp(it.packageName, it.label) }
        return SyncSnapshot(
            schedules = syncSchedules,
            distractingApps = distracting,
        )
    }
}

/** Abstraction over the network upload; replaceable with a Retrofit-backed implementation. */
interface SnapshotUploader {
    suspend fun upload(snapshot: SyncSnapshot)
}

/**
 * Default uploader used when no backend is configured. It fails cleanly so the app remains
 * fully functional offline and the failure path (12.4) is exercised rather than crashing.
 */
@Singleton
class NoBackendUploader @Inject constructor() : SnapshotUploader {
    override suspend fun upload(snapshot: SyncSnapshot) {
        throw IllegalStateException("No cloud backend configured")
    }
}
