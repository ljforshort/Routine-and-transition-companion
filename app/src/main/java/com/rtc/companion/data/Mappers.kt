package com.rtc.companion.data

import com.rtc.companion.data.local.entity.AppRuleEntity
import com.rtc.companion.data.local.entity.DistractingAppEntity
import com.rtc.companion.data.local.entity.ScheduleEntity
import com.rtc.companion.data.local.entity.SettingsEntity
import com.rtc.companion.data.local.entity.SocialScriptEntity
import com.rtc.companion.data.local.entity.TimeBlockEntity
import com.rtc.companion.domain.model.AppRule
import com.rtc.companion.domain.model.DistractingApp
import com.rtc.companion.domain.model.Schedule
import com.rtc.companion.domain.model.Settings
import com.rtc.companion.domain.model.SocialScript
import com.rtc.companion.domain.model.TimeBlock

/** Bidirectional mappers between Room entities and framework-free domain models. */

fun ScheduleEntity.toDomain() = Schedule(id, name, isActive)
fun Schedule.toEntity() = ScheduleEntity(id, name, isActive)

fun TimeBlockEntity.toDomain() = TimeBlock(id, scheduleId, title, startMinutes, endMinutes, position)
fun TimeBlock.toEntity() = TimeBlockEntity(id, scheduleId, title, startMinutes, endMinutes, position)

fun DistractingAppEntity.toDomain() = DistractingApp(packageName, label)
fun DistractingApp.toEntity() = DistractingAppEntity(packageName, label)

fun AppRuleEntity.toDomain() = AppRule(packageName, timeBlockId)
fun AppRule.toEntity() = AppRuleEntity(packageName, timeBlockId)

fun SocialScriptEntity.toDomain() = SocialScript(id, title, steps, isBuiltIn)
fun SocialScript.toEntity() = SocialScriptEntity(id, title, steps, isBuiltIn)

fun SettingsEntity.toDomain() = Settings(
    caregiverPinHash = caregiverPinHash,
    softBlockDelaySeconds = softBlockDelaySeconds,
    transitionLeadTimeMinutes = transitionLeadTimeMinutes,
    ttsEnabled = ttsEnabled,
    ttsMuted = ttsMuted,
    cloudSyncEnabled = cloudSyncEnabled,
    setupComplete = setupComplete,
)

fun Settings.toEntity() = SettingsEntity(
    id = 0,
    caregiverPinHash = caregiverPinHash,
    softBlockDelaySeconds = softBlockDelaySeconds,
    transitionLeadTimeMinutes = transitionLeadTimeMinutes,
    ttsEnabled = ttsEnabled,
    ttsMuted = ttsMuted,
    cloudSyncEnabled = cloudSyncEnabled,
    setupComplete = setupComplete,
)
