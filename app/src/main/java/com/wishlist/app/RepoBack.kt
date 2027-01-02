package com.wishlist.app

import android.content.Context

/*
 * Putting things back from the bin and from Bought and received (owner, 2 January 2027), with an Undo that brings them
 * there again. A part of Repo, next to RepoBin.kt.
 */

/** A deleted wishlist whose wishes are still in the bin: put back whole in one tap. */
data class GoneList(val id: String, val name: String, val wishes: List<Wish>)

/** The deleted wishlists in the bin, the last one first. */
fun Repo.goneLists(): List<GoneList> = myBin.filter { it.recv == 0L }.groupBy { OwnBin.binOwner[it.id] }
    .mapNotNull { (o, ws) -> if (o == null || o in mineIds) null else OwnBin.goneNames[o]?.let { GoneList(o, it.ifBlank { "Wishlist" }, ws) } }
    .sortedByDescending { it.wishes.maxOf { w -> w.bin } }

/** Remembers the description of a wishlist that is being deleted ([goneId]: its name in the bin). */
internal fun Repo.keepAbout(c: Context, goneId: String, about: String) { if (about.isNotBlank()) prefs(c).edit().putString("about_$goneId", about).apply() }

/** The deleted wishlist is back with its name, its description and its wishes in their own order. Returns its id. */
fun Repo.restoreList(c: Context, g: GoneList): String = synchronized(this) {
    val p = prefs(c)
    val id = createOwnWishlist(c, g.name, p.getString("about_${g.id}", "").orEmpty(), null, emptyList())
    updateMine(c, id) { g.wishes.map { it.copy(bin = 0L, binBy = "") } }
    OwnBin.myBin = myBin.filter { b -> g.wishes.none { it.id == b.id } }
    // What was bought or received from it points to the wishlist again.
    OwnBin.binOwner = (OwnBin.binOwner - g.wishes.map { it.id }.toSet()).mapValues { (_, o) -> if (o == g.id) id else o }
    OwnBin.goneNames = OwnBin.goneNames - g.id
    p.edit().remove("about_${g.id}").apply()
    persist(c)
    OwnLists.mineVersion++
    id
}

/** [w] from the bin or from Bought and received goes on top of your wishlist [listId]. */
fun Repo.putBackOn(c: Context, w: Wish, listId: String): Unit = synchronized(this) {
    OwnBin.myBin = myBin.filter { it.id != w.id }
    OwnBin.binOwner = OwnBin.binOwner - w.id
    changeList(c, listId) { ws -> if (ws.any { it.id == w.id }) ws else listOf(w.copy(bin = 0L, binBy = "", recv = 0L, got = false, paid = null, self = false)) + ws }
}

/** Undo of putting back: [w] goes back to where it was, the bin or Bought and received, as it was there. */
fun Repo.backInBin(c: Context, w: Wish, listId: String): Unit = synchronized(this) {
    OwnBin.myBin = listOf(w) + myBin.filter { it.id != w.id }
    OwnBin.binOwner = OwnBin.binOwner + (w.id to listId)
    changeList(c, listId) { ws -> ws.filter { it.id != w.id } }
}

/** "Delete" on Bought and received: the wish moves to the bin for 30 days. */
fun Repo.receivedToBin(c: Context, id: Long): Unit = synchronized(this) {
    OwnBin.myBin = myBin.map { if (it.id == id) it.copy(bin = System.currentTimeMillis(), recv = 0L, got = false, paid = null, self = false) else it }
    changeList(c, ownerOf(id)) { it }
}

/** The wish as it was on Bought and received (Undo of deleting it there, or of another price). */
fun Repo.putReceived(c: Context, w: Wish): Unit = synchronized(this) {
    OwnBin.myBin = if (myBin.any { it.id == w.id }) myBin.map { if (it.id == w.id) w else it } else listOf(w) + myBin
    changeList(c, ownerOf(w.id)) { it }
}

/** Changes the wishlist [id], and saves it with its part of the bin, also online. */
private fun Repo.changeList(c: Context, id: String, change: (List<Wish>) -> List<Wish>) { if (id in mineIds) updateMine(c, id, change); persist(c) }
