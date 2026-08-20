package com.rtc.companion.warning

import android.content.Context
import android.speech.tts.TextToSpeech
import com.rtc.companion.domain.usecase.OutputMode
import com.rtc.companion.domain.usecase.TtsController
import com.rtc.companion.domain.usecase.TtsSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Android wrapper around [TextToSpeech]. Delegates the visual-vs-speech decision to the pure
 * [TtsController] (Requirements 7.4, 7.7, 8). Speaks only when the resolved [OutputMode]
 * includes speech and the engine initialised successfully.
 */
@Singleton
class AndroidTtsController @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val decision = TtsController()
    private val ready = AtomicBoolean(false)

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            ready.set(true)
        }
    }.also { it.language = Locale.getDefault() }

    val engineAvailable: Boolean get() = ready.get()

    /**
     * Speaks [text] iff the settings/engine state resolves to VISUAL_AND_SPEECH. Returns the
     * resolved output mode so the caller always shows the visual notification too.
     */
    fun maybeSpeak(text: String, ttsEnabled: Boolean, ttsMuted: Boolean): OutputMode {
        val mode = decision.outputMode(
            TtsSettings(enabled = ttsEnabled, muted = ttsMuted, engineAvailable = engineAvailable),
        )
        if (mode == OutputMode.VISUAL_AND_SPEECH) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "rtc_warning")
        }
        return mode
    }

    fun shutdown() {
        runCatching { tts.stop(); tts.shutdown() }
    }
}
