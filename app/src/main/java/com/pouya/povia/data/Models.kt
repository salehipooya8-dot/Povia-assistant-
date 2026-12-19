package com.pouya.povia.data

enum class AssistantState { READY, LISTENING, PROCESSING, EXECUTING }

enum class ReplyMode { VOICE_AND_TEXT, TEXT_ONLY, VOICE_ONLY }

enum class SettingsTarget { WIFI, BLUETOOTH, SOUND, DISPLAY, LOCATION, BATTERY, APPS, GENERAL }

sealed interface Command {
    data class OpenApp(val name: String) : Command
    data class OpenSettings(val target: SettingsTarget) : Command
    data object VolumeUp : Command
    data object VolumeDown : Command
    data object OpenCamera : Command
    data object OpenGallery : Command
    data object OpenCalculator : Command
    data class Flashlight(val on: Boolean) : Command
    data class Call(val contactName: String) : Command
    data object Unknown : Command
}

sealed interface PendingAction {
    data class Call(val name: String, val number: String) : PendingAction
}

data class ExecResult(
    val message: String,
    val success: Boolean,
    val pending: PendingAction? = null,
    val needsPermission: String? = null
)

data class HistoryItem(val command: String, val reply: String, val time: Long)

data class AppSettings(
    val language: String = "fa-IR",
    val ttsVolume: Float = 1f,
    val ttsRate: Float = 0.95f,
    val replyMode: ReplyMode = ReplyMode.VOICE_AND_TEXT,
    val saveHistory: Boolean = true
)

data class UiState(
    val state: AssistantState = AssistantState.READY,
    val recognized: String = "",
    val partial: String = "",
    val reply: String = "",
    val error: String? = null,
    val pending: PendingAction? = null,
    val history: List<HistoryItem> = emptyList(),
    val speechAvailable: Boolean = true
)
