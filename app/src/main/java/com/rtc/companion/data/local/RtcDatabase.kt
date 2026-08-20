package com.rtc.companion.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.rtc.companion.data.local.dao.AppRuleDao
import com.rtc.companion.data.local.dao.DistractingAppDao
import com.rtc.companion.data.local.dao.ScheduleDao
import com.rtc.companion.data.local.dao.SettingsDao
import com.rtc.companion.data.local.dao.SocialScriptDao
import com.rtc.companion.data.local.dao.TimeBlockDao
import com.rtc.companion.data.local.entity.AppRuleEntity
import com.rtc.companion.data.local.entity.DistractingAppEntity
import com.rtc.companion.data.local.entity.ScheduleEntity
import com.rtc.companion.data.local.entity.SettingsEntity
import com.rtc.companion.data.local.entity.SocialScriptEntity
import com.rtc.companion.data.local.entity.TimeBlockEntity

@Database(
    entities = [
        ScheduleEntity::class,
        TimeBlockEntity::class,
        DistractingAppEntity::class,
        AppRuleEntity::class,
        SocialScriptEntity::class,
        SettingsEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class RtcDatabase : RoomDatabase() {
    abstract fun scheduleDao(): ScheduleDao
    abstract fun timeBlockDao(): TimeBlockDao
    abstract fun distractingAppDao(): DistractingAppDao
    abstract fun appRuleDao(): AppRuleDao
    abstract fun socialScriptDao(): SocialScriptDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        const val NAME = "rtc_companion.db"
    }
}
