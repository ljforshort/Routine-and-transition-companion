package com.rtc.companion.data.repository

import com.rtc.companion.data.local.dao.SocialScriptDao
import com.rtc.companion.data.toDomain
import com.rtc.companion.data.toEntity
import com.rtc.companion.domain.model.SocialScript
import com.rtc.companion.domain.repository.SocialScriptRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SocialScriptRepositoryImpl @Inject constructor(
    private val dao: SocialScriptDao,
) : SocialScriptRepository {

    override fun observeAll(): Flow<List<SocialScript>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: Long): SocialScript? = dao.byId(id)?.toDomain()

    override suspend fun upsert(script: SocialScript): Long = dao.upsert(script.toEntity())

    override suspend fun deleteCustom(id: Long) = dao.deleteCustom(id)
}
