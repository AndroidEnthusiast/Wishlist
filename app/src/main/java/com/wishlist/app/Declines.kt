package com.wishlist.app

import android.content.Context

/**
 * "No thanks" to a wishlist group or gift exchange invitation also works offline (owner, 6 December 2026, the
 * experience review: "Send it later"). The invitation goes at once and never comes back: it is kept here ("g:<group>"
 * or "x:<exchange>") until the server has it, and every list of invitations leaves these out. Sent again on the app's
 * start and in the background check (Sync.catchUp); before, an offline "No thanks" failed without a word.
 */
object PendingDeclines {
    private const val KEY = "decline_pending"
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    fun all(c: Context): Set<String> = prefs(c).getStringSet(KEY, emptySet()).orEmpty()
    fun has(c: Context, key: String) = key in all(c)

    @Synchronized fun add(c: Context, key: String) { prefs(c).edit().putStringSet(KEY, all(c) + key).apply() }
    @Synchronized fun done(c: Context, key: String) { prefs(c).edit().putStringSet(KEY, all(c) - key).apply() }

    /** The server calls (a seam for the checks). */
    internal var send: suspend (Context, String) -> Unit = { c, key ->
        when {
            key.startsWith("g:") -> Cloud.rpc("wl_gr_decline", Groups.base(c).put("p_group", key.removePrefix("g:")))
            key.startsWith("x:") -> Cloud.rpc("wl_gx_decline", Exchanges.base(c).put("p_gx", key.removePrefix("x:")))
        }
    }

    /** Sends one "No thanks" now; offline it stays for [retry]. True when the server has it. */
    suspend fun trySend(c: Context, key: String): Boolean = try {
        send(c, key)
        done(c, key)
        true
    } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        false
    }

    suspend fun retry(c: Context) { for (k in all(c)) trySend(c, k) }
}
