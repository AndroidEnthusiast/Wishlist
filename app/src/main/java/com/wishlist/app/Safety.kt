package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/**
 * Block and report (ROADMAP S4.8; owner, 12 November 2026; supabase-privacy.sql). Both are in a chat's menu and in a
 * friend's menu (next to Unfriend), nowhere else.
 *  - Block: no longer friends, no friend requests from them, the chat hidden for you; they aren't told. Profile >
 *    Blocked people undoes it (entering their friend code again does too).
 *  - Report: a reason, a note of at least 5 characters (spaces don't count), and the last 20 messages of your chat,
 *    unlocked on this phone (the pop-up says so). The owner reads reports in Supabase.
 */
object Safety {
    data class Blocked(val id: String, val name: String)

    var blocked by mutableStateOf<List<Blocked>>(emptyList())

    /** A note counts from 5 characters, spaces and line breaks not counted (owner, 12 November 2026). */
    fun noteOk(note: String): Boolean = note.count { !it.isWhitespace() } >= 5 && note.length <= 2000

    suspend fun block(c: Context, id: String) {
        val a = Friends.auth(c) ?: throw CloudException("no profile")
        Cloud.rpc("wl_block", a.put("p_other", id))
        Friends.refresh(c)
        try { Chat.refresh(c) } catch (e: Exception) {}
        loadBlocked(c)
    }

    suspend fun unblock(c: Context, id: String) {
        val a = Friends.auth(c) ?: throw CloudException("no profile")
        Cloud.rpc("wl_unblock", a.put("p_other", id))
        loadBlocked(c)
    }

    suspend fun loadBlocked(c: Context) {
        val a = Friends.auth(c) ?: return
        val arr = try { JSONArray(Cloud.rpc("wl_blocked_list", a)) } catch (e: Exception) { return }
        blocked = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { Blocked(it.optString("id"), it.optString("name")) } }
    }

    /** The last 20 messages of the chat with [id], as this phone reads them (empty when there is no chat). */
    suspend fun lastMessages(c: Context, id: String): JSONArray {
        val a = JSONArray()
        val msgs = try { Chat.messages(c, id, 0L) } catch (e: Exception) { emptyList() }
        for (m in msgs.takeLast(20)) a.put(
            JSONObject().put("mine", m.mine).put("at", m.at).put("text", Chat.preview(m.content).take(1500))
        )
        return a
    }

    suspend fun report(c: Context, id: String, reason: String, note: String) {
        val a = Friends.auth(c) ?: throw CloudException("no profile")
        Cloud.rpc(
            "wl_report",
            a.put("p_other", id).put("p_reason", reason).put("p_note", note.trim()).put("p_messages", lastMessages(c, id))
        )
    }
}
