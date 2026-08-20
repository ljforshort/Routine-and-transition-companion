package com.rtc.companion.warning

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.rtc.companion.R
import com.rtc.companion.RtcApplication
import com.rtc.companion.launcher.HomeLauncherActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Delivers a transition warning. Always shows a visual notification (Requirement 8, 7.7)
 * and adds speech via [AndroidTtsController] when TTS output is enabled and not muted.
 */
@Singleton
class WarningNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tts: AndroidTtsController,
) {
    fun notifyTransition(
        nextTitle: String,
        remainingMinutes: Int,
        ttsEnabled: Boolean,
        ttsMuted: Boolean,
    ) {
        val text = "In $remainingMinutes ${minuteWord(remainingMinutes)}: $nextTitle"

        // Always attempt speech decision (visual notification is always shown regardless).
        tts.maybeSpeak(text, ttsEnabled = ttsEnabled, ttsMuted = ttsMuted)

        if (!hasNotificationsPermission()) return

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, HomeLauncherActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, RtcApplication.CHANNEL_WARNINGS)
            .setContentTitle("Coming up soon")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID, notification)
    }

    private fun hasNotificationsPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    private fun minuteWord(n: Int) = if (n == 1) "minute" else "minutes"

    private companion object {
        const val NOTIF_ID = 2001
    }
}
