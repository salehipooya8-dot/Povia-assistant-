package com.pouya.povia.services

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** Wraps Android SpeechRecognizer. All calls must happen on the main thread. */
class SpeechManager(private val context: Context, private val listener: Listener) {

    interface Listener {
        fun onPartial(text: String)
        fun onFinal(alternatives: List<String>)
        fun onFailure(message: String)
    }

    private var recognizer: SpeechRecognizer? = null

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun start(languageTag: String) {
        release()
        val r = try {
            SpeechRecognizer.createSpeechRecognizer(context)
        } catch (e: Exception) {
            null
        }
        if (r == null) {
            listener.onFailure("سرویس تشخیص گفتار در دسترس نیست. می‌توانی فرمان را تایپ کنی.")
            return
        }
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onPartialResults(partialResults: Bundle?) {
                val t = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!t.isNullOrBlank()) listener.onPartial(t)
            }

            override fun onResults(results: Bundle?) {
                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.filter { it.isNotBlank() }.orEmpty()
                release()
                if (list.isEmpty()) listener.onFailure(messageFor(SpeechRecognizer.ERROR_NO_MATCH))
                else listener.onFinal(list)
            }

            override fun onError(error: Int) {
                release()
                listener.onFailure(messageFor(error))
            }
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        try {
            r.startListening(intent)
        } catch (e: Exception) {
            release()
            listener.onFailure("شروع شنود ممکن نشد. دوباره تلاش کن.")
        }
    }

    /** Stops listening; the recognizer still delivers what it heard so far. */
    fun stop() {
        try {
            recognizer?.stopListening()
        } catch (e: Exception) {
            release()
        }
    }

    fun release() {
        val r = recognizer ?: return
        recognizer = null
        try {
            r.cancel()
            r.destroy()
        } catch (e: Exception) {
            // already released
        }
    }

    private fun messageFor(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            "صدایی تشخیص داده نشد. دوباره تلاش کن."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "اتصال اینترنت برای تشخیص گفتار مشکل دارد. اینترنت را بررسی کن یا فرمان را تایپ کن."
        SpeechRecognizer.ERROR_AUDIO -> "مشکل در دریافت صدای میکروفون."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "مجوز میکروفون داده نشده است."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "سرویس گفتار مشغول است. چند لحظه بعد دوباره تلاش کن."
        SpeechRecognizer.ERROR_SERVER -> "سرویس تشخیص گفتار پاسخ نداد. دوباره تلاش کن."
        12, 13 -> "زبان انتخاب‌شده توسط سرویس گفتار پشتیبانی نمی‌شود یا دانلود نشده است."
        else -> "تشخیص گفتار با خطا روبه‌رو شد. دوباره تلاش کن."
    }
}
