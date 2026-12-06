package com.wishlist.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * A list of yours deleted while offline still goes online later (owner, 6 December 2026, the experience review:
 * "Finish it later"). Before, a failed take-offline was swallowed and friends kept seeing the deleted list for good.
 * Now the list goes from the phone at once, and what is still online (its code, key and pictures) is kept here and
 * taken offline the next time there is a connection: on the app's start and in the background check (Sync.catchUp).
 */
object PendingUnpublish {
    data class Item(val code: String, val token: String, val photos: Set<String>)

    private const val KEY = "unpublish_pending"
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    fun read(c: Context): List<Item> = try {
        val a = JSONArray(prefs(c).getString(KEY, "[]"))
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val ps = o.optJSONArray("photos")
            Item(o.getString("code"), o.getString("token"), ps?.let { p -> (0 until p.length()).map { p.getString(it) }.toSet() }.orEmpty())
        }
    } catch (e: JSONException) {
        Crash.report(e); emptyList()
    }

    private fun write(c: Context, items: List<Item>) {
        val a = JSONArray()
        items.forEach { a.put(JSONObject().put("code", it.code).put("token", it.token).put("photos", JSONArray(it.photos.toList()))) }
        prefs(c).edit().putString(KEY, a.toString()).apply()
    }

    @Synchronized
    fun add(c: Context, item: Item) = write(c, read(c).filter { it.code != item.code } + item)

    @Synchronized
    private fun done(c: Context, code: String) = write(c, read(c).filter { it.code != code })

    /** Tries every list still waiting; each one that went offline leaves the queue. Errors keep it for next time. */
    suspend fun retry(c: Context) {
        for (it in read(c)) {
            try {
                Sync.unpublishStored(MineData("", "", "", emptyList(), emptyList(), it.code, it.token, it.photos))
                MineSync.forget(c, it.code)
                done(c, it.code)
            } catch (e: Exception) {
                // Still offline (or the server is away): it stays in the queue for the next try.
                if (e is kotlinx.coroutines.CancellationException) throw e
            }
        }
    }
}

/**
 * Takes your list [d] offline before it is deleted from the phone; without a connection it is remembered and taken
 * offline later ([PendingUnpublish]). Never throws: the delete on the phone always goes ahead.
 */
suspend fun Sync.dropOnline(c: Context, d: MineData) {
    val code = d.code ?: return
    val token = d.token ?: return
    try {
        unpublishStored(d)
        MineSync.forget(c, code)
    } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        PendingUnpublish.add(c, PendingUnpublish.Item(code, token, d.photos))
    }
}
