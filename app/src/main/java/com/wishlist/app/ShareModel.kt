package com.wishlist.app

import android.content.Context
import android.os.Build
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The Share sheet's state holder (design reset part 8, owner 4 December 2026; docs/decisions/design-reset.md "Part 8";
 * the sheet itself is ShareSheet.kt): one of your own lists ([mineId]) or a Co-op list ([coop]). Friends you tap are
 * sent the list as a chat card (own lists) or invited in the app (Co-op); without friends, Copy link. A list a friend or
 * a link can't open yet asks first; sending waits and says what happened.
 */

/** What has to change before sharing works: friends must see the list ([Who.FRIENDS]) or anyone with the link. */
internal enum class ShareAsk { FRIENDS, LINK }

/** What to do once the list may be seen: send to the chosen friends, copy the link, or open the phone's share menu. */
internal enum class ShareThen { SEND, COPY, MORE }

/** Your friends with the ones you chatted with most recently first, then by name. Hidden ones aren't offered. */
internal fun friendsByRecent(friends: List<Person>, convs: List<Conversation>): List<Person> {
    val last = convs.associate { it.id to (it.last?.at ?: 0L) }
    return friends.filter { !it.hidden }.sortedWith(compareByDescending<Person> { last[it.id] ?: 0L }.thenBy { it.name.lowercase() })
}

/** "Alex", "Alex and Sam", "3 friends": who a message went to. */
internal fun whoList(names: List<String>): String = when (names.size) {
    0 -> ""
    1 -> names[0]
    2 -> tr("%1\$s and %2\$s", names[0], names[1])
    else -> tr("%d friends", names.size)
}

/** The main button's words: Copy link, Send to Alex, Send to 2 friends, Link copied. */
internal fun shareLabel(selected: List<String>, copied: Boolean, coop: Boolean): String = when {
    copied -> tr("Link copied")
    selected.isEmpty() -> tr("Copy link")
    coop && selected.size == 1 -> tr("Invite %s", selected[0])
    coop -> tr("Invite %d friends", selected.size)
    selected.size == 1 -> tr("Send to %s", selected[0])
    else -> tr("Send to %d friends", selected.size)
}

/** What can't happen yet for an own list seen by [who] with friends' code [code]: null when [then] can go ahead. */
internal fun shareNeeds(who: Who, code: String?, then: ShareThen): ShareAsk? = when (then) {
    ShareThen.SEND -> if (who == Who.ME || code == null) ShareAsk.FRIENDS else null
    else -> if (who != Who.LINK || code == null) ShareAsk.LINK else null
}

