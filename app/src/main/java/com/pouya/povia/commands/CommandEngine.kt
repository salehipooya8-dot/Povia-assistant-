package com.pouya.povia.commands

import android.Manifest
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.provider.MediaStore
import com.pouya.povia.data.Command
import com.pouya.povia.data.ExecResult
import com.pouya.povia.data.PendingAction
import com.pouya.povia.data.SettingsTarget
import com.pouya.povia.utils.PermissionManager
import com.pouya.povia.utils.startSafely

/**
 * Executes only whitelisted commands. No shell, no arbitrary code, no hidden actions.
 * Calls are never placed without an explicit user confirmation.
 */
class CommandEngine(private val ctx: Context) {
    private val launcher = AppLauncher(ctx)
    private val settings = SettingsManager(ctx)
    private val flashlight = FlashlightController(ctx)
    private val contacts = ContactFinder(ctx)
    private val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun execute(cmd: Command): ExecResult = try {
        run(cmd)
    } catch (e: Exception) {
        ExecResult("اجرای فرمان با خطا روبه‌رو شد. دوباره تلاش کن.", false)
    }

    private fun run(cmd: Command): ExecResult = when (cmd) {
        is Command.OpenApp -> {
            val app = launcher.find(cmd.name)
            when {
                app == null -> ExecResult("برنامه‌ای به نام «${cmd.name}» پیدا نکردم.", false)
                launcher.launch(app) -> ExecResult("«${app.label}» باز شد.", true)
                else -> ExecResult("نتوانستم «${app.label}» را باز کنم.", false)
            }
        }

        is Command.OpenSettings -> {
            if (settings.open(cmd.target)) {
                val note = if (cmd.target == SettingsTarget.WIFI || cmd.target == SettingsTarget.BLUETOOTH) {
                    " اندروید اجازه نمی‌دهد برنامه‌ها آن را مستقیم روشن یا خاموش کنند؛ از همین صفحه انجامش بده."
                } else ""
                ExecResult("${settings.label(cmd.target)} باز شد.$note", true)
            } else {
                ExecResult("نتوانستم ${settings.label(cmd.target)} را باز کنم.", false)
            }
        }

        Command.VolumeUp -> changeVolume(AudioManager.ADJUST_RAISE)
        Command.VolumeDown -> changeVolume(AudioManager.ADJUST_LOWER)

        Command.OpenCamera -> startOrFail(
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "دوربین باز شد.", "برنامه دوربین پیدا نشد."
        )

        Command.OpenGallery -> {
            val i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY)
            if (ctx.startSafely(i)) ExecResult("گالری باز شد.", true) else {
                val app = launcher.find("gallery") ?: launcher.find("photos")
                if (app != null && launcher.launch(app)) ExecResult("گالری باز شد.", true)
                else ExecResult("برنامه گالری پیدا نشد.", false)
            }
        }

        Command.OpenCalculator -> {
            val i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
            if (ctx.startSafely(i)) ExecResult("ماشین‌حساب باز شد.", true) else {
                val app = launcher.find("calculator") ?: launcher.find("ماشین حساب")
                if (app != null && launcher.launch(app)) ExecResult("ماشین‌حساب باز شد.", true)
                else ExecResult("برنامه ماشین‌حساب پیدا نشد.", false)
            }
        }

        is Command.Flashlight -> when {
            !flashlight.isSupported -> ExecResult("این دستگاه چراغ‌قوه ندارد.", false)
            flashlight.set(cmd.on) ->
                ExecResult(if (cmd.on) "چراغ‌قوه روشن شد." else "چراغ‌قوه خاموش شد.", true)
            else -> ExecResult("چراغ‌قوه در دسترس نیست؛ شاید دوربین در حال استفاده است.", false)
        }

        is Command.Call -> {
            if (!PermissionManager.hasContacts(ctx)) {
                ExecResult(
                    "برای پیدا کردن مخاطب، مجوز مخاطبین لازم است.", false,
                    needsPermission = Manifest.permission.READ_CONTACTS
                )
            } else {
                val m = contacts.find(cmd.contactName)
                if (m == null) ExecResult("مخاطبی با نام «${cmd.contactName}» پیدا نکردم.", false)
                else ExecResult(
                    "با ${m.name} تماس بگیرم؟ بگو «بله» یا «لغو».", true,
                    pending = PendingAction.Call(m.name, m.number)
                )
            }
        }

        Command.Unknown -> ExecResult("متوجه نشدم، دوباره بگو.", false)
    }

    /** Runs a user-confirmed action. */
    fun confirm(action: PendingAction): ExecResult = when (action) {
        is PendingAction.Call -> {
            val uri = Uri.fromParts("tel", action.number, null)
            if (PermissionManager.hasCallPhone(ctx)) {
                if (ctx.startSafely(Intent(Intent.ACTION_CALL, uri))) ExecResult("در حال تماس با ${action.name}.", true)
                else ExecResult("تماس برقرار نشد.", false)
            } else {
                if (ctx.startSafely(Intent(Intent.ACTION_DIAL, uri)))
                    ExecResult("شماره‌گیر با شماره ${action.name} باز شد؛ دکمه تماس را بزن.", true)
                else ExecResult("شماره‌گیر پیدا نشد.", false)
            }
        }
    }

    fun openChatGpt(): ExecResult =
        if (launcher.launchPackage(CHATGPT_PACKAGE)) ExecResult("ChatGPT باز شد.", true)
        else ExecResult("متوجه نشدم و برنامه ChatGPT هم روی گوشی نصب نیست.", false)

    private fun changeVolume(direction: Int): ExecResult {
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
        val cur = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val word = if (direction == AudioManager.ADJUST_RAISE) "زیاد" else "کم"
        return ExecResult("صدای رسانه $word شد؛ الان $cur از $max است.", true)
    }

    private fun startOrFail(intent: Intent, ok: String, fail: String): ExecResult =
        if (ctx.startSafely(intent)) ExecResult(ok, true) else ExecResult(fail, false)

    companion object {
        const val CHATGPT_PACKAGE = "com.openai.chatgpt"
    }
}
