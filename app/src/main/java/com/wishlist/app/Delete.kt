package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Deleting a wish. Every Delete (the red row in a wish's ⋮ sheet, the bin of Gen Z chaos's cards, the selection bar)
 * calls [request] (one wish) or [requestMany] / [requestFrom] (several). The design reset (owner, 3 December 2026;
 * replaces "Delete wish?" of 27 November 2026 and the One-tap delete setting): the wish goes to the bin at once (Bin.kt,
 * 30 days) and "Moved to the bin · Undo" takes it out again. Only a delete that affects other people asks first:
 * a wish on a shared wishlist (everyone on it sees it go, and it may be reserved). On your own lists you never see
 * reservations (surprise, Rule 4), so nothing there asks.
 */
object DeleteFlow {
    /** The question that is open: the wishes it is about (photos and names) and what Delete does. */
    class Ask(val wishes: List<Wish>, internal val run: (Context) -> Unit)

    /** The "Delete wish?" question that is open (shared wishlists only), or null. */
    var asking by mutableStateOf<Ask?>(null)
        private set

    /** The latest delete that can still be undone from the message. */
    var undoable by mutableStateOf<Trashed?>(null)
        private set

    /** Several wishes deleted at once (selected after a long press, owner 7 November 2026), for one Undo. */
    var undoableMany by mutableStateOf<List<Trashed>?>(null)
        private set

    /** Whether deleting from the open list asks first: only on a shared wishlist (it affects the others on it). */
    fun asksFirst(): Boolean = Shared.active != null

    /** Asks first on a shared wishlist; everywhere else [run] deletes at once. */
    private fun ask(c: Context, wishes: List<Wish>, shared: Boolean, run: (Context) -> Unit) {
        if (wishes.isEmpty()) return
        // Gen Z chaos works as 2.312 (Chaos.kt): "Delete wish?" first everywhere, unless One-tap delete is on.
        if (chaosApp) { if (oneTap(c)) { justTurnedOn = false; run(c) } else asking = Ask(wishes, run); return }
        // The cards fade out and shrink first (design reset part 6; CardMotion.leave), then they go.
        val ids = wishes.map { it.id }
        val go: (Context) -> Unit = { ctx -> leave(ids) { run(ctx) } }
        if (shared) asking = Ask(wishes, go) else go(c)
    }

    /** Set by the app's frame: the cards fade out and shrink, then [then] (CardMotion.leave). Instant when unset. */
    var leave: (Collection<Long>, () -> Unit) -> Unit = { _, then -> then() }

    /** Several wishes of the open list ([done]: after the delete, e.g. the selection ends; not on Cancel). */
    fun requestMany(c: Context, ws: List<Wish>, done: () -> Unit = {}) = ask(c, ws, asksFirst()) { ctx ->
        done()
        val gone = ws.mapNotNull { Repo.trash(ctx, it.id) }
        if (gone.isNotEmpty()) { undoable = null; undoableMany = gone }
    }

    /**
     * Several wishes from All your wishes (owner, 12 November 2026): each from the list named for it, with one Undo.
     * Deleting a wish from the list that has its original takes its copies along (as always).
     */
    fun requestFrom(c: Context, byList: Map<String, Set<Long>>, done: () -> Unit = {}) {
        val ids = byList.values.flatten().toSet()
        val ws = Repo.allMine(c).flatMap { it.wishes }.filter { it.id in ids }.distinctBy { it.id }
        // Your own lists only: never asks.
        ask(c, ws, shared = false) { ctx ->
            done()
            Shared.close()
            val gone = byList.flatMap { (l, ids) -> Repo.openMine(ctx, l); ids.mapNotNull { Repo.trash(ctx, it) } }
            if (gone.isNotEmpty()) { undoable = null; undoableMany = gone }
        }
    }

    /** Puts the wishes deleted together back where they stood (the last one deleted first). */
    fun undoMany(c: Context) {
        val l = undoableMany ?: return
        undoableMany = null
        l.asReversed().forEach { Repo.untrash(c, it) }
    }

    fun finishMany(l: List<Trashed>) {
        if (undoableMany === l) undoableMany = null
    }

    fun request(c: Context, w: Wish) = ask(c, listOf(w), asksFirst()) { delete(it, w) }

    fun cancel() {
        asking = null
    }

    /** Delete in the question; [oneTapFromNowOn]: Gen Z chaos's tickbox "Turn on one-tap delete" was ticked. */
    fun confirm(c: Context, oneTapFromNowOn: Boolean = false) {
        val a = asking ?: return
        asking = null
        if (oneTapFromNowOn) setOneTap(c, true)
        justTurnedOn = oneTapFromNowOn
        a.run(c)
    }

    // Gen Z chaos's One-tap delete (2.312, owner 27 November 2026; Chaos.kt): App settings and the question's tickbox.
    /** True for the delete that just turned One-tap delete on: its message says where to switch it off. */
    var justTurnedOn by mutableStateOf(false)
        private set

    /** One-tap delete (App settings, Gen Z chaos): no question first. */
    fun oneTap(c: Context): Boolean { Show.load(c); return Show[ONE_TAP] }

    /** Turns One-tap delete on or off (App settings, and the question's tickbox). */
    fun setOneTap(c: Context, on: Boolean) = Show.set(c, ONE_TAP, on)

    /** The message about One-tap delete has been shown (once). */
    fun toldOneTap() { justTurnedOn = false }

    /** Show's key for One-tap delete (off by default; the older "instant_delete" isn't read, so the question returns). */
    const val ONE_TAP = "one_tap_delete"

    private fun delete(c: Context, w: Wish) {
        // Only the latest delete can be undone from the message; earlier ones can still be restored from the bin.
        undoable = Repo.trash(c, w.id)
    }

    /** Takes the last deleted wish out of the bin and puts it back where it was. */
    fun undo(c: Context) {
        val t = undoable ?: return
        undoable = null
        Repo.untrash(c, t)
    }

    /** The message for [t] is gone: it can only be restored from the bin now. */
    fun finish(t: Trashed) {
        if (undoable === t) undoable = null
    }
}
