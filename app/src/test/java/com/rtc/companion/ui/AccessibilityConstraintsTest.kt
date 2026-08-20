package com.rtc.companion.ui

import com.rtc.companion.ui.theme.Dimens
import com.rtc.companion.ui.theme.UserModePalette
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Static accessibility checks (Requirements 13.2, 13.3): the User_Mode palette uses at most
 * four primary colors and the minimum touch-target constant is at least 48dp.
 */
class AccessibilityConstraintsTest {

    @Test
    fun `user mode uses at most four primary colors`() {
        assertTrue(UserModePalette.primaryColors.size <= 4)
    }

    @Test
    fun `minimum touch target is at least 48dp`() {
        assertTrue(Dimens.MinTouchTargetDp >= 48)
    }
}
