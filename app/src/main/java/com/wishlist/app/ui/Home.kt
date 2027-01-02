package com.wishlist.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wishlist.app.AppInfo
import com.wishlist.app.AppState
import com.wishlist.app.Config
import com.wishlist.app.Exchange
import com.wishlist.app.Exchanges
import com.wishlist.app.Friends
import com.wishlist.app.Group
import com.wishlist.app.Groups
import com.wishlist.app.MyLists
import com.wishlist.app.Notifications
import com.wishlist.app.RecoveryKey
import com.wishlist.app.Repo
import com.wishlist.app.Route
import com.wishlist.app.Shared
import com.wishlist.app.SharedPeople
import com.wishlist.app.Wish
import com.wishlist.app.allMine
import com.wishlist.app.openOnTop
import com.wishlist.app.tr
import com.wishlist.app.wishesLabel

/** One wishlist on Home: [key] "m:<id>" (yours) or "s:<code>" (together with [with]). */
internal class HomeList(val key: String, val name: String, val wishes: List<Wish>, val with: List<Pair<String?, String>>, val open: () -> Unit)

/** Home ("One leads", owner 1 January 2027): the wishlist opened last is big, the others, groups and exchanges are rows. */
@Composable
internal fun HomePage(a: AppState) {
    val ctx = LocalContext.current
    Friends.load(ctx); Groups.load(ctx); Exchanges.load(ctx); Notifications.load(ctx)
    val lists = homeLists(a)
    val lead = lists.first()
    val mineWishes = lists.filter { it.key.startsWith("m:") }.flatMap { it.wishes }.distinctBy { it.id }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = UnderBar)) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Title("Wishlist", Modifier.weight(1f), size = 28f)
            IconTap(Icons.bell, if (Notifications.unread) tr("Notifications, something new") else tr("Notifications"), dot = Notifications.unread) { a.nav.openOnTop(Route.NOTES) }
            Box(Modifier.size(48.dp).clip(CircleShape).tap { a.nav.openOnTop(Route.PROFILE) }.semantics { contentDescription = tr("Your profile") }, contentAlignment = Alignment.Center) {
                Face(Friends.myPhoto, Shared.lastName, 36.dp, me = true)
            }
        }
        NewVersion()
        KeyCard(mineWishes.size) { a.nav.openOnTop(RECOVERY) }
        Lead(lead, a)
        if (mineWishes.size < 3) ValueLine(tr("Wishes from another app"), tr("Import")) { a.importing = "" }
        Gap(if (ink.chaos) 14.dp else 18.dp)
        var n = 0
        lists.drop(1).forEach { l -> ListRow(l, n++) }
        Groups.groups.sortedByDescending { Repo.recent["g:" + it.id] ?: 0L }.forEach { g -> GroupRow(g, n++) { a.openWishGroup(g.id) } }
        if (Config.enabled) Exchanges.list.forEach { x -> ExchangeRow(x, n++) { a.openExchange(x.id) } }
    }
}

/** Your wishlists and the ones you make together, the one opened last first. */
@Composable
private fun homeLists(a: AppState): List<HomeList> {
    val ctx = LocalContext.current
    val mine = remember(Repo.mineVersion, Repo.myWishes, Repo.myName, Repo.mineIds, Repo.openMine) { Repo.allMine(ctx) }
    val together = remember(Shared.lists, Shared.content) { Shared.lists.map { l -> l to Shared.cachedWishes(ctx, l.code) } }
    val all = mine.map { d -> HomeList("m:" + d.id, if (d.name == "My wishlist") tr(d.name) else d.name, d.wishes, emptyList()) { a.openMine(d.id) } } +
        together.map { (l, ws) ->
            val people = remember(l.code) { SharedPeople.cached(ctx, l.code).orEmpty() }
            HomeList("s:" + l.code, l.name, ws.filter { it.bin == 0L }, people.map { Friends.photos[it.id] to it.name }) { a.openGroup(l.code) }
        }
    return all.sortedByDescending { Repo.recent[it.key] ?: 0L }
}

