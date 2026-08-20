package com.rtc.companion.detection

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.rtc.companion.R
import com.rtc.companion.RtcApplication
import com.rtc.companion.domain.usecase.DetectionSource
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Persistent foreground service (Requirement 5.5). It keeps the process alive so detection
 * survives, and — when the active detection source is the UsageStats fallback — polls for
 * the current foreground package on a short interval, feeding results into [GateEnforcer].
 *
 * When the Accessibility Service is the active source, this service simply keeps the quiet
 * ongoing notification and does not poll (the accessibility events drive detection instead).
 */
@AndroidEntryPoint
class DetectionForegroundService : android.app.Service() {

    @Inject lateinit var gateEnforcer: GateEnforcer
    @Inject lateinit var usageStatsPoller: UsageStatsPoller
    @Inject lateinit var sourceResolver: DetectionSourceResolver

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pollingJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundCompat(NOTIF_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startPollingIfNeeded()
        return START_STICKY
    }

    private fun startPollingIfNeeded() {
        if (pollingJob?.isActive == true) return
        pollingJob = scope.launch {
            while (isActive) {
                if (sourceResolver.current() == DetectionSource.USAGE_STATS) {
                    usageStatsPoller.latestForegroundPackage()?.let { pkg ->
                        gateEnforcer.onForegroundPackage(pkg)
                    }
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, RtcApplication.CHANNEL_DETECTION)
            .setContentTitle(getString(R.string.detection_notification_title))
            .setContentText(getString(R.string.detection_notification_text))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    companion object {
        private const val NOTIF_ID = 1001
        private const val POLL_INTERVAL_MS = 1_200L

        fun start(context: Context) {
            val intent = Intent(context, DetectionForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    /** Declares the specialUse foreground type on API 34+. */
    private fun startForegroundCompat(id: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(id, notification)
        }
    }
}
