package com.rtc.companion.detection

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.rtc.companion.domain.usecase.DetectionSource
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Primary foreground-app detection (Requirement 5.1). Subscribes to
 * TYPE_WINDOW_STATE_CHANGED events and reports the focused package to [GateEnforcer].
 *
 * When the accessibility service is enabled it is the active source; the usage-stats
 * poller only runs as the fallback (Requirement 5.4).
 */
@AndroidEntryPoint
class AppDetectionAccessibilityService : AccessibilityService() {

    @Inject lateinit var gateEnforcer: GateEnforcer
    @Inject lateinit var sourceResolver: DetectionSourceResolver

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        // Only act as the primary source; if usage-stats is somehow chosen, ignore here.
        if (sourceResolver.current() != DetectionSource.ACCESSIBILITY) return
        val pkg = event.packageName?.toString() ?: return
        scope.launch { gateEnforcer.onForegroundPackage(pkg) }
    }

    override fun onInterrupt() { /* no-op */ }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
