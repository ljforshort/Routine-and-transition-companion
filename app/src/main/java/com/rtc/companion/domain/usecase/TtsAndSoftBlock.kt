package com.rtc.companion.domain.usecase

enum class OutputMode { VISUAL_ONLY, VISUAL_AND_SPEECH }

data class TtsSettings(
    val enabled: Boolean,
    val muted: Boolean,
    val engineAvailable: Boolean,
)

/**
 * Decides how a warning is delivered.
 *
 * Property 8 (TTS output gating): speech is produced iff TTS is enabled and not muted (a
 * visual notification is always produced).
 * Property 9 (TTS availability fallback): if the engine is unavailable, output is visual-only.
 */
class TtsController {
    fun outputMode(s: TtsSettings): OutputMode = when {
        !s.engineAvailable -> OutputMode.VISUAL_ONLY
        s.enabled && !s.muted -> OutputMode.VISUAL_AND_SPEECH
        else -> OutputMode.VISUAL_ONLY
    }
}

/**
 * Soft-block delay state.
 *
 * Property 11 (Soft-block continue delay): the continue control is enabled iff the elapsed
 * time is greater than or equal to the configured delay.
 */
data class SoftBlockState(
    val delaySeconds: Int,
    val elapsedSeconds: Int,
) {
    val continueEnabled: Boolean get() = elapsedSeconds >= delaySeconds
    val remainingSeconds: Int get() = (delaySeconds - elapsedSeconds).coerceAtLeast(0)
}
