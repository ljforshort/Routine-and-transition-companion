package com.rtc.companion.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.rtc.companion.data.local.entity.AppRuleEntity
import com.rtc.companion.data.local.entity.DistractingAppEntity
import com.rtc.companion.data.local.entity.ScheduleEntity
import com.rtc.companion.data.local.entity.SettingsEntity
import com.rtc.companion.data.local.entity.SocialScriptEntity
import com.rtc.companion.data.local.entity.TimeBlockEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(schedule: ScheduleEntity): Long

    @Query("SELECT * FROM schedules WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<ScheduleEntity?>

    @Query("SELECT * FROM schedules WHERE isActive = 1 LIMIT 1")
    suspend fun getActive(): ScheduleEntity?

    @Query("SELECT * FROM schedules ORDER BY name")
    fun observeAll(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE id = :id")
    suspend fun byId(id: Long): ScheduleEntity?

    @Query("UPDATE schedules SET isActive = 0")
    suspend fun clearActive()

    @Query("UPDATE schedules SET isActive = 1 WHERE id = :id")
    suspend fun setActive(id: Long)

    @Delete
    suspend fun delete(schedule: ScheduleEntity)
}

@Dao
interface TimeBlockDao {
    @Upsert
    suspend fun upsert(block: TimeBlockEntity): Long

    @Delete
    suspend fun delete(block: TimeBlockEntity)

    @Query("SELECT * FROM time_blocks WHERE scheduleId = :scheduleId ORDER BY position")
    fun observeForSchedule(scheduleId: Long): Flow<List<TimeBlockEntity>>

    @Query("SELECT * FROM time_blocks WHERE scheduleId = :scheduleId ORDER BY position")
    suspend fun forSchedule(scheduleId: Long): List<TimeBlockEntity>

    @Query("SELECT * FROM time_blocks WHERE id = :id")
    suspend fun byId(id: Long): TimeBlockEntity?
}

@Dao
interface DistractingAppDao {
    @Upsert
    suspend fun upsert(app: DistractingAppEntity)

    @Delete
    suspend fun delete(app: DistractingAppEntity)

    @Query("DELETE FROM distracting_apps WHERE packageName = :pkg")
    suspend fun deleteByPackage(pkg: String)

    @Query("SELECT * FROM distracting_apps")
    fun observeAll(): Flow<List<DistractingAppEntity>>

    @Query("SELECT * FROM distracting_apps")
    suspend fun getAll(): List<DistractingAppEntity>

    @Query("SELECT packageName FROM distracting_apps")
    suspend fun packageNames(): List<String>
}

@Dao
interface AppRuleDao {
    @Upsert
    suspend fun upsert(rule: AppRuleEntity)

    @Query("DELETE FROM app_rules WHERE packageName = :pkg")
    suspend fun clearFor(pkg: String)

    @Query("SELECT timeBlockId FROM app_rules WHERE packageName = :pkg")
    suspend fun allowedBlockIds(pkg: String): List<Long>

    @Query("SELECT * FROM app_rules")
    fun observeAll(): Flow<List<AppRuleEntity>>

    @Query("SELECT * FROM app_rules")
    suspend fun getAll(): List<AppRuleEntity>
}

@Dao
interface SocialScriptDao {
    @Upsert
    suspend fun upsert(script: SocialScriptEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(scripts: List<SocialScriptEntity>)

    @Query("DELETE FROM social_scripts WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustom(id: Long)

    @Query("SELECT * FROM social_scripts ORDER BY isBuiltIn DESC, title")
    fun observeAll(): Flow<List<SocialScriptEntity>>

    @Query("SELECT * FROM social_scripts WHERE id = :id")
    suspend fun byId(id: Long): SocialScriptEntity?

    @Query("SELECT COUNT(*) FROM social_scripts WHERE isBuiltIn = 1")
    suspend fun builtInCount(): Int
}

@Dao
interface SettingsDao {
    @Upsert
    suspend fun upsert(settings: SettingsEntity)

    @Query("SELECT * FROM settings WHERE id = 0")
    fun observe(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 0")
    suspend fun get(): SettingsEntity?
}
