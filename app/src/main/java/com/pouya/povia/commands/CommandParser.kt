package com.pouya.povia.commands

import com.pouya.povia.data.Command
import com.pouya.povia.data.SettingsTarget
import com.pouya.povia.utils.TextUtils

/** Turns free text (Persian or English) into one of the whitelisted [Command]s. */
class CommandParser {

    enum class Confirmation { YES, NO, NONE }

    private val ignored = setOf(
        "پویا", "پوویا", "پوییا", "povia", "poya", "pouya", "هی", "hey", "لطفا", "please"
    )
    private val fillers = setOf(
        "باز", "بازکن", "کن", "اجرا", "اجراکن", "را", "رو", "برنامه", "ی", "اپلیکیشن", "اپ",
        "app", "open", "launch", "start", "run", "برو", "به", "بزن", "بکن", "the", "my"
    )
    private val yesWords = setOf(
        "بله", "اره", "باشه", "تایید", "تأیید", "تاییدمیکنم", "بزن", "yes", "ok", "okay", "sure"
    )
    private val noWords = setOf(
        "نه", "نخیر", "لغو", "کنسل", "بیخیال", "نکن", "نمیخوام", "no", "cancel", "stop"
    )

    private val callPatterns = listOf(
        Regex("^(?:(?:با|به) )?(.+?) (?:تماس بگیر|زنگ بزن|تلفن بزن)(?:ید)?$"),
        Regex("^تماس (?:با )?(.+?) بگیر(?:ید)?$"),
        Regex("^(?:call|dial|phone) (.+)$")
    )

    fun confirmation(text: String): Confirmation {
        val words = TextUtils.normalize(text).split(" ").filter { it.isNotBlank() }
        if (words.any { it in noWords }) return Confirmation.NO
        if (words.any { it in yesWords }) return Confirmation.YES
        return Confirmation.NONE
    }

    fun parse(raw: String): Command {
        val tokens = TextUtils.normalize(raw).split(" ").filter { it.isNotBlank() && it !in ignored }
        if (tokens.isEmpty()) return Command.Unknown
        val t = tokens.joinToString(" ")
        val c = t.replace(" ", "")

        parseCall(t)?.let { return it }

        if (has(c, "چراغقوه", "flashlight", "torch", "فلش")) {
            return Command.Flashlight(on = !has(c, "خاموش", "off", "غیرفعال"))
        }

        if (has(c, "تنظیم", "setting") ||
            has(c, "وایفای", "wifi", "بلوتوث", "bluetooth", "موقعیتمکانی", "لوکیشن", "location", "باتری", "battery")
        ) {
            return Command.OpenSettings(target(c))
        }

        if (has(c, "صدا", "volume", "ولوم", "صوت")) {
            val up = has(c, "زیاد", "بالا", "افزایش", "بلند", "up", "increase", "raise", "louder")
            val down = has(c, "کم", "کاهش", "پایین", "down", "decrease", "lower", "quieter", "آهسته")
            if (up && !down) return Command.VolumeUp
            if (down && !up) return Command.VolumeDown
        }

        if (has(c, "دوربین", "camera")) return Command.OpenCamera
        if (has(c, "گالری", "gallery")) return Command.OpenGallery
        if (has(c, "ماشینحساب", "calculator", "کالکولیتور")) return Command.OpenCalculator

        val hasOpenVerb = has(c, "باز", "اجرا", "open", "launch", "برو", "start") || tokens.contains("run")
        if (hasOpenVerb) {
            val name = tokens.filter { it !in fillers }.joinToString(" ")
            if (name.isNotBlank()) return Command.OpenApp(name)
        }
        return Command.Unknown
    }

    private fun parseCall(t: String): Command? {
        for (re in callPatterns) {
            val m = re.find(t) ?: continue
            val name = m.groupValues[1].split(" ").filter { it !in setOf("رو", "را") }.joinToString(" ").trim()
            if (name.isNotBlank()) return Command.Call(name)
        }
        return null
    }

    private fun target(c: String): SettingsTarget = when {
        has(c, "وایفای", "wifi") -> SettingsTarget.WIFI
        has(c, "بلوتوث", "bluetooth") -> SettingsTarget.BLUETOOTH
        has(c, "صدا", "sound", "volume", "زنگ") -> SettingsTarget.SOUND
        has(c, "نمایش", "صفحه", "display", "screen", "روشنایی", "brightness") -> SettingsTarget.DISPLAY
        has(c, "موقعیت", "لوکیشن", "location", "gps") -> SettingsTarget.LOCATION
        has(c, "باتری", "battery") -> SettingsTarget.BATTERY
        has(c, "برنامه", "اپ", "apps", "application") -> SettingsTarget.APPS
        else -> SettingsTarget.GENERAL
    }

    private fun has(c: String, vararg keys: String) = keys.any { c.contains(it) }
}
