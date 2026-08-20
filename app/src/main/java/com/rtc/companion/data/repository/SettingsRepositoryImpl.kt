package com.rtc.companion.data.repository

import com.rtc.companion.data.local.dao.SettingsDao
import com.rtc.companion.data.local.entity.SettingsEntity
import com.rtc.companion.data.toDomain
import com.rtc.companion.data.toEntity
import com.rtc.companion.domain.model.Settings
import com.rtc.companion.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dao: SettingsDao,
) : SettingsRepository {

    override fun observe(): Flow<Settings> =
        dao.observe().map { (it ?: SettingsEntity()).toDomain() }

    override suspend fun get(): Settings = (dao.get() ?: SettingsEntity()).toDomain()

    override suspend fun update(transform: (Settings) -> Settings) {
        val current = get()
        val updated = transform(current)
        dao.upsert(updated.toEntity())
    }

    override suspend fun caregiverPinHash(): String? = get().caregiverPinHash
}
