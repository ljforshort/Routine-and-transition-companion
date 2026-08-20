package com.rtc.companion.domain.usecase

/** Snapshot of the four capabilities the app depends on. */
data class PermissionState(
    val usageAccessGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val overlayGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
)

enum class Feature { DETECTION, SOFT_BLOCK, TRANSITION_WARNINGS }

enum class DetectionSource { ACCESSIBILITY, USAGE_STATS, NONE }

/**
 * Pure permission logic.
 *
 * Property 13 (Permission-driven feature availability): a feature is available iff all
 * permissions it requires are granted.
 * Property 12 (Detection source fallback): Accessibility when enabled, else UsageStats when
 * usage access is granted, else None.
 */
object PermissionEvaluator {

    fun availableFeatures(state: PermissionState): Set<Feature> = buildSet {
        val detectionAvailable = state.accessibilityEnabled || state.usageAccessGranted
        if (detectionAvailable) add(Feature.DETECTION)
        if (state.overlayGranted && detectionAvailable) add(Feature.SOFT_BLOCK)
        if (state.notificationsGranted) add(Feature.TRANSITION_WARNINGS)
    }

    fun resolveSource(state: PermissionState): DetectionSource = when {
        state.accessibilityEnabled -> DetectionSource.ACCESSIBILITY
        state.usageAccessGranted -> DetectionSource.USAGE_STATS
        else -> DetectionSource.NONE
    }
}
