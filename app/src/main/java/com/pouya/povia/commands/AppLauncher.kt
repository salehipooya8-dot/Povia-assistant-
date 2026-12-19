package com.pouya.povia.commands

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.pouya.povia.utils.TextUtils
import com.pouya.povia.utils.startSafely

class AppLauncher(private val ctx: Context) {

    data class AppInfo(val label: String, val norm: String, val pkg: String)

    private val aliases: Map<String, List<String>> = mapOf(
        "تلگرام" to listOf("telegram"),
        "واتساپ" to listOf("whatsapp"),
        "واتس اپ" to listOf("whatsapp"),
        "واتساب" to listOf("whatsapp"),
        "اینستاگرام" to listOf("instagram"),
        "اینستا" to listOf("instagram"),
        "کروم" to listOf("chrome"),
        "مرورگر" to listOf("chrome", "browser"),
        "یوتیوب" to listOf("youtube"),
        "جیمیل" to listOf("gmail"),
        "نقشه" to listOf("maps"),
        "گوگل مپ" to listOf("maps"),
        "مپ" to listOf("maps"),
        "گوگل" to listOf("google"),
        "پیامک" to listOf("messaging", "messages", "mms"),
        "پیام ها" to listOf("messaging", "messages", "mms"),
        "مخاطبین" to listOf("contacts"),
        "ساعت" to listOf("clock"),
        "تقویم" to listOf("calendar"),
        "اسپاتیفای" to listOf("spotify"),
        "پلی استور" to listOf("vending", "play store"),
        "ایتا" to listOf("eitaa"),
        "روبیکا" to listOf("rubika"),
        "بله" to listOf("bale"),
        "سروش" to listOf("soroush"),
        "اسنپ" to listOf("snapp"),
        "دیوار" to listOf("divar"),
        "بلد" to listOf("balad"),
        "شماره گیر" to listOf("dialer"),
        "تلفن" to listOf("dialer"),
        "چت جی پی تی" to listOf("chatgpt")
    )

    @Suppress("DEPRECATION")
    fun installedApps(): List<AppInfo> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            pm.queryIntentActivities(intent, 0)
        }
        return list.map {
            val label = it.loadLabel(pm).toString()
            AppInfo(label, TextUtils.normalize(label), it.activityInfo.packageName)
        }.distinctBy { it.pkg }
    }

    /** Best match by label (Persian/English), alias or package name. */
    fun find(query: String): AppInfo? {
        val q = TextUtils.normalize(query)
        if (q.isBlank()) return null
        val keys = buildList {
            add(q)
            aliases[q]?.let { addAll(it) }
        }
        var best: AppInfo? = null
        var bestScore = 0
        for (app in installedApps()) {
            var score = 0
            for (k in keys) {
                val s = when {
                    app.norm == k -> 100
                    app.norm.startsWith(k) -> 80
                    app.norm.contains(k) -> 60
                    k.length >= 4 && k.all { it.code < 128 } && app.pkg.lowercase().contains(k.replace(" ", "")) -> 50
                    app.norm.length >= 3 && k.contains(app.norm) -> 40
                    else -> 0
                }
                if (s > score) score = s
            }
            if (score > bestScore) {
                bestScore = score
                best = app
            }
        }
        return best
    }

    fun launch(app: AppInfo): Boolean = launchPackage(app.pkg)

    fun launchPackage(pkg: String): Boolean {
        val intent = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return ctx.startSafely(intent)
    }

    fun isInstalled(pkg: String): Boolean = ctx.packageManager.getLaunchIntentForPackage(pkg) != null
}
