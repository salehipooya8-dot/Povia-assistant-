package com.pouya.povia.services

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.pouya.povia.data.Prefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class TtsManager(context: Context, private val prefs: Prefs) {

    private val callbacks = ConcurrentHashMap<String, () -> Unit>()
    private var tts: TextToSpeech? = null
    private var engineReady = false

    private val _available = MutableStateFlow(true)
    /** false when the TTS engine or the selected language voice is missing on the device. */
    val available: StateFlow<Boolean> = _available.asStateFlow()

    private val progress = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {}
        override fun onDone(utteranceId: String?) {
            utteranceId?.let { callbacks.remove(it)?.invoke() }
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            utteranceId?.let { callbacks.remove(it)?.invoke() }
        }

        override fun onStop(utteranceId: String?, interrupted: Boolean) {
            utteranceId?.let { callbacks.remove(it)?.invoke() }
        }
    }

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engineReady = true
                tts?.setOnUtteranceProgressListener(progress)
                applyLanguage()
            } else {
                engineReady = false
                _available.value = false
            }
        }
    }

    private fun applyLanguage(): Boolean {
        val t = tts ?: return false
        val r = t.setLanguage(Locale.forLanguageTag(prefs.settings.value.language))
        val ok = r >= TextToSpeech.LANG_AVAILABLE
        _available.value = ok
        return ok
    }

    /** Speaks [text]; [onDone] is always called exactly once (also when speech is impossible). */
    fun speak(text: String, onDone: () -> Unit) {
        val t = tts
        if (t == null || !engineReady || !applyLanguage()) {
            onDone()
            return
        }
        val s = prefs.settings.value
        t.setSpeechRate(s.ttsRate)
        val id = UUID.randomUUID().toString()
        callbacks[id] = onDone
        val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, s.ttsVolume) }
        if (t.speak(text, TextToSpeech.QUEUE_FLUSH, params, id) == TextToSpeech.ERROR) {
            callbacks.remove(id)?.invoke()
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (e: Exception) {
            // ignore
        }
    }
}
