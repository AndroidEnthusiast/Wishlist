package com.wishlist.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Messages written offline are sent later (owner, 6 December 2026, the experience review: "Send them later"). A
 * message shows in the chat at once with a small clock and waits here, on the phone, until it can go: when the chat
 * asks for news, on the app's start and in the background check (Sync.catchUp), so also after the app was closed.
 * When it can't be sent while there is a connection (no longer friends, the server said no), it shows a red "Not
 * sent"; a tap offers Try again or Delete. Photos are not kept here: they are uploaded first and say so when offline.
 *
 * Nothing is kept in memory here: the chat's state holder (ChatModel) reads [shown] after every change.
 */
object ChatOutbox {
    data class Item(val lid: Long, val peer: String, val body: String, val at: Long, val failed: Boolean)

    const val WAITING = "waiting"
    const val FAILED = "failed"
    private const val KEY = "chat_outbox"
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    fun read(c: Context): List<Item> = try {
        val a = JSONArray(prefs(c).getString(KEY, "[]"))
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Item(o.getLong("lid"), o.getString("peer"), o.getString("body"), o.getLong("at"), o.optBoolean("failed"))
        }
    } catch (e: JSONException) {
        Crash.report(e); emptyList()
    }

    private fun write(c: Context, items: List<Item>) {
        val a = JSONArray()
        items.forEach { a.put(JSONObject().put("lid", it.lid).put("peer", it.peer).put("body", it.body).put("at", it.at).put("failed", it.failed)) }
        prefs(c).edit().putString(KEY, a.toString()).apply()
    }

    /** Keeps [content] for [peer]: a local id below zero, so it never clashes with the server's ids. */
    @Synchronized
    fun add(c: Context, peer: String, content: ChatContent): Item {
        val now = System.currentTimeMillis()
        val lid = -(read(c).maxOfOrNull { -it.lid }?.coerceAtLeast(now)?.plus(1) ?: now)
        val item = Item(lid, peer, Chat.plain(content), now, failed = false)
        write(c, read(c) + item)
        return item
    }

    @Synchronized fun remove(c: Context, lid: Long) = write(c, read(c).filter { it.lid != lid })

    @Synchronized private fun setFailed(c: Context, lid: Long, failed: Boolean) =
        write(c, read(c).map { if (it.lid == lid) it.copy(failed = failed) else it })

    /** What the chat with [peer] shows after its own messages: waiting ones with a clock, failed ones "Not sent". */
    fun shown(c: Context, peer: String): List<ChatMessage> = read(c).filter { it.peer == peer }.map {
        ChatMessage(it.lid, true, Chat.parse(it.body), it.at, false, state = if (it.failed) FAILED else WAITING)
    }

    /** The server call (a seam for the checks). */
    internal var send: suspend (Context, String, ChatContent) -> ChatMessage = { c, peer, content -> Chat.send(c, peer, content) }
    internal var online: (Context) -> Boolean = { isOnline(it) }

    /**
     * Sends one waiting message. Returns it as the server stored it, or null: offline it keeps waiting; with a
     * connection, a refusal marks it "Not sent".
     */
    suspend fun sendOne(c: Context, item: Item): ChatMessage? = try {
        val m = send(c, item.peer, Chat.parse(item.body))
        remove(c, item.lid)
        m
    } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        if (online(c)) { Crash.report(e); setFailed(c, item.lid, true) }
        null
    }

    /** Try again ("Not sent" › Try again): waiting again, then one go. */
    suspend fun retry(c: Context, lid: Long): ChatMessage? {
        setFailed(c, lid, false)
        return read(c).firstOrNull { it.lid == lid }?.let { sendOne(c, it) }
    }

    /** Every waiting message (of [peer], or of every chat), oldest first. Returns the ones that went. */
    suspend fun flush(c: Context, peer: String? = null): List<ChatMessage> =
        read(c).filter { !it.failed && (peer == null || it.peer == peer) }.sortedBy { it.at }.mapNotNull { sendOne(c, it) }
}
