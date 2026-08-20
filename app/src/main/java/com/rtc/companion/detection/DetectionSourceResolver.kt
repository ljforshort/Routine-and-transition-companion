package com.rtc.companion.detection

import com.rtc.companion.domain.usecase.DetectionSource
import com.rtc.companion.domain.usecase.PermissionEvaluator
import com.rtc.companion.permission.PermissionManager
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Android-facing wrapper that reads live permission state and delegates to the pure
 * [PermissionEvaluator.resolveSource] (Requirement 5.4, Property 12).
 */
@Singleton
class DetectionSourceResolver @Inject constructor(
    private val permissionManager: PermissionManager,
) {
    fun current(): DetectionSource =
        PermissionEvaluator.resolveSource(permissionManager.currentState())
}
