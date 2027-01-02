package com.wishlist.app.ui

import androidx.compose.ui.layout.layout
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wishlist.app.*

/* Small parts only the wishlist's page uses. */

/** A pill that floats over the page, at the bottom. */
@Composable
internal fun FloatingButton(text: String, icon: Glyph, modifier: Modifier = Modifier, onTap: () -> Unit) {
    val k = ink
    Row(
        modifier.floats(k, androidx.compose.foundation.shape.CircleShape).tap(onTap = onTap).block(k, round(23.dp), k.button, 5.dp).heightIn(min = 46.dp).padding(start = 16.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) { Pic(icon, size = 20.dp, tint = k.onButton); Words(text, size = 15.5f, weight = W7, color = k.onButton, max = 1) }
}

/** Who is on a wishlist you make together; a tap shows them and lets you invite more. */
@Composable
internal fun PeoplePill(code: String, onTap: () -> Unit) {
    val ctx = LocalContext.current
    val list = Shared.lists.firstOrNull { it.code == code }
    val people by produceState(SharedPeople.cached(ctx, code).orEmpty(), code) { list?.let { l -> try { value = SharedPeople.fetch(ctx, l) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e } } }
    if (people.isEmpty()) Pill(tr("Invite"), icon = Icons.people, onTap = onTap)
    else Box(Modifier.tap(label = tr("Who is on this wishlist"), onTap = onTap).heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        Faces(people.map { Friends.photos[it.friend.ifBlank { it.id }] to it.name }, 34.dp, 4)
    }
}

/** A wishlist you made together that is gone for you. */
@Composable
internal fun GoneList() {
    val m = rememberSharedList()
    val a = LocalApp.current
    Box(Modifier.padding(horizontal = 20.dp)) {
        Empty(Icons.link, tr("This wishlist isn’t here any more"), tr("It was deleted, or the invite link was changed. Ask someone on it for a new invite."), button = tr("Remove from Home")) {
            Shared.current?.let { m.leave(it.code) }; a.goHome()
        }
    }
}

/** A sheet's second step: back, and what it is. */
@Composable
internal fun Step(title: String, back: String = tr("Back"), onBack: () -> Unit) =
    Row(Modifier.fillMaxWidth().offset(x = (-12).dp).padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTap(Icons.back, back, onTap = onBack); Title(title, Modifier.weight(1f).padding(start = 2.dp), size = 21f)
    }

/** Two buttons next to each other. */
@Composable
internal fun Two(modifier: Modifier = Modifier, a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) =
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { a(Modifier.weight(1f)); b(Modifier.weight(1f)) }

/** Faces to tap: tick friends, or send to one at once. */
@Composable
internal fun FacesToTap(people: List<Person>, chosen: List<String>?, modifier: Modifier = Modifier, onTap: (Person) -> Unit) {
    val k = ink
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        people.forEach { p ->
            val on = chosen?.contains(p.id) == true
            val name = p.name.ifBlank { tr("Someone") }
            Column(Modifier.width(72.dp).tap(label = null) { onTap(p) }.semantics { if (chosen != null) selected = on }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Face(Friends.photos[p.id], name, 56.dp)
                    if (on) TickMark(true)
                }
                Words(name, Modifier.padding(top = 6.dp), size = 13f, weight = if (on) W7 else W6, max = 1, color = k.ink)
            }
        }
    }
}


/** A row that scrolls sideways runs to the edges of the screen, past the page's own space at the sides. */
internal fun Modifier.layoutWide(edge: androidx.compose.ui.unit.Dp): Modifier = this.layout { m, c ->
    val e = edge.roundToPx()
    val p = m.measure(c.copy(minWidth = c.maxWidth + 2 * e, maxWidth = c.maxWidth + 2 * e))
    layout(c.maxWidth, p.height) { p.place(-e, 0) }
}
