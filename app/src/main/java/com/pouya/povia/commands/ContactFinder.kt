package com.pouya.povia.commands

import android.content.Context
import android.provider.ContactsContract
import com.pouya.povia.utils.PermissionManager
import com.pouya.povia.utils.TextUtils

data class ContactMatch(val name: String, val number: String)

class ContactFinder(private val ctx: Context) {

    fun find(query: String): ContactMatch? {
        if (!PermissionManager.hasContacts(ctx)) return null
        val q = TextUtils.normalize(query)
        if (q.isBlank()) return null
        val words = q.split(" ")
        var best: ContactMatch? = null
        var bestScore = 0
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        ctx.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI, projection, null, null, null
        )?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(0) ?: continue
                val number = c.getString(1) ?: continue
                val n = TextUtils.normalize(name)
                val score = when {
                    n == q -> 4
                    n.startsWith(q) -> 3
                    n.contains(q) -> 2
                    words.all { n.contains(it) } -> 1
                    else -> 0
                }
                if (score > bestScore) {
                    bestScore = score
                    best = ContactMatch(name, number)
                }
            }
        }
        return best
    }
}