/** The big wishlist on top; empty: a place for your first wish. */
@Composable
private fun Lead(l: HomeList, a: AppState) {
    val k = ink
    val look = coverOf(LocalContext.current, l.key, l.wishes)
    val empty = l.wishes.isEmpty()
    val add = { a.addWish(if (l.key.startsWith("m:")) MyLists.saveKey(l.key.drop(2), false) else l.key.drop(2)) }
    Column(Modifier.fillMaxWidth().padding(top = 2.dp).loudCard(k, 0).padding(if (k.chaos) 12.dp else 0.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(if (k.chaos) 14.dp else 26.dp)).tap(label = if (empty) tr("Add your first wish") else tr("Open"), onTap = if (empty) add else l.open)) {
        Cover(look.pics, own = look.own, plus = empty)
        Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp, start = 2.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Title(l.name, size = 25f, max = 2)
                Small(if (empty) tr("No wishes yet") else wishesLabel(l.wishes.size), Modifier.padding(top = 2.dp))
            }
            if (l.with.isNotEmpty()) Faces(l.with, 30.dp)
        }
    }
    if (empty) BigButton(tr("Add your first wish"), Modifier.padding(top = 14.dp), onTap = add)
}

@Composable
private fun ListRow(l: HomeList, i: Int) {
    val look = coverOf(LocalContext.current, l.key, l.wishes)
    RowItem(l.name, sub = null, i = i, max = 2, minHeight = 76.dp, under = {
        Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Small(wishesLabel(l.wishes.size))
            if (l.with.isNotEmpty()) Faces(l.with, 20.dp, 3)
        }
    }, end = { Three(look.pics, look.own) }, onTap = l.open)
}

/** How many people, in words. */
internal fun people(n: Int) = if (n == 1) tr("Just you so far") else tr("%d people", n)

@Composable
private fun GroupRow(g: Group, i: Int, onTap: () -> Unit) {
    val own = Groups.photos[g.id].orEmpty()
    val pics = g.members.mapNotNull { it.list?.image?.takeIf { u -> u.isNotBlank() } }.distinct().take(3)
    RowItem(g.name, sub = people(g.members.size), i = i, max = 2, minHeight = 76.dp, onTap = onTap, end = {
        if (own.isNotBlank() || pics.isNotEmpty()) Three(pics, own) else Faces(g.members.map { Groups.faces[it.id] to it.name }, 34.dp, 4)
    })
}

@Composable
private fun ExchangeRow(x: Exchange, i: Int, onTap: () -> Unit) {
    val own = Exchanges.photos[x.id].orEmpty()
    RowItem(x.name, sub = people(x.members.size), i = i, max = 2, minHeight = 76.dp, onTap = onTap, end = {
        if (own.isNotBlank()) Three(emptyList(), own) else Faces(x.members.map { Friends.photos[it.id] to it.name }, 34.dp, 4)
    })
}

/** "Save your recovery key": from 3 wishes, until it is saved or put away. */
@Composable
private fun KeyCard(wishes: Int, onShow: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("wishlist", android.content.Context.MODE_PRIVATE) }
    var gone by remember { mutableStateOf(prefs.getBoolean("rk_home_no", false)) }
    if (gone || wishes < 3 || !Config.enabled || RecoveryKey.saved(ctx)) return
    Note(Modifier.padding(bottom = 18.dp), tint = true) {
        Name(tr("Save your recovery key"), size = 17f)
        Small(tr("If you lose this phone or get a new one, this key brings all your wishlists back."), Modifier.padding(top = 3.dp), color = ink.ink)
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(tr("Show my key"), strong = true, onTap = onShow)
            Pill(tr("Not now"), over = true) { prefs.edit().putBoolean("rk_home_no", true).apply(); gone = true }
        }
    }
}

/** "A new version is ready", when there is one. */
@Composable
private fun NewVersion() {
    val ctx = LocalContext.current
    val i = AppInfo.info
    if (i == null || !AppInfo.showBar(AppInfo.installed(ctx), i, System.currentTimeMillis(), AppInfo.laterUntil)) return
    Note(Modifier.padding(bottom = 18.dp), i = 1) {
        Name(tr("A new version of the app is ready"), size = 17f)
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(tr("Update the app"), strong = true) { AppInfo.download(ctx) }
            Pill(tr("Not now"), over = true) { AppInfo.later(ctx) }
        }
    }
}
