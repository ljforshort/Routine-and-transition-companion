package com.rtc.companion.data.repository

import com.rtc.companion.data.local.dao.ScheduleDao
import com.rtc.companion.data.local.dao.TimeBlockDao
import com.rtc.companion.data.toDomain
import com.rtc.companion.data.toEntity
import com.rtc.companion.domain.model.Schedule
import com.rtc.companion.domain.model.TimeBlock
import com.rtc.companion.domain.repository.ScheduleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScheduleRepositoryImpl @Inject constructor(
    private val scheduleDao: ScheduleDao,
    private val timeBlockDao: TimeBlockDao,
) : ScheduleRepository {

    override fun observeActiveSchedule(): Flow<Schedule?> =
        scheduleDao.observeActive().map { it?.toDomain() }

    override fun observeSchedules(): Flow<List<Schedule>> =
        scheduleDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeBlocks(scheduleId: Long): Flow<List<TimeBlock>> =
        timeBlockDao.observeForSchedule(scheduleId).map { list -> list.map { it.toDomain() } }

    override suspend fun getActiveScheduleWithBlocks(): Pair<Schedule, List<TimeBlock>>? {
        val schedule = scheduleDao.getActive()?.toDomain() ?: return null
        val blocks = timeBlockDao.forSchedule(schedule.id).map { it.toDomain() }
        return schedule to blocks
    }

    override suspend fun blocksForActiveSchedule(): List<TimeBlock> {
        val schedule = scheduleDao.getActive() ?: return emptyList()
        return timeBlockDao.forSchedule(schedule.id).map { it.toDomain() }
    }

    override suspend fun upsertSchedule(schedule: Schedule): Long =
        scheduleDao.upsert(schedule.toEntity())

    override suspend fun setActive(scheduleId: Long) {
        scheduleDao.clearActive()
        scheduleDao.setActive(scheduleId)
    }

    override suspend fun deleteSchedule(schedule: Schedule) =
        scheduleDao.delete(schedule.toEntity())

    override suspend fun upsertBlock(block: TimeBlock): Long =
        timeBlockDao.upsert(block.toEntity())

    override suspend fun deleteBlock(block: TimeBlock) =
        timeBlockDao.delete(block.toEntity())

    override suspend fun reorderBlocks(scheduleId: Long, orderedBlockIds: List<Long>) {
        // Persist the new position of each block while preserving the block set.
        orderedBlockIds.forEachIndexed { index, blockId ->
            val existing = timeBlockDao.byId(blockId) ?: return@forEachIndexed
            if (existing.scheduleId == scheduleId && existing.position != index) {
                timeBlockDao.upsert(existing.copy(position = index))
            }
        }
    }
}
