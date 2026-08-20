package com.rtc.companion.detection

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rtc.companion.warning.TransitionWarningScheduler
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Restarts the persistent detection service and reschedules transition warnings after a
 * reboot when the required permissions are granted (Requirement 5.5).
 */
@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject lateinit var sourceResolver: DetectionSourceResolver
    @Inject lateinit var warningScheduler: TransitionWarningScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        // Only start detection if a usable source is available.
        if (sourceResolver.current() != com.rtc.companion.domain.usecase.DetectionSource.NONE) {
            DetectionForegroundService.start(context)
        }
        warningScheduler.rescheduleAll()
    }
}
