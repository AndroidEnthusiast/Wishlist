package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/*
 * "Add to my wishlist" (owner, 18 November 2026): in the ⋮ of someone else's wish (a friend's list, a group member's,
 * a gift exchange's or a collab wishlist's), copy it straight into one of your own lists: a small list picker, then
 * "Added to …" with Undo. Only what describes the thing comes along (link, name, photo, price, currency); never their
 * note, size, quantity, "Love this", reservations or reactions. A new wish of yours with its own id.
 */
object AddToMine {
    /** The wish whose list picker is open. */
    var asking by mutableStateOf<Wish?>(null)
    /** What was just added (the list and the new wish), for the message with Undo. */
    var done by mutableStateOf<Pair<String, Long>?>(null)

    fun ask(w: Wish) { asking = w }

    /** Your copy of [w]: a new id, only what describes the thing, an online photo only (a phone file of theirs isn't yours). */
    fun copyOf(w: Wish, id: Long): Wish = Wish(
        id = id, url = w.url, title = w.title, desc = "",
        image = w.image.takeIf { it.startsWith("https://") || it.startsWith("http://") }.orEmpty(),
        price = w.price, oldPrice = null, currency = w.currency, category = ""
    )

    fun add(c: Context, listId: String, w: Wish): Long {
        val taken = Repo.allMine(c).flatMap { it.wishes }.map { it.id }.toSet() + Repo.myBin.map { it.id }
        var id = System.currentTimeMillis()
        while (id in taken) id++
        val mine = copyOf(w, id)
        Repo.updateMine(c, listId) { ws -> listOf(mine) + ws }
        mine.price?.let { History.record(c, id, it) }
        return id
    }

    fun undo(c: Context, listId: String, id: Long) {
        if (listId in Repo.mineIds) Repo.updateMine(c, listId) { ws -> ws.filter { it.id != id } }
    }
}
