package com.rtc.companion.di

import com.rtc.companion.data.repository.NoBackendUploader
import com.rtc.companion.data.repository.SnapshotUploader
import com.rtc.companion.data.repository.SyncRepositoryImpl
import com.rtc.companion.domain.repository.SyncRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {

    @Binds
    @Singleton
    abstract fun bindSyncRepository(impl: SyncRepositoryImpl): SyncRepository

    /**
     * Default uploader has no backend so the app runs fully offline. Replace this binding
     * with a Retrofit-backed uploader to enable real cloud sync.
     */
    @Binds
    @Singleton
    abstract fun bindSnapshotUploader(impl: NoBackendUploader): SnapshotUploader
}
