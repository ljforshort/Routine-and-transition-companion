package com.rtc.companion.di

import com.rtc.companion.data.repository.AppRuleRepositoryImpl
import com.rtc.companion.data.repository.ScheduleRepositoryImpl
import com.rtc.companion.data.repository.SettingsRepositoryImpl
import com.rtc.companion.data.repository.SocialScriptRepositoryImpl
import com.rtc.companion.domain.repository.AppRuleRepository
import com.rtc.companion.domain.repository.ScheduleRepository
import com.rtc.companion.domain.repository.SettingsRepository
import com.rtc.companion.domain.repository.SocialScriptRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindScheduleRepository(impl: ScheduleRepositoryImpl): ScheduleRepository

    @Binds
    @Singleton
    abstract fun bindAppRuleRepository(impl: AppRuleRepositoryImpl): AppRuleRepository

    @Binds
    @Singleton
    abstract fun bindSocialScriptRepository(impl: SocialScriptRepositoryImpl): SocialScriptRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
}
