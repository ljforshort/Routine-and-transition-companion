package com.rtc.companion.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Low-stimulus palette. User_Mode uses at most four primary colors (Requirement 13.2),
 * enforced by [UserModePalette.primaryColors]. Pairs are chosen to meet WCAG 2.1 AA
 * contrast (Requirement 13.1): dark text (#1B2733) on light background (#F7FAFC) exceeds
 * 12:1; white text on the primary blue (#2E5A87) exceeds 5:1.
 */
object UserModePalette {
    val Background = Color(0xFFF7FAFC) // near-white, low glare
    val Surface = Color(0xFFE8EEF3)    // soft blue-grey card
    val Primary = Color(0xFF2E5A87)    // calm deep blue
    val OnSurface = Color(0xFF1B2733)  // dark slate text

    // Non-primary accents used sparingly (highlight / gentle attention), not counted
    // among the four "primary" User_Mode colors.
    val CurrentHighlight = Color(0xFFCDE3D3) // gentle green wash for the active block
    val OnPrimary = Color(0xFFFFFFFF)
    val Muted = Color(0xFF5A6B7B)

    /** The four primary colors constrained by Requirement 13.2. */
    val primaryColors: List<Color> = listOf(Background, Surface, Primary, OnSurface)
}
