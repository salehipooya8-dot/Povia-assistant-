package com.pouya.povia

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import com.pouya.povia.data.AppSettings
import com.pouya.povia.data.AssistantState
import com.pouya.povia.services.OverlayService
import com.pouya.povia.services.ServiceState
import com.pouya.povia.services.VoiceService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

class AssistantViewModel(app: Application) : AndroidViewModel(app) {
    private val c = (app as PoviaApp).controller

    val ui = c.ui
    val settings: StateFlow<AppSettings> = c.prefs.settings
    val ttsAvailable: StateFlow<Boolean> = c.ttsAvailable
    val permissionRequests: SharedFlow<String> = c.permissionRequests
    val bubbleOn: StateFlow<Boolean> = ServiceState.bubble
    val standbyOn: StateFlow<Boolean> = ServiceState.standby
    val autoListen = MutableStateFlow(false)

    fun toggleMic() {
        if (ui.value.state == AssistantState.LISTENING) c.stopListening() else c.startListening()
    }

    fun startListening() = c.startListening()
    fun submit(text: String) = c.submitText(text, fromVoice = false)
    fun confirm() = c.confirmPending()
    fun cancel() = c.cancelPending()
    fun clearHistory() = c.clearHistory()
    fun testVoice() = c.testVoice()
    fun dismissError() = c.dismissError()
    fun updateSettings(transform: (AppSettings) -> AppSettings) = c.prefs.update(transform)

    fun setStandby(on: Boolean) {
        val ctx = getApplication<Application>()
        try {
            if (on) VoiceService.start(ctx) else VoiceService.stop(ctx)
        } catch (e: Exception) {
            c.report("شروع یا توقف حالت آماده‌باش ممکن نشد.")
        }
    }

    fun setBubble(on: Boolean) {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, OverlayService::class.java)
        try {
            if (on) ctx.startService(intent) else ctx.stopService(intent)
        } catch (e: Exception) {
            c.report("نمایش حباب شناور ممکن نشد.")
        }
    }
}
