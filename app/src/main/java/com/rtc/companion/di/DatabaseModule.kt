package com.rtc.companion.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.rtc.companion.data.local.RtcDatabase
import com.rtc.companion.data.local.dao.AppRuleDao
import com.rtc.companion.data.local.dao.DistractingAppDao
import com.rtc.companion.data.local.dao.ScheduleDao
import com.rtc.companion.data.local.dao.SettingsDao
import com.rtc.companion.data.local.dao.SocialScriptDao
import com.rtc.companion.data.local.dao.TimeBlockDao
import com.rtc.companion.data.local.entity.SettingsEntity
import com.rtc.companion.data.local.seed.BuiltInScripts
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Provider
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AppCoroutineScope

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    @AppCoroutineScope
    fun provideAppScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        databaseProvider: Provider<RtcDatabase>,
        @AppCoroutineScope scope: CoroutineScope,
    ): RtcDatabase {
        return Room.databaseBuilder(context, RtcDatabase::class.java, RtcDatabase.NAME)
            // Destructive migration is a documented last resort; real migrations are
            // added here as the schema version increases.
            .fallbackToDestructiveMigration()
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    // Seed built-in scripts and the single settings row on first creation.
                    scope.launch {
                        val database = databaseProvider.get()
                        database.socialScriptDao().insertAll(BuiltInScripts.all)
                        if (database.settingsDao().get() == null) {
                            database.settingsDao().upsert(SettingsEntity())
                        }
                    }
                }
            })
            .build()
    }

    @Provides fun provideScheduleDao(db: RtcDatabase): ScheduleDao = db.scheduleDao()
    @Provides fun provideTimeBlockDao(db: RtcDatabase): TimeBlockDao = db.timeBlockDao()
    @Provides fun provideDistractingAppDao(db: RtcDatabase): DistractingAppDao = db.distractingAppDao()
    @Provides fun provideAppRuleDao(db: RtcDatabase): AppRuleDao = db.appRuleDao()
    @Provides fun provideSocialScriptDao(db: RtcDatabase): SocialScriptDao = db.socialScriptDao()
    @Provides fun provideSettingsDao(db: RtcDatabase): SettingsDao = db.settingsDao()
}
