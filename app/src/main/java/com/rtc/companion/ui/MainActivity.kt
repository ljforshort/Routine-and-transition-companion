package com.rtc.companion.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rtc.companion.ui.theme.RtcTheme
import dagger.hilt.android.AndroidEntryPoint

/** Standard launcher entry. Hosts the same app root as the HOME launcher activity. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RtcTheme {
                RtcAppRoot(startAtHome = false)
            }
        }
    }
}
