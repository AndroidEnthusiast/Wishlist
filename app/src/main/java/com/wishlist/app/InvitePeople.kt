package com.wishlist.app

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/*
 * The people share sheet of wishlist groups and gift exchanges (owner, 26 November 2026, a screen recording: "messy
 * and busy"): the people on it and invited with their status, "+ Add friends" last, one "Share invite link", a short
 * trust note. docs/decisions/people.md, last section. Co-op lists have the design reset's Share sheet since 2.320
 * (ShareSheet.kt), which keeps their people under the friends.
 */

/** Someone on the list or invited: their profile id, name and whether they joined yet. */
data class CoopPerson(val id: String, val name: String, val joined: Boolean)

/**
 * The one share sheet for Co-op lists, wishlist groups and gift exchanges (owner, 26 November 2026: neat, the same
 * everywhere): [title], [note] on what people can do, a [warn]ing (the surprise), the [people] on it and invited (null
 * while loading), "+ Add friends" ([left] friends could still be invited), one "Share invite link", the trust note.
 */
@Composable
fun PeopleShareSheet(
    title: String, note: String, warn: String?, people: List<CoopPerson>?, failed: Boolean, onRetry: () -> Unit,
    left: Int, onAdd: () -> Unit, onShare: () -> Unit, onClose: () -> Unit
) {
    PickSheet(title, onClose = onClose, note = note, action = tr("Share invite link"), onAction = onShare) {
        if (warn != null) PickNote(warn)
        PickHeading(tr("People"))
        when {
            failed -> {
                PickNote(tr("Couldn’t reach the server. Check your connection."), error = true)
                Box(Modifier.padding(horizontal = 16.dp)) { TextButton(onClick = onRetry) { Text(tr("Try again")) } }
            }
            people == null -> Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(24.dp))
            }
            else -> {
                val rows = people.map<CoopPerson, @Composable () -> Unit> { p ->
                    {
                        SheetRow(
                            { Avatar(Friends.photos[p.id], p.name, 32.dp, ring = Iconic.ringFor(p.id)) }, p.name.ifBlank { tr("Someone") }, {},
                            detail = if (p.joined) tr("On the list") else tr("Invited"), tile = false
                        )
                    }
                } + listOf<@Composable () -> Unit> {
                    SheetRow(
                        { Icon(AppIcons.Add, null, tint = MaterialTheme.colorScheme.primary) }, tr("Add friends"), onAdd,
                        enabled = left > 0, detail = if (left == 0) tr("All your friends are on it or invited") else null
                    )
                }
                SheetGroup(rows)
            }
        }
        PickNote(tr("Only share the link with people you trust."))
    }
}

/** A wishlist group's share sheet: its members and open invitations, "+ Add friends" ([onAdd]), the group link. */
@Composable
fun GroupShareSheet(g: Group, onAdd: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val me = remember { Chat.me(ctx) }
    val friends = Friends.state?.friends.orEmpty()
    val names = friends.associate { it.id to it.name }
    val people = g.members.filter { it.id != me }.map { CoopPerson(it.id, it.name, true) } +
        g.invited.filter { id -> id != me && g.members.none { it.id == id } }.map { CoopPerson(it, names[it].orEmpty(), false) }
    val taken = people.map { it.id }.toSet() + me
    PeopleShareSheet(
        title = tr("Share “%s”", g.name), note = tr("Everyone in it can see each other’s wishlists."), warn = null,
        people = people, failed = false, onRetry = {}, left = friends.count { it.id !in taken }, onAdd = onAdd,
        onShare = { Groups.share(ctx, g) }, onClose = onClose
    )
}

/** A gift exchange's share sheet: its people and open invitations, "+ Add friends" ([onAdd]), the exchange link. */
@Composable
fun ExchangeShareSheet(x: Exchange, onAdd: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val me = remember { Chat.me(ctx) }
    val friends = Friends.state?.friends.orEmpty()
    val people = x.members.filter { it.id != me }.map { CoopPerson(it.id, it.name, true) } +
        x.invited.filter { (id, _) -> id != me && x.members.none { it.id == id } }.map { (id, n) -> CoopPerson(id, n, false) }
    val taken = people.map { it.id }.toSet() + me
    PeopleShareSheet(
        title = tr("Share “%s”", x.name), note = tr("Everyone in it draws a name and gives a gift."), warn = null,
        people = people, failed = false, onRetry = {}, left = friends.count { it.id !in taken }, onAdd = onAdd,
        onShare = { Exchanges.share(ctx, x) }, onClose = onClose
    )
}
