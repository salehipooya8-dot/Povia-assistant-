package com.pouya.povia.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("povia_prefs", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val mode = runCatching {
            ReplyMode.valueOf(sp.getString("reply_mode", ReplyMode.VOICE_AND_TEXT.name) ?: ReplyMode.VOICE_AND_TEXT.name)
        }.getOrDefault(ReplyMode.VOICE_AND_TEXT)
        return AppSettings(
            language = sp.getString("language", "fa-IR") ?: "fa-IR",
            ttsVolume = sp.getFloat("tts_volume", 1f),
            ttsRate = sp.getFloat("tts_rate", 0.95f),
            replyMode = mode,
            saveHistory = sp.getBoolean("save_history", true)
        )
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val n = transform(_settings.value)
        _settings.value = n
        sp.edit()
            .putString("language", n.language)
            .putFloat("tts_volume", n.ttsVolume)
            .putFloat("tts_rate", n.ttsRate)
            .putString("reply_mode", n.replyMode.name)
            .putBoolean("save_history", n.saveHistory)
            .apply()
    }
}
