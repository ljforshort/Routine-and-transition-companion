package com.rtc.companion.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.rtc.companion.ui.RtcAppRoot
import com.rtc.companion.ui.theme.RtcTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Optional HOME launcher (Requirement 9.4). When the app is chosen as the default launcher,
 * pressing HOME lands here and presents the Home_View. It reuses the same app root so the
 * experience is identical to opening the app directly.
 */
@AndroidEntryPoint
class HomeLauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RtcTheme {
                RtcAppRoot(startAtHome = true)
            }
        }
    }
}
