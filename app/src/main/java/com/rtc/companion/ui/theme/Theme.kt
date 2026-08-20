package com.rtc.companion.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Shared spacing scale (Requirement 13.5). Minimum interactive touch target is 48dp
 * (Requirement 13.3); enforced in shared composables via [Dimens.MinTouchTarget].
 */
object Dimens {
    const val MinTouchTargetDp = 48
    val gapSmall = 8
    val gapMedium = 16
    val gapLarge = 24
}

private val LowStimulusColorScheme = lightColorScheme(
    primary = UserModePalette.Primary,
    onPrimary = UserModePalette.OnPrimary,
    background = UserModePalette.Background,
    onBackground = UserModePalette.OnSurface,
    surface = UserModePalette.Surface,
    onSurface = UserModePalette.OnSurface,
    surfaceVariant = UserModePalette.Surface,
    onSurfaceVariant = UserModePalette.Muted,
)

private val CalmTypography = Typography(
    // Concise, large, readable text (Requirements 13.1, 13.6, 9.1).
    displaySmall = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.SemiBold, lineHeight = 48.sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.SemiBold, lineHeight = 34.sp),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium, lineHeight = 28.sp),
    bodyLarge = TextStyle(fontSize = 18.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    labelLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium),
)

/**
 * The single app theme. It intentionally does not switch to a dynamic or dark palette so
 * that contrast and stimulus level stay predictable (Requirements 13.1, 13.4).
 */
@Composable
fun RtcTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = LowStimulusColorScheme,
        typography = CalmTypography,
        content = content,
    )
}
