package com.pouya.povia.commands

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.pouya.povia.data.SettingsTarget
import com.pouya.povia.utils.startSafely

/** Opens system settings screens. Android does not let apps toggle Wi-Fi/Bluetooth directly. */
class SettingsManager(private val ctx: Context) {

    fun open(target: SettingsTarget): Boolean {
        val action = when (target) {
            SettingsTarget.WIFI -> Settings.ACTION_WIFI_SETTINGS
            SettingsTarget.BLUETOOTH -> Settings.ACTION_BLUETOOTH_SETTINGS
            SettingsTarget.SOUND -> Settings.ACTION_SOUND_SETTINGS
            SettingsTarget.DISPLAY -> Settings.ACTION_DISPLAY_SETTINGS
            SettingsTarget.LOCATION -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            SettingsTarget.BATTERY -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            SettingsTarget.APPS -> Settings.ACTION_APPLICATION_SETTINGS
            SettingsTarget.GENERAL -> Settings.ACTION_SETTINGS
        }
        return ctx.startSafely(Intent(action)) ||
            (target != SettingsTarget.GENERAL && ctx.startSafely(Intent(Settings.ACTION_SETTINGS)))
    }

    fun label(target: SettingsTarget): String = when (target) {
        SettingsTarget.WIFI -> "تنظیمات وای‌فای"
        SettingsTarget.BLUETOOTH -> "تنظیمات بلوتوث"
        SettingsTarget.SOUND -> "تنظیمات صدا"
        SettingsTarget.DISPLAY -> "تنظیمات صفحه‌نمایش"
        SettingsTarget.LOCATION -> "تنظیمات موقعیت مکانی"
        SettingsTarget.BATTERY -> "تنظیمات باتری"
        SettingsTarget.APPS -> "تنظیمات برنامه‌ها"
        SettingsTarget.GENERAL -> "تنظیمات گوشی"
    }
}
