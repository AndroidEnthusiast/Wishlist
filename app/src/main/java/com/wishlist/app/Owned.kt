package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * "Mark as received" and "Mark as bought": the wish (every copy of it) leaves your lists for Bought & received at once,
 * and the main screen says so with Undo ([OwnedHost]). With a saving the message says it in plain words (owner,
 * 23 December 2026: the "Got it!" stamp of 24 November and the pink piggy bank of 1 December went).
 */
object ReceivedFlow {
    /** What just moved: the wishes, for Undo, and what was saved on them ("€65.00"), if anything. */
    class Moved(val ids: List<Long>, val saved: String? = null)

    var moved by mutableStateOf<Moved?>(null)
        private set

    /** Says that [ids] moved, with Undo. */
    fun tell(ids: Collection<Long>, saved: String? = null) { if (ids.isNotEmpty()) moved = Moved(ids.toList(), saved) }

    /** A wish of the list that is open. */
    fun receive(c: Context, w: Wish) {
        if (Repo.hasCopies(w.id)) Repo.receiveEverywhere(c, w.id) else Repo.receive(c, Repo.openMine, setOf(w.id))
        tell(listOf(w.id))
    }

    /** A wish from All your wishes (on one or more lists). */
    fun everywhere(c: Context, id: Long) {
        Repo.receiveEverywhere(c, id)
        tell(listOf(id))
    }

    /** The wish being asked "What did you pay?" (Bought.kt), and whether it comes from All your wishes (every copy). */
    var asking by mutableStateOf<Pair<Wish, Boolean>?>(null)
        private set

    fun ask(w: Wish, everywhere: Boolean = false) { asking = w to everywhere }

    fun cancel() { asking = null }

    fun save(c: Context, typed: String) {
        val (w, all) = asking ?: return
        asking = null
        val paid = paidOnSave(w, typed)
        if (all || Repo.hasCopies(w.id)) Repo.receiveEverywhere(c, w.id, paid) else Repo.receive(c, Repo.openMine, setOf(w.id), paid)
        tell(listOf(w.id), savedNow(listOf(w), mapOf(w.id to paid)))
    }

    /** Back on their lists (the original's list; copies don't come back). */
    fun undo(c: Context) {
        val m = moved ?: return
        moved = null
        for (id in m.ids) Repo.unreceive(c, id)
    }

    fun done() {
        moved = null
    }
}
