package com.fitpulse.ai.ai

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Lightweight on-device Text-to-Speech helper shared by GymGPT voice replies
 * and the real-time AI Form Checker voice coach.
 */
class VoiceCoachHelper(
    context: Context,
    private val onSpeakingChanged: (Boolean) -> Unit = {}
) {
    private var tts: TextToSpeech? = null
    @Volatile
    private var isReady = false

    private var lastCueSpoken: String = ""
    private var lastCueTimeMs: Long = 0L

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val langRes = tts?.setLanguage(Locale.US)
                isReady = langRes != TextToSpeech.LANG_MISSING_DATA &&
                    langRes != TextToSpeech.LANG_NOT_SUPPORTED
                tts?.setSpeechRate(1.02f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = onSpeakingChanged(true)
                    override fun onDone(utteranceId: String?) = onSpeakingChanged(false)
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) = onSpeakingChanged(false)
                })
            }
        }
    }

    fun speak(text: String, flush: Boolean = true) {
        if (!isReady) return
        val cleaned = text
            .replace(Regex("[•*#`]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) return
        val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val params = Bundle()
        tts?.speak(cleaned, mode, params, "fitpulse_${System.currentTimeMillis()}")
    }

    /**
     * Speaks a real-time form correction cue only when it changed or enough cooldown elapsed
     * so the user hears clear coaching without audio spam.
     */
    fun speakFormCue(cue: String, minIntervalMs: Long = 3600L) {
        val now = System.currentTimeMillis()
        val changed = !cue.equals(lastCueSpoken, ignoreCase = true)
        if (!changed && now - lastCueTimeMs < minIntervalMs * 2) return
        if (changed && now - lastCueTimeMs < 1800L) return
        lastCueSpoken = cue
        lastCueTimeMs = now
        speak(cue, flush = true)
    }

    fun stop() {
        runCatching { tts?.stop() }
        onSpeakingChanged(false)
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isReady = false
    }

    companion object {
        fun createVoiceInputIntent(hint: String = "Speak to your FitPulse coach"): Intent {
            return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, hint)
            }
        }

        fun parseVoiceResult(resultCode: Int, data: Intent?): String? {
            if (resultCode != Activity.RESULT_OK || data == null) return null
            return data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        }
    }
}
