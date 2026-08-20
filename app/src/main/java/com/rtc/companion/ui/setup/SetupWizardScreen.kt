package com.rtc.companion.ui.setup

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rtc.companion.ui.common.LargeButton
import com.rtc.companion.ui.common.SecondaryButton
import com.rtc.companion.ui.theme.Dimens
import com.rtc.companion.ui.theme.UserModePalette
import com.rtc.companion.util.LifecycleResumeEffect

/**
 * First-run guided flow (Requirement 1): create a caregiver PIN, then walk through each
 * capability with a control that opens the matching Android settings screen. Shows which
 * features are unavailable while a permission is missing (Requirement 1.6).
 */
@Composable
fun SetupWizardScreen(
    onSetupComplete: () -> Unit,
    viewModel: SetupViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Re-check permission status whenever we return to this screen (Requirement 1.7).
    LifecycleResumeEffect { viewModel.refreshPermissions() }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { viewModel.refreshPermissions() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.gapLarge.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.gapMedium.dp),
    ) {
        Text("Welcome", style = MaterialTheme.typography.displaySmall)
        Text(
            "Let's set up the companion. First create a caregiver PIN, then grant a few permissions.",
            style = MaterialTheme.typography.bodyLarge,
        )

        if (!state.pinCreated) {
            PinCreationCard(
                error = state.pinError,
                onCreate = viewModel::createPin,
            )
        } else {
            PermissionStep(
                title = "1. Usage access",
                rationale = "Lets the app notice which app is open when the accessibility service is off.",
                granted = state.permissions.usageAccessGranted,
                onOpen = { context.startActivity(viewModel.usageAccessIntent()) },
            )
            PermissionStep(
                title = "2. Accessibility service",
                rationale = "The main way the app detects when a distracting app opens.",
                granted = state.permissions.accessibilityEnabled,
                onOpen = { context.startActivity(viewModel.accessibilityIntent()) },
            )
            PermissionStep(
                title = "3. Display over other apps",
                rationale = "Needed to show the calm pause reminder over a distracting app.",
                granted = state.permissions.overlayGranted,
                onOpen = { context.startActivity(viewModel.overlayIntent()) },
            )
            PermissionStep(
                title = "4. Notifications",
                rationale = "Used for gentle transition warnings before an activity changes.",
                granted = state.permissions.notificationsGranted,
                onOpen = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.refreshPermissions()
                    }
                },
            )

            FeatureAvailabilityCard(state)

            SecondaryButton(
                text = "Set as home screen (optional)",
                onClick = { context.startActivity(viewModel.homeLauncherIntent()) },
                modifier = Modifier.fillMaxWidth(),
            )

            LargeButton(
                text = "Finish setup",
                onClick = { viewModel.completeSetup(onSetupComplete) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PinCreationCard(error: String?, onCreate: (String, String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = UserModePalette.Surface),
    ) {
        Column(
            modifier = Modifier.padding(Dimens.gapMedium.dp),
            verticalArrangement = Arrangement.spacedBy(Dimens.gapSmall.dp),
        ) {
            Text("Create caregiver PIN", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.filter(Char::isDigit) },
                label = { Text("PIN") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = confirm,
                onValueChange = { confirm = it.filter(Char::isDigit) },
                label = { Text("Confirm PIN") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )
            if (error != null) {
                Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            LargeButton(
                text = "Save PIN",
                onClick = { onCreate(pin, confirm) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PermissionStep(
    title: String,
    rationale: String,
    granted: Boolean,
    onOpen: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = UserModePalette.Surface),
    ) {
        Column(
            modifier = Modifier.padding(Dimens.gapMedium.dp),
            verticalArrangement = Arrangement.spacedBy(Dimens.gapSmall.dp),
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(
                    if (granted) "Granted" else "Not granted yet",
                    color = if (granted) UserModePalette.Primary else UserModePalette.Muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(rationale, style = MaterialTheme.typography.bodyMedium, color = UserModePalette.Muted)
            }
            if (!granted) {
                SecondaryButton(text = "Open settings", onClick = onOpen, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun FeatureAvailabilityCard(state: SetupUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = UserModePalette.Background),
    ) {
        Column(
            modifier = Modifier.padding(Dimens.gapMedium.dp),
            verticalArrangement = Arrangement.spacedBy(Dimens.gapSmall.dp),
        ) {
            Text("Feature status", style = MaterialTheme.typography.titleLarge)
            FeatureRow("App detection", state.hasDetection)
            FeatureRow("Calm pause reminder", state.hasSoftBlock)
            FeatureRow("Transition warnings", state.hasWarnings)
        }
    }
}

@Composable
private fun FeatureRow(label: String, available: Boolean) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.gapSmall.dp),
    ) {
        Icon(
            imageVector = if (available) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (available) UserModePalette.Primary else UserModePalette.Muted,
        )
        Text(
            text = if (available) label else "$label (unavailable)",
            style = MaterialTheme.typography.bodyLarge,
            color = if (available) UserModePalette.OnSurface else UserModePalette.Muted,
        )
    }
}
