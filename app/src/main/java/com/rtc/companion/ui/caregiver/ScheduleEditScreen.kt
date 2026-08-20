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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rtc.companion.domain.model.TimeBlock
import com.rtc.companion.ui.common.LargeButton
import com.rtc.companion.ui.theme.Dimens
import com.rtc.companion.ui.theme.UserModePalette
import com.rtc.companion.util.TimeUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleEditScreen(
    viewModel: ScheduleViewModel = hiltViewModel(),
) {
    val blocks by viewModel.blocks.collectAsStateWithLifecycle()
    val conflict by viewModel.conflictMessage.collectAsStateWithLifecycle()

    var editorVisible by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TimeBlock?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; editorVisible = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add time block")
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Text(
                "Daily schedule",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(Dimens.gapMedium.dp),
            )
            if (blocks.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No time blocks yet. Tap + to add one.", color = UserModePalette.Muted)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = Dimens.gapMedium.dp),
                    verticalArrangement = Arrangement.spacedBy(Dimens.gapSmall.dp),
                ) {
                    items(blocks, key = { it.id }) { block ->
                        ScheduleBlockRow(
                            block = block,
                            onEdit = { editing = block; editorVisible = true },
                            onDelete = { viewModel.deleteBlock(block) },
                            onMoveUp = { viewModel.move(block, up = true) },
                            onMoveDown = { viewModel.move(block, up = false) },
                        )
                    }
                }
            }
        }
    }

    if (editorVisible) {
        TimeBlockEditor(
            initial = editing,
            onDismiss = { editorVisible = false; viewModel.dismissConflict() },
            onSave = { title, start, end ->
                viewModel.saveBlock(editing?.id, title, start, end) { saved ->
                    if (saved) editorVisible = false
                }
            },
        )
    }

    conflict?.let { message ->
        if (!editorVisible) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissConflict() },
                title = { Text("Cannot save") },
                text = { Text(message) },
                confirmButton = { TextButton(onClick = { viewModel.dismissConflict() }) { Text("OK") } },
            )
        }
    }
}

@Composable
private fun ScheduleBlockRow(
    block: TimeBlock,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = UserModePalette.Surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Dimens.gapMedium.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(block.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    TimeUtil.range(block.startMinutes, block.endMinutes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = UserModePalette.Muted,
                )
            }
            Row {
                IconButton(onClick = onMoveUp) { Icon(Icons.Filled.ArrowUpward, "Move up") }
                IconButton(onClick = onMoveDown) { Icon(Icons.Filled.ArrowDownward, "Move down") }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete") }
            }
        }
        TextButton(onClick = onEdit, modifier = Modifier.padding(start = Dimens.gapSmall.dp)) {
            Text("Edit")
        }
    }
}

@Composable
private fun TimeBlockEditor(
    initial: TimeBlock?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var startText by remember { mutableStateOf(initial?.let { TimeUtil.format(it.startMinutes) } ?: "8:00") }
    var endText by remember { mutableStateOf(initial?.let { TimeUtil.format(it.endMinutes) } ?: "9:00") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New time block" else "Edit time block") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.gapSmall.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = startText,
                    onValueChange = { startText = it },
                    label = { Text("Start (H:MM)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = endText,
                    onValueChange = { endText = it },
                    label = { Text("End (H:MM)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                localError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            LargeButton(text = "Save", onClick = {
                val start = parseTime(startText)
                val end = parseTime(endText)
                if (start == null || end == null) {
                    localError = "Use H:MM, e.g. 8:30"
                } else {
                    localError = null
                    onSave(title, start, end)
                }
            })
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Parses "H:MM" into minutes-from-midnight, or null if invalid. */
private fun parseTime(text: String): Int? {
    val parts = text.trim().split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}
