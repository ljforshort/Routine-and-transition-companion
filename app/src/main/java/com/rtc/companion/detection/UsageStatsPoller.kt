package com.rtc.companion.detection

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fallback foreground detection using [UsageStatsManager] when the Accessibility Service is
 * disabled but Usage Access is granted (Requirement 5.4). Returns the most recent package
 * that moved to the foreground since the previous poll.
 */
@Singleton
class UsageStatsPoller @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    private var lastTimestamp: Long = System.currentTimeMillis()

    /** Most recent foreground package since the last call, or null if none. */
    fun latestForegroundPackage(): String? {
        val now = System.currentTimeMillis()
        val events = usageStatsManager.queryEvents(lastTimestamp, now)
        lastTimestamp = now

        val event = UsageEvents.Event()
        var latestPkg: String? = null
        var latestTime = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isForeground = event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            if (isForeground && event.timeStamp >= latestTime) {
                latestTime = event.timeStamp
                latestPkg = event.packageName
            }
        }
        return latestPkg
    }
}
