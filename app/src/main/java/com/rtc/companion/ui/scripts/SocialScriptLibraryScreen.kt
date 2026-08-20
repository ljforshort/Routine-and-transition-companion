package com.rtc.companion.ui.scripts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rtc.companion.domain.model.SocialScript
import com.rtc.companion.ui.common.LargeButton
import com.rtc.companion.ui.theme.Dimens
import com.rtc.companion.ui.theme.UserModePalette

/**
 * Social_Script_Library. When [canEdit] is true (Caregiver_Mode) the caregiver can create,
 * edit, and delete custom scripts; built-in scripts are read-only. In User_Mode scripts are
 * shown as calm, high-contrast step lists (Requirements 10.5, 10.6).
 */
@Composable
fun SocialScriptLibraryScreen(
    canEdit: Boolean,
    viewModel: SocialScriptViewModel = hiltViewModel(),
) {
    val scripts by viewModel.scripts.collectAsStateWithLifecycle()

    var selected by remember { mutableStateOf<SocialScript?>(null) }
    var editorVisible by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<SocialScript?>(null) }

    Scaffold(
        floatingActionButton = {
            if (canEdit) {
                FloatingActionButton(onClick = { editing = null; editorVisible = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "New script")
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Text(
                "Social scripts",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(Dimens.gapMedium.dp),
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = Dimens.gapMedium.dp),
                verticalArrangement = Arrangement.spacedBy(Dimens.gapSmall.dp),
            ) {
                items(scripts, key = { it.id }) { script ->
                    ScriptRow(
                        script = script,
                        canEdit = canEdit,
                        onOpen = { selected = script },
                        onEdit = { editing = script; editorVisible = true },
                        onDelete = { viewModel.delete(script) },
                    )
                }
            }
        }
    }

    selected?.let { script ->
        ScriptViewerDialog(script = script, onDismiss = { selected = null })
    }

    if (editorVisible) {
        ScriptEditorDialog(
            initial = editing,
            onDismiss = { editorVisible = false },
            onSave = { title, steps ->
                viewModel.save(editing?.id, title, steps) { editorVisible = false }
            },
        )
    }
}

@Composable
private fun ScriptRow(
    script: SocialScript,
    canEdit: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = UserModePalette.Surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Dimens.gapMedium.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(script.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    "${script.steps.size} steps" + if (script.isBuiltIn) " · built-in" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UserModePalette.Muted,
                )
            }
            if (canEdit && !script.isBuiltIn) {
                TextButton(onClick = onEdit) { Text("Edit") }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete") }
            }
        }
    }
}

@Composable
private fun ScriptViewerDialog(script: SocialScript, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(script.title, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.gapMedium.dp),
            ) {
                script.steps.forEachIndexed { index, step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gapSmall.dp)) {
                        Text(
                            "${index + 1}.",
                            style = MaterialTheme.typography.titleLarge,
                            color = UserModePalette.Primary,
                        )
                        Text(step, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { LargeButton(text = "Done", onClick = onDismiss) },
    )
}

@Composable
private fun ScriptEditorDialog(
    initial: SocialScript?,
    onDismiss: () -> Unit,
    onSave: (String, List<String>) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    // Steps edited as one line per step.
    var stepsText by remember { mutableStateOf(initial?.steps?.joinToString("\n") ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New script" else "Edit script") },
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
                    value = stepsText,
                    onValueChange = { stepsText = it },
                    label = { Text("Steps (one per line)") },
                    keyboardOptions = KeyboardOptions.Default,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            LargeButton(
                text = "Save",
                onClick = { onSave(title, stepsText.split("\n")) },
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
