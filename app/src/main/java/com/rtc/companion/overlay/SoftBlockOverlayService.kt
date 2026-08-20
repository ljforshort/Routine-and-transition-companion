package com.rtc.companion.overlay

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.rtc.companion.R
import com.rtc.companion.RtcApplication
import com.rtc.companion.launcher.HomeLauncherActivity

/**
 * Foreground service that draws the [SoftBlockContent] as a full-screen
 * TYPE_APPLICATION_OVERLAY window (Requirement 6.1). The overlay is soft: it covers the
 * distracting app and enforces a delay, but always allows continuing (Requirement 6.5).
 */
class SoftBlockOverlayService : android.app.Service() {

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private var host: OverlayViewHost? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startForegroundCompat()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val blockTitle = intent?.getStringExtra(EXTRA_BLOCK_TITLE).orEmpty()
        val delaySeconds = intent?.getIntExtra(EXTRA_DELAY_SECONDS, DEFAULT_DELAY) ?: DEFAULT_DELAY

        // If the overlay permission is missing, we cannot show; stop gracefully.
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        showOverlay(blockTitle, delaySeconds)
        return START_NOT_STICKY
    }

    private fun showOverlay(blockTitle: String, delaySeconds: Int) {
        if (overlayView != null) return // already showing

        val newHost = OverlayViewHost(this)
        val view = newHost.createView {
            SoftBlockContent(
                currentBlockTitle = blockTitle,
                delaySeconds = delaySeconds,
                onReturnHome = { goHomeAndDismiss() },
                onContinue = { dismiss() },
            )
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.OPAQUE,
        ).apply { gravity = Gravity.CENTER }

        host = newHost
        overlayView = view
        windowManager.addView(view, params)
    }

    private fun goHomeAndDismiss() {
        val intent = Intent(this, HomeLauncherActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        startActivity(intent)
        dismiss()
    }

    private fun dismiss() {
        overlayView?.let { runCatching { windowManager.removeView(it) } }
        overlayView = null
        host?.destroy()
        host = null
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        overlayView?.let { runCatching { windowManager.removeView(it) } }
        overlayView = null
        host?.destroy()
        host = null
    }

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun startForegroundCompat() {
        val notification: Notification = NotificationCompat.Builder(this, RtcApplication.CHANNEL_OVERLAY)
            .setContentTitle("Pause reminder")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    companion object {
        private const val NOTIF_ID = 1002
        private const val DEFAULT_DELAY = 15
        private const val EXTRA_BLOCK_TITLE = "extra_block_title"
        private const val EXTRA_DELAY_SECONDS = "extra_delay_seconds"

        fun start(context: Context, blockTitle: String, delaySeconds: Int) {
            val intent = Intent(context, SoftBlockOverlayService::class.java).apply {
                putExtra(EXTRA_BLOCK_TITLE, blockTitle)
                putExtra(EXTRA_DELAY_SECONDS, delaySeconds)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