@Stable
internal class ShareState(
    private val ctx: Context, val mineId: String?, val coop: SharedList?, private val scope: CoroutineScope,
    private val snack: SnackbarHostState, private val close: () -> Unit
) {
    /** The friends chosen, in the order they were tapped (ids). */
    var chosen by mutableStateOf<List<String>>(emptyList())
    /** Friends this sheet already reached: Try again doesn't send them twice. */
    private val reached = mutableSetOf<String>()
    var sending by mutableStateOf(false)
    var failed by mutableStateOf<List<String>>(emptyList())
    var copied by mutableStateOf(false)
    /** The "Let them see it?" question, and what it unlocks. */
    var ask by mutableStateOf<ShareAsk?>(null)
    private var then = ShareThen.COPY
    var asking by mutableStateOf(false)
    var askOffline by mutableStateOf(false)
    var allFriends by mutableStateOf(false)
    var who by mutableStateOf(false)
    /** Co-op: who is on the list and invited (null while loading), and whether that failed. */
    var people by mutableStateOf<List<CoopPerson>?>(null)
    var peopleFailed by mutableStateOf(false)
    var peopleTry by mutableIntStateOf(0)

    fun toggle(id: String) {
        failed = emptyList(); copied = false
        chosen = if (id in chosen) chosen - id else chosen + id
    }

    private fun name(id: String) = Friends.state?.friends?.firstOrNull { it.id == id }?.name?.ifBlank { null } ?: tr("Someone")

    /** Copy link, or send to the chosen friends. */
    fun main() = if (chosen.isEmpty()) go(ShareThen.COPY) else go(ShareThen.SEND)

    /** Does [t], or first asks to let friends or a link see the list. */
    fun go(t: ShareThen) {
        if (sending) return
        if (mineId != null) {
            val need = shareNeeds(ListVisibility.of(ctx, mineId), Repo.mine(ctx, mineId).code, t)
            if (need != null) { then = t; askOffline = false; ask = need; return }
        }
        when (t) {
            ShareThen.SEND -> send()
            ShareThen.COPY -> copy()
            ShareThen.MORE -> more()
        }
    }

    /** "Let them see it": changes who can see the list (needs the server), then does what was asked. */
    fun allow() {
        val id = mineId ?: return
        val need = ask ?: return
        asking = true; askOffline = false
        scope.launch {
            val ok = try {
                // A list anyone with the link sees is seen by friends too: never narrower than it was.
                ListVisibility.set(ctx, id, if (need == ShareAsk.LINK) Who.LINK else Who.FRIENDS)
                true
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                false
            }
            asking = false
            if (!ok || Repo.mine(ctx, id).code == null) { askOffline = true; return@launch }
            ask = null
            go(then)
        }
    }

    private fun link(): String? = coop?.let { inviteLink(it.key) } ?: mineId?.let { Repo.mine(ctx, it).code }?.let { shareLink(it) }

    private fun copy() {
        val l = link() ?: return
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newPlainText(tr("Wishlist link"), l))
        copied = true
        scope.launch {
            delay(750)
            close()
            // Android 13 and newer say "Copied" themselves (owner, 7 November 2026: only one message).
            if (Build.VERSION.SDK_INT < 33) snack.showToast(tr("Link copied. Paste it anywhere."))
        }
    }

    /** The phone's share menu, with the picture that goes with the link (the Co-op invite, the Iconic holo card). */
    private fun more() {
        val l = coop
        scope.launch {
            if (l != null) ShareCard.share(ctx, ShareCard.Kind.INVITE, l.name.ifBlank { Repo.listName }, inviteLink(l.key))
            else mineId?.let { id ->
                val d = Repo.mine(ctx, id)
                val code = d.code ?: return@let
                val name = if (d.name == "My wishlist") tr(d.name) else d.name
                if (Iconic.myCard) IconicCard.share(ctx, name, d.wishes.count { !it.priv && it.bin == 0L }, inviteText(code))
                else shareText(ctx, tr("Share wishlist"), inviteText(code))
            }
        }
    }

    /** Sends the list (or the Co-op invite) to each chosen friend; closes only when every one worked. */
    private fun send() {
        val ids = chosen.filter { it !in reached }
        sending = true; failed = emptyList()
        scope.launch {
            val bad = mutableListOf<String>()
            val d = mineId?.let { Repo.mine(ctx, it) }
            val card = d?.let { listCard(it, listCover(ctx, it)) }
            for (id in ids) {
                val ok = try {
                    if (coop != null) GiftInvites.invite(ctx, coop, listOf(id)) == 0
                    else if (card != null) { Chat.send(ctx, id, card); true } else false
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    false
                }
                if (ok) reached += id else bad += id
            }
            sending = false
            if (bad.isNotEmpty()) { failed = bad.map { name(it) }; return@launch }
            val names = chosen.map { name(it) }
            close()
            snack.showToast(if (coop != null) tr("Invited %s", whoList(names)) else tr("Sent to %s in Messages", whoList(names)))
        }
    }

    /** Co-op: who is on the list and invited. */
    suspend fun loadPeople() {
        val l = coop ?: return
        if (!Friends.hasProfile(ctx)) { people = emptyList(); return }
        peopleFailed = false
        people = try {
            val (members, invited) = GiftInvites.who(ctx, l)
            val me = Chat.me(ctx)
            val names = SharedPeople.cached(ctx, l.code).orEmpty().associate { it.id to it.name } +
                Friends.state?.friends.orEmpty().associate { it.id to it.name }
            members.filter { it != me }.map { CoopPerson(it, names[it].orEmpty(), true) } +
                invited.filter { it != me }.map { CoopPerson(it, names[it].orEmpty(), false) }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            peopleFailed = true
            null
        }
    }

    /** The friends the sheet offers: own lists all of them; Co-op only those not on it or invited, never who it's for. */
    fun offered(): List<Person> {
        val all = friendsByRecent(Friends.state?.friends.orEmpty(), Chat.conversations)
        val l = coop ?: return all
        val on = people?.map { it.id }?.toSet() ?: emptySet()
        val forWho = Shared.forName(ctx, l.code)
        return all.filter { it.id !in on && !Shared.isFor(forWho, it.name) }
    }
}
