package com.rtc.companion

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application entry point.
 *
 * - Bootstraps Hilt dependency injection ([HiltAndroidApp]).
 * - Provides a Hilt-aware [HiltWorkerFactory] so WorkManager can inject dependencies
 *   into workers (transition warnings, cloud sync).
 * - Creates the notification channels used by the detection service, transition
 *   warnings, and the soft-block overlay.
 */
@HiltAndroidApp
class RtcApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java)

        val detection = NotificationChannel(
            CHANNEL_DETECTION,
            getString(R.string.detection_channel_name),
            NotificationManager.IMPORTANCE_MIN
        ).apply { setShowBadge(false) }

        val warnings = NotificationChannel(
            CHANNEL_WARNINGS,
            getString(R.string.warning_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        )

        val overlay = NotificationChannel(
            CHANNEL_OVERLAY,
            getString(R.string.overlay_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply { setShowBadge(false) }

        manager.createNotificationChannels(listOf(detection, warnings, overlay))
    }

    companion object {
        const val CHANNEL_DETECTION = "rtc_detection"
        const val CHANNEL_WARNINGS = "rtc_warnings"
        const val CHANNEL_OVERLAY = "rtc_overlay"
    }
}
