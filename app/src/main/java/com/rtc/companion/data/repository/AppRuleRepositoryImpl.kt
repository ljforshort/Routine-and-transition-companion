package com.rtc.companion.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.rtc.companion.data.local.dao.AppRuleDao
import com.rtc.companion.data.local.dao.DistractingAppDao
import com.rtc.companion.data.local.entity.AppRuleEntity
import com.rtc.companion.data.toDomain
import com.rtc.companion.data.toEntity
import com.rtc.companion.domain.model.AppRule
import com.rtc.companion.domain.model.DistractingApp
import com.rtc.companion.domain.model.InstalledApp
import com.rtc.companion.domain.repository.AppRuleRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppRuleRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val distractingAppDao: DistractingAppDao,
    private val appRuleDao: AppRuleDao,
) : AppRuleRepository {

    override fun observeDistractingApps(): Flow<List<DistractingApp>> =
        distractingAppDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeRules(): Flow<List<AppRule>> =
        appRuleDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun installedApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        // Packages that present a launcher icon — the apps a user can actually open.
        val launchable = pm.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()

        launchable
            .filter { it != context.packageName } // never gate ourselves
            .mapNotNull { pkg ->
                runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    InstalledApp(
                        packageName = pkg,
                        label = pm.getApplicationLabel(info).toString(),
                        isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    )
                }.getOrNull()
            }
            .sortedBy { it.label.lowercase() }
    }

    override suspend fun markDistracting(app: DistractingApp) =
        distractingAppDao.upsert(app.toEntity())

    override suspend fun unmarkDistracting(packageName: String) {
        // Cascade delete removes associated rules automatically.
        distractingAppDao.deleteByPackage(packageName)
    }

    override suspend fun setAllowedBlocks(packageName: String, timeBlockIds: List<Long>) {
        appRuleDao.clearFor(packageName)
        timeBlockIds.distinct().forEach { blockId ->
            appRuleDao.upsert(AppRuleEntity(packageName, blockId))
        }
    }

    override suspend fun allowedBlockIds(packageName: String): List<Long> =
        appRuleDao.allowedBlockIds(packageName)

    override suspend fun gateSnapshot(): Pair<Set<String>, Map<String, List<Long>>> {
        val distracting = distractingAppDao.packageNames().toSet()
        val rules = appRuleDao.getAll()
        val byApp = rules.groupBy({ it.packageName }, { it.timeBlockId })
        return distracting to byApp
    }
}
