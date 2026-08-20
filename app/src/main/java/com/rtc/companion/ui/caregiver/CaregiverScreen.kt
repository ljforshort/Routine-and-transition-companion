package com.rtc.companion.ui.caregiver

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.rtc.companion.ui.scripts.SocialScriptLibraryScreen

/**
 * Caregiver_Mode container. All tabs edit schedules, rules, settings, and scripts; access
 * here is only reached after a correct PIN (Requirement 2). The close action returns to
 * User_Mode (Requirement 2.7).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaregiverScreen(onExit: () -> Unit) {
    val tabs = listOf("Schedule", "Apps", "Scripts", "Settings")
    var selected by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Caregiver mode") },
                actions = {
                    IconButton(onClick = onExit) {
                        Icon(Icons.Filled.Close, contentDescription = "Exit caregiver mode")
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selected) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selected == index,
                        onClick = { selected = index },
                        text = { Text(title) },
                    )
                }
            }
            when (selected) {
                0 -> ScheduleEditScreen()
                1 -> AppRulesScreen()
                2 -> SocialScriptLibraryScreen(canEdit = true)
                3 -> SettingsScreen()
            }
        }
    }
}
