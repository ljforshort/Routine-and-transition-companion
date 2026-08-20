package com.rtc.companion.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rtc.companion.ui.theme.Dimens
import com.rtc.companion.ui.theme.UserModePalette

/**
 * Primary action button meeting the 48dp minimum touch-target (Requirement 13.3) with
 * generous spacing (Requirement 13.5) and concise label text (Requirement 13.6).
 */
@Composable
fun LargeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = Dimens.gapLarge.dp,
            vertical = Dimens.gapMedium.dp,
        ),
        modifier = modifier.sizeIn(
            minWidth = Dimens.MinTouchTargetDp.dp,
            minHeight = Dimens.MinTouchTargetDp.dp,
        ),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Secondary action, same accessibility constraints as [LargeButton]. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = UserModePalette.Primary),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = Dimens.gapLarge.dp,
            vertical = Dimens.gapMedium.dp,
        ),
        modifier = modifier.sizeIn(
            minWidth = Dimens.MinTouchTargetDp.dp,
            minHeight = Dimens.MinTouchTargetDp.dp,
        ),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * A calm card for a single Time_Block. Highlights the current block with a gentle wash
 * (no flashing / animation — Requirement 13.4).
 */
@Composable
fun BlockCard(
    title: String,
    timeRange: String,
    isCurrent: Boolean,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) UserModePalette.CurrentHighlight else UserModePalette.Surface,
            contentColor = UserModePalette.OnSurface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.gapMedium.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = timeRange,
                    style = MaterialTheme.typography.bodyMedium,
                    color = UserModePalette.Muted,
                )
            }
            if (isCurrent) {
                Text(
                    text = "Now",
                    style = MaterialTheme.typography.labelLarge,
                    color = UserModePalette.Primary,
                )
            }
        }
    }
}

/** A centered informational message block with concise text. */
@Composable
fun CenteredMessage(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = UserModePalette.Muted,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(Dimens.gapLarge.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = color,
            textAlign = TextAlign.Center,
        )
    }
}
