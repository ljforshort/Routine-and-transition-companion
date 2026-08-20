package com.rtc.companion.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rtc.companion.ui.common.BlockCard
import com.rtc.companion.ui.common.SecondaryButton
import com.rtc.companion.ui.theme.Dimens
import com.rtc.companion.ui.theme.UserModePalette
import com.rtc.companion.util.TimeUtil

/**
 * The low-stimulus Home_View (Requirement 9). Shows the current activity large, the ordered
 * day, and access to the Social_Script_Library. No animations or flashing (Requirement 9.6).
 */
@Composable
fun HomeScreen(
    onOpenScripts: () -> Unit,
    onEnterCaregiver: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().padding(Dimens.gapMedium.dp)) {
        // Top row: mute + caregiver access.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = viewModel::toggleMute) {
                Icon(
                    imageVector = if (state.ttsMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                    contentDescription = if (state.ttsMuted) "Unmute spoken alerts" else "Mute spoken alerts",
                    tint = UserModePalette.Primary,
                )
            }
            IconButton(onClick = onEnterCaregiver) {
                Icon(Icons.Filled.Lock, contentDescription = "Caregiver mode", tint = UserModePalette.Muted)
            }
        }

        // Current activity, large.
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.gapMedium.dp),
            colors = CardDefaults.cardColors(
                containerColor = UserModePalette.Primary,
                contentColor = UserModePalette.OnPrimary,
            ),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.gapLarge.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Right now", style = MaterialTheme.typography.titleLarge)
                Text(
                    state.currentTitle,
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Text(
            "Today",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(vertical = Dimens.gapSmall.dp),
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Dimens.gapSmall.dp),
        ) {
            items(state.blocks, key = { it.id }) { block ->
                BlockCard(
                    title = block.title,
                    timeRange = TimeUtil.range(block.startMinutes, block.endMinutes),
                    isCurrent = block.id == state.currentBlockId,
                )
            }
        }

        SecondaryButton(
            text = "Social scripts",
            onClick = onOpenScripts,
            modifier = Modifier.fillMaxWidth().padding(top = Dimens.gapSmall.dp),
        )
    }
}
