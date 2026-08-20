package com.rtc.companion.ui.caregiver

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rtc.companion.ui.common.LargeButton
import com.rtc.companion.ui.theme.Dimens
import com.rtc.companion.ui.theme.UserModePalette
import com.rtc.companion.util.TimeUtil

@Composable
fun AppRulesScreen(
    viewModel: AppRulesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "Distracting apps",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(Dimens.gapMedium.dp),
        )
        Text(
            "Turn on the apps you want to gate, then choose when each is allowed.",
            style = MaterialTheme.typography.bodyMedium,
            color = UserModePalette.Muted,
            modifier = Modifier.padding(horizontal = Dimens.gapMedium.dp),
        )

        if (state.loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(Dimens.gapMedium.dp),
                verticalArrangement = Arrangement.spacedBy(Dimens.gapSmall.dp),
            ) {
                items(state.installedApps, key = { it.packageName }) { app ->
                    val isDistracting = app.packageName in state.distractingPackages
                    AppRow(
                        label = app.label,
                        isDistracting = isDistracting,
                        onToggle = { viewModel.toggleDistracting(app, it) },
                        onEditAllowed = { viewModel.openAllowedBlocksEditor(app.packageName) },
                    )
                }
            }
        }
    }

    state.editingPackage?.let {
        AllowedBlocksDialog(
            blocks = state.blocks,
            allowedIds = state.editingAllowedBlockIds,
            onToggle = viewModel::toggleAllowedBlock,
            onSave = viewModel::saveAllowedBlocks,
            onDismiss = viewModel::cancelAllowedBlocksEditor,
        )
    }
}

@Composable
private fun AppRow(
    label: String,
    isDistracting: Boolean,
    onToggle: (Boolean) -> Unit,
    onEditAllowed: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = UserModePalette.Surface),
    ) {
        Column(modifier = Modifier.padding(Dimens.gapMedium.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(label, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Switch(checked = isDistracting, onCheckedChange = onToggle)
            }
            if (isDistracting) {
                TextButton(onClick = onEditAllowed) { Text("Choose allowed times") }
            }
        }
    }
}

@Composable
private fun AllowedBlocksDialog(
    blocks: List<com.rtc.companion.domain.model.TimeBlock>,
    allowedIds: Set<Long>,
    onToggle: (Long, Boolean) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Allowed time blocks") },
        text = {
            if (blocks.isEmpty()) {
                Text("Add time blocks to the schedule first.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(blocks, key = { it.id }) { block ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = block.id in allowedIds,
                                onCheckedChange = { onToggle(block.id, it) },
                            )
                            Column {
                                Text(block.title, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    TimeUtil.range(block.startMinutes, block.endMinutes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = UserModePalette.Muted,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { LargeButton(text = "Save", onClick = onSave) },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
