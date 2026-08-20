package com.rtc.companion.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rtc.companion.domain.usecase.SoftBlockState
import com.rtc.companion.ui.common.LargeButton
import com.rtc.companion.ui.common.SecondaryButton
import com.rtc.companion.ui.theme.Dimens
import com.rtc.companion.ui.theme.RtcTheme
import com.rtc.companion.ui.theme.UserModePalette
import kotlinx.coroutines.delay

/**
 * The calm soft-block screen (Requirement 6). Shows the current activity as a reminder,
 * runs a countdown that enables Continue only after the configured delay, and offers
 * Return home and Continue controls. It never hard-locks the user out.
 */
@Composable
fun SoftBlockContent(
    currentBlockTitle: String,
    delaySeconds: Int,
    onReturnHome: () -> Unit,
    onContinue: () -> Unit,
) {
    var elapsed by remember { mutableIntStateOf(0) }
    val state = SoftBlockState(delaySeconds = delaySeconds, elapsedSeconds = elapsed)

    // Simple one-second tick; no flashing or looping visuals (Requirement 13.4).
    LaunchedEffect(delaySeconds) {
        while (elapsed < delaySeconds) {
            delay(1000)
            elapsed += 1
        }
    }

    RtcTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(UserModePalette.Background)
                .padding(Dimens.gapLarge.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Let's pause for a moment",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                color = UserModePalette.OnSurface,
            )
            androidx.compose.foundation.layout.Spacer(Modifier.padding(Dimens.gapMedium.dp))
            Text(
                text = "Right now is:",
                style = MaterialTheme.typography.bodyLarge,
                color = UserModePalette.Muted,
            )
            Text(
                text = currentBlockTitle,
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center,
                color = UserModePalette.Primary,
            )
            androidx.compose.foundation.layout.Spacer(Modifier.padding(Dimens.gapLarge.dp))

            if (!state.continueEnabled) {
                Text(
                    text = "You can continue in ${state.remainingSeconds}s",
                    style = MaterialTheme.typography.titleLarge,
                    color = UserModePalette.Muted,
                )
            }

            androidx.compose.foundation.layout.Spacer(Modifier.padding(Dimens.gapMedium.dp))

            LargeButton(
                text = "Go to my schedule",
                onClick = onReturnHome,
                modifier = Modifier.fillMaxWidth(),
            )
            androidx.compose.foundation.layout.Spacer(Modifier.padding(Dimens.gapSmall.dp))
            SecondaryButton(
                text = if (state.continueEnabled) "Continue anyway" else "Please wait…",
                onClick = onContinue,
                enabled = state.continueEnabled,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
