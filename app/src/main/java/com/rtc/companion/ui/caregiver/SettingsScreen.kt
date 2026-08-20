package com.rtc.companion.ui.caregiver

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rtc.companion.ui.theme.Dimens
import com.rtc.companion.ui.theme.UserModePalette

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.gapMedium.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.gapMedium.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        SettingCard("Pause delay") {
            Text(
                "${settings.softBlockDelaySeconds} seconds before Continue can be tapped",
                style = MaterialTheme.typography.bodyLarge,
            )
            Slider(
                value = settings.softBlockDelaySeconds.toFloat(),
                onValueChange = { viewModel.setSoftBlockDelay(it.toInt()) },
                valueRange = 0f..60f,
                steps = 11,
            )
        }

        SettingCard("Transition warning lead time") {
            Text(
                "Warn ${settings.transitionLeadTimeMinutes} minutes before an activity changes",
                style = MaterialTheme.typography.bodyLarge,
            )
            Slider(
                value = settings.transitionLeadTimeMinutes.toFloat(),
                onValueChange = { viewModel.setTransitionLeadTime(it.toInt()) },
                valueRange = 1f..30f,
                steps = 28,
            )
        }

        SettingCard("Spoken alerts") {
            ToggleRow(
                label = "Read warnings aloud",
                checked = settings.ttsEnabled,
                onChange = viewModel::setTtsEnabled,
            )
        }

        SettingCard("Cloud backup") {
            ToggleRow(
                label = "Sync schedule to the cloud",
                checked = settings.cloudSyncEnabled,
                onChange = viewModel::setCloudSyncEnabled,
            )
            Text(
                "Optional. Your schedule always stays on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = UserModePalette.Muted,
            )
            if (settings.cloudSyncEnabled) {
                com.rtc.companion.ui.common.SecondaryButton(
                    text = "Sync now",
                    onClick = viewModel::syncNow,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            syncStatus?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = UserModePalette.Muted)
            }
        }
    }
}

@Composable
private fun SettingCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = UserModePalette.Surface),
    ) {
        Column(
            modifier = Modifier.padding(Dimens.gapMedium.dp),
            verticalArrangement = Arrangement.spacedBy(Dimens.gapSmall.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
