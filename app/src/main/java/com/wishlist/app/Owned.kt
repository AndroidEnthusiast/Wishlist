package com.wishlist.app

import android.content.Context
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * "Mark as owned" on a wish of your own (the tick on large cards, the ⋮ menu of two per row). Since 2.105 (owner) the
 * main screen then says "Wish marked as owned" (or "Wish marked as not owned") for 5 seconds, with Undo ([OwnedHost]).
 */
object OwnedFlow {
    /** The latest change that can still be undone: the wish and whether it became owned. */
    var changed by mutableStateOf<Pair<Long, Boolean>?>(null)
        private set

    fun toggle(c: Context, w: Wish) = set(c, w.id, !w.got)

    private fun set(c: Context, id: Long, on: Boolean) {
        val w = Repo.wishes.firstOrNull { it.id == id } ?: return
        if (w.got == on) return
        Repo.replace(c, w.copy(got = on))
        changed = id to on
    }

    fun undo(c: Context) {
        val (id, on) = changed ?: return
        changed = null
        val w = Repo.wishes.firstOrNull { it.id == id } ?: return
        if (w.got == on) Repo.replace(c, w.copy(got = !on))
    }

    fun done() {
        changed = null
    }
}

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

/** "Moved to Bought & received", for several "Moved 3 to …", with what was saved in front ("Saved €65.00"). */
fun movedWords(count: Int, saved: String?): String {
    val msg = if (count == 1) tr("Moved to Bought & received") else tr("Moved %d to Bought & received", count)
    return if (saved == null) msg else tr("Saved %s", saved) + ". " + msg
}

/** The message with Undo after a wish was marked as owned or not. Placed once, in the main screen, like PrivateHost. */
@Composable
fun OwnedHost(snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val ch = OwnedFlow.changed
    LaunchedEffect(ch) {
        if (ch == null) return@LaunchedEffect
        snack.currentSnackbarData?.dismiss()
        val timer = launch { delay(5000); snack.currentSnackbarData?.dismiss() }
        val r = snack.showToast(
            message = if (ch.second) tr("Wish marked as owned") else tr("Wish marked as not owned"),
            actionLabel = tr("Undo"),
            duration = SnackbarDuration.Indefinite
        )
        timer.cancel()
        if (r == SnackbarResult.ActionPerformed) OwnedFlow.undo(ctx) else if (OwnedFlow.changed === ch) OwnedFlow.done()
    }
    val rc = ReceivedFlow.moved
    LaunchedEffect(rc) {
        if (rc == null) return@LaunchedEffect
        snack.currentSnackbarData?.dismiss()
        val r = snack.showToast(movedWords(rc.ids.size, rc.saved), actionLabel = tr("Undo"), duration = SnackbarDuration.Short)
        if (r == SnackbarResult.ActionPerformed) ReceivedFlow.undo(ctx) else if (ReceivedFlow.moved === rc) ReceivedFlow.done()
    }
}
