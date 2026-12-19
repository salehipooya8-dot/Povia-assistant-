package com.pouya.povia

import android.Manifest
import android.app.Application
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.pouya.povia.commands.CommandEngine
import com.pouya.povia.commands.CommandParser
import com.pouya.povia.data.AssistantState
import com.pouya.povia.data.ChatStore
import com.pouya.povia.data.Command
import com.pouya.povia.data.ExecResult
import com.pouya.povia.data.HistoryItem
import com.pouya.povia.data.PendingAction
import com.pouya.povia.data.Prefs
import com.pouya.povia.data.ReplyMode
import com.pouya.povia.data.UiState
import com.pouya.povia.services.SpeechManager
import com.pouya.povia.services.TtsManager
import com.pouya.povia.utils.PermissionManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Single brain shared by the UI, the foreground service and the bubble.
 * Must be used from the main thread.
 */
class AssistantController(private val app: Application) : SpeechManager.Listener {

    val prefs = Prefs(app)
    private val store = ChatStore(app)
    private val tts = TtsManager(app, prefs)
    private val speech = SpeechManager(app, this)
    private val engine = CommandEngine(app)
    private val parser = CommandParser()
    private val main = Handler(Looper.getMainLooper())

    private val _ui = MutableStateFlow(UiState(history = store.load()))
    val ui: StateFlow<UiState> = _ui.asStateFlow()
    val ttsAvailable: StateFlow<Boolean> = tts.available

    private val _permissionRequests = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val permissionRequests: SharedFlow<String> = _permissionRequests.asSharedFlow()

    private var unknownCount = 0
    private var lastText = ""
    private var lastTime = 0L
    private var lastFromVoice = false
    private var token = 0

    // ---------- listening ----------

    fun startListening() {
        if (_ui.value.state == AssistantState.LISTENING) return
        if (!PermissionManager.hasMic(app)) {
            report("برای شنیدن فرمان، مجوز میکروفون لازم است.")
            _permissionRequests.tryEmit(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (!speech.isAvailable()) {
            _ui.update {
                it.copy(
                    speechAvailable = false,
                    error = "سرویس تشخیص گفتار در این دستگاه در دسترس نیست (برنامه Google یا سرویس گفتار لازم است). می‌توانی فرمان را تایپ کنی."
                )
            }
            return
        }
        token++
        tts.stop()
        _ui.update { it.copy(state = AssistantState.LISTENING, partial = "", error = null, speechAvailable = true) }
        speech.start(prefs.settings.value.language)
    }

    fun stopListening() {
        if (_ui.value.state == AssistantState.LISTENING) speech.stop()
    }

    override fun onPartial(text: String) {
        _ui.update { it.copy(partial = text) }
    }

    override fun onFinal(alternatives: List<String>) {
        val pending = _ui.value.pending != null
        val preferred = if (pending) {
            alternatives.firstOrNull { parser.confirmation(it) != CommandParser.Confirmation.NONE }
        } else {
            alternatives.firstOrNull { parser.parse(it) !is Command.Unknown }
        }
        val best = preferred ?: alternatives.first()
        submitText(best, fromVoice = true)
    }

    override fun onFailure(message: String) {
        _ui.update { it.copy(state = AssistantState.READY, partial = "", error = message) }
    }

    fun report(message: String) {
        _ui.update { it.copy(error = message) }
    }

    // ---------- commands ----------

    fun submitText(raw: String, fromVoice: Boolean = false) {
        val text = raw.trim()
        if (text.isEmpty()) return
        val now = SystemClock.elapsedRealtime()
        if (text == lastText && now - lastTime < 2500) return // never run the same command twice
        lastText = text
        lastTime = now
        lastFromVoice = fromVoice
        token++
        tts.stop()
        if (!fromVoice) speech.release()
        _ui.update { it.copy(state = AssistantState.PROCESSING, recognized = text, partial = "", error = null) }

        val pending = _ui.value.pending
        if (pending != null) {
            when (parser.confirmation(text)) {
                CommandParser.Confirmation.YES -> { resolvePending(true, text); return }
                CommandParser.Confirmation.NO -> { resolvePending(false, text); return }
                CommandParser.Confirmation.NONE -> _ui.update { it.copy(pending = null) }
            }
        }

        val cmd = parser.parse(text)
        if (cmd is Command.Unknown) {
            handleUnknown(text)
            return
        }
        unknownCount = 0
        _ui.update { it.copy(state = AssistantState.EXECUTING) }
        val result = engine.execute(cmd)
        complete(text, result, relisten = fromVoice && result.pending != null)
    }

    private fun handleUnknown(text: String) {
        unknownCount++
        if (unknownCount == 1) {
            complete(text, ExecResult("متوجه نشدم، دوباره بگو.", false), relisten = lastFromVoice)
        } else {
            unknownCount = 0
            _ui.update { it.copy(state = AssistantState.EXECUTING) }
            complete(text, engine.openChatGpt())
        }
    }

    fun confirmPending() = resolvePending(true, "تأیید")
    fun cancelPending() = resolvePending(false, "لغو")

    private fun resolvePending(yes: Boolean, text: String) {
        val p: PendingAction = _ui.value.pending ?: return
        _ui.update { it.copy(pending = null, state = AssistantState.EXECUTING, recognized = text) }
        val result = if (yes) engine.confirm(p) else ExecResult("باشه، لغو شد.", true)
        complete(text, result)
    }

    private fun complete(text: String, r: ExecResult, relisten: Boolean = false) {
        val history = if (prefs.settings.value.saveHistory) {
            store.add(HistoryItem(text, r.message, System.currentTimeMillis()))
        } else {
            _ui.value.history
        }
        _ui.update {
            it.copy(state = AssistantState.EXECUTING, reply = r.message, pending = r.pending, history = history)
        }
        r.needsPermission?.let { _permissionRequests.tryEmit(it) }

        val myToken = ++token
        val done = { main.post { onSpoken(myToken, relisten) }; Unit }
        if (prefs.settings.value.replyMode == ReplyMode.TEXT_ONLY) done() else tts.speak(r.message, done)
    }

    private fun onSpoken(myToken: Int, relisten: Boolean) {
        if (myToken != token || _ui.value.state != AssistantState.EXECUTING) return
        _ui.update { it.copy(state = AssistantState.READY) }
        if (relisten) startListening()
    }

    // ---------- misc ----------

    fun testVoice() {
        tts.speak("سلام، من پویا هستم. صدای پاسخ من این‌طوری است.") {}
    }

    fun clearHistory() {
        store.clear()
        _ui.update { it.copy(history = emptyList()) }
    }

    fun dismissError() {
        _ui.update { it.copy(error = null) }
    }
}
