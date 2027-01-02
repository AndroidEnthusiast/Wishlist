package com.wishlist.app

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/*
 * "Chat about this wish" on a shared (collab) wishlist (owner, 21 November 2026; docs/decisions/wish-cards.md, last
 * section): the ⋮ asks ChatAboutFlow; the host shows who is on the list. Friends can be tapped (their chat opens with
 * the wish attached); the others are greyed, "Not your friend yet", with Add friend. Exactly one other person who is
 * your friend: their chat opens at once. The last answer is kept on the phone, so this works offline too.
 */

/** The wish waiting for a person to chat with, and the shared list it is on. */
object ChatAboutFlow {
    var asking by mutableStateOf<Pair<String, ChatWish>?>(null)

    /** "Chat about this wish" in the ⋮ of [w] on the shared list [code]. */
    fun ask(code: String, w: Wish) { asking = code to ChatWish.of(w, code) }
}

/** The picker's state holder: the people (kept answer first, then the server's), and friend requests sent here. */
@Stable
internal class ChatPeopleModel(private val ctx: Context, private val list: SharedList, private val scope: CoroutineScope) {
    var people by mutableStateOf<List<ListPerson>?>(null)
    // "loading" (asking the server), "ok", "offline" (the server couldn't be reached and nothing was kept) or "old" (the
    // server doesn't know this yet).
    var status by mutableStateOf("loading")
    var sent by mutableStateOf(emptySet<String>())

    private fun mine(p: List<ListPerson>) =
        SharedPeople.withFriends(p, Friends.state?.friends?.map { it.id }?.toSet().orEmpty())

    fun load() {
        SharedPeople.cached(ctx, list.code)?.let { people = mine(it) }
        status = "loading"
        scope.launch {
            status = try { people = mine(SharedPeople.fetch(ctx, list)); "ok" } catch (e: Exception) {
                when {
                    people != null -> "ok"
                    // The server script (supabase-features.sql, version 2) wasn't run yet: not the person's connection.
                    (e.message ?: "").let { it.contains("wl_sh_people") || it.contains("PGRST202") } -> "old"
                    else -> "offline"
                }
            }
        }
    }

    /** Add friend: the normal request with approval; says what happened. */
    fun befriend(p: ListPerson, snack: SnackbarHostState) {
        sent = sent + p.id
        scope.launch {
            val msg = try {
                when (SharedPeople.befriend(ctx, list, p.id)) {
                    "friends" -> {
                        people = people?.map { if (it.id == p.id) it.copy(friend = "yes") else it }
                        Friends.refresh(ctx)
                        tr("You and %s are friends now", p.name)
                    }
                    "already" -> tr("Your friend request to %s is waiting for approval", p.name)
                    else -> tr("Friend request sent to %s", p.name)
                }
            } catch (e: Exception) {
                sent = sent - p.id
                tr("Couldn’t reach the server. Check your connection.")
            }
            snack.toastSoon(msg)
        }
    }
}
