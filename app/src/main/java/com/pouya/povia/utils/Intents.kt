package com.pouya.povia.utils

import android.app.Activity
import android.content.Context
import android.content.Intent

/** Starts an activity and returns false instead of crashing when nothing can handle the intent. */
fun Context.startSafely(intent: Intent): Boolean = try {
    if (this !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
    true
} catch (e: Exception) {
    false
}
