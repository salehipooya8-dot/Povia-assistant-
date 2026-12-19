package com.pouya.povia.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Stores only command text and reply text (no phone numbers). Newest first, max 30 items. */
class ChatStore(context: Context) {
    private val sp = context.getSharedPreferences("povia_history", Context.MODE_PRIVATE)

    fun load(): List<HistoryItem> = try {
        val arr = JSONArray(sp.getString("items", "[]") ?: "[]")
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            HistoryItem(o.getString("c"), o.getString("r"), o.getLong("t"))
        }
    } catch (e: Exception) {
        emptyList()
    }

    fun add(item: HistoryItem): List<HistoryItem> {
        val list = (listOf(item) + load()).take(MAX)
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("c", it.command).put("r", it.reply).put("t", it.time))
        }
        sp.edit().putString("items", arr.toString()).apply()
        return list
    }

    fun clear() {
        sp.edit().remove("items").apply()
    }

    companion object {
        private const val MAX = 30
    }
}
