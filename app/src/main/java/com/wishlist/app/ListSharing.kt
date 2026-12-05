package com.wishlist.app

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONObject

/*
 * "Who can see this list" (2.95, owner): one choice per list of your own, instead of a separate friends' link and a
 * "Visible to friends" switch that quietly switched each other on.
 *  - Only me: nothing online (the list is taken offline; its reservations go).
 *  - My friends: friends in the app see it and reserve; its friends' link doesn't open it (wl_lists.link_off).
 *  - Friends + anyone with the link: as above, and the link works too (for people without the app).
 */

object ListLink {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    /** Ids of your lists whose friends' link is switched off. */
    var off by mutableStateOf<Set<String>>(emptySet())
        private set
    private var loaded = false

    fun load(c: Context) {
        if (loaded) return
        loaded = true
        off = prefs(c).getStringSet("link_off", null)?.toSet() ?: emptySet()
    }

    /** Switches the friends' link of your list [id] (open or not) on or off, online first. */
    suspend fun set(c: Context, id: String, on: Boolean) {
        val d = Repo.mine(c, id)
        val code = d.code ?: return
        val token = d.token ?: return
        Cloud.rpc("wl_set_link", JSONObject().put("p_code", code).put("p_token", token).put("p_on", on))
        off = if (on) off - id else off + id
        prefs(c).edit().putStringSet("link_off", off).apply()
    }

    /** The list went offline or was deleted: next time it starts with its link on again. */
    fun forget(c: Context, id: String) {
        load(c)
        if (id !in off) return
        off = off - id
        prefs(c).edit().putStringSet("link_off", off).apply()
    }
}

/** The three choices. */
enum class Who { ME, FRIENDS, LINK }

/*
 * Who can see a list, for any of your own lists, open or not (2.105: also from the long-press menu on Home, "Visible
 * to"). New lists start on "My friends" (owner, 3 November 2026); lists that were "Only me" before 2.105 were switched
 * once, silently (owner). Switching needs the server: a list that couldn't be switched yet stays in [pending] and is
 * tried again at the next start.
 */
object ListVisibility {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    /** Goes up on every change, so screens show the new choice. */
    var version by mutableIntStateOf(0)
        private set

    fun of(c: Context, id: String): Who {
        @Suppress("UNUSED_VARIABLE") val v = version
        ListLink.load(c)
        val d = Repo.mine(c, id)
        return when {
            d.code == null -> Who.ME
            // Online only for wishlist groups (2.108): friends don't see it and its link is off.
            id in ListLink.off && !Friends.isVisible(id) -> Who.ME
            id in ListLink.off -> Who.FRIENDS
            else -> Who.LINK
        }
    }

    /** Sets [w] for your list [id]. Returns the message to show. Throws when the server can't be reached. */
    suspend fun set(c: Context, id: String, w: Who): String {
        dropPending(c, id)
        if (w == Who.ME) {
            if (Friends.isVisible(id)) Friends.setVisible(c, id, false)
            // A list brought to a wishlist group stays online for the group (owner, 2.108): only friends and its link
            // lose it.
            if (Groups.groupsOf(c, id).isNotEmpty()) {
                ListLink.set(c, id, false)
                version++
                return tr("Only you and your wishlist groups can see this wishlist now")
            }
            Sync.unpublishFor(c, id)
            Friends.forget(c, id)
            ListLink.forget(c, id)
            version++
            return tr("Only you can see this wishlist now")
        }
        Sync.publishFor(c, id)
        ListLink.set(c, id, w == Who.LINK)
        Friends.setVisible(c, id, true)
        version++
        return if (w == Who.LINK) tr("Friends and anyone with the link can see this wishlist")
        else tr("Only your friends can see this wishlist")
    }

    /**
     * App settings > "New wishlists are visible to" (owner, 7 November 2026): "Friends + anyone with the link" unless
     * changed, so sharing a new list works the first time. Each list can still be changed in its own settings.
     */
    var newDefault by mutableStateOf(Who.LINK)
        private set
    private var defaultLoaded = false

    fun loadDefault(c: Context) {
        if (defaultLoaded) return
        defaultLoaded = true
        newDefault = when (prefs(c).getString("new_vis", "link")) { "me" -> Who.ME; "friends" -> Who.FRIENDS; else -> Who.LINK }
    }

    fun setNewDefault(c: Context, w: Who) {
        newDefault = w
        prefs(c).edit().putString("new_vis", when (w) { Who.ME -> "me"; Who.FRIENDS -> "friends"; Who.LINK -> "link" }).apply()
    }

    /**
     * A new list: [to] as chosen in the New wishlist form (owner, 21 November 2026; it starts on App settings' choice),
     * now, or at a later start when offline. "Only me" stays offline.
     */
    fun startShared(c: Context, id: String, to: Who? = null) {
        if (!Config.enabled) return
        loadDefault(c)
        val v = pendingValue(to ?: newDefault) ?: return
        val p = prefs(c)
        p.edit().putStringSet("vis_pending", (p.getStringSet("vis_pending", null).orEmpty() + id).toSet())
            .putString("vis_to_$id", v).apply()
        Sync.later { trySwitch(c) }
    }

    /** What a new list is switched to ("link" or "friends"), or null for "Only me" (nothing goes online). */
    internal fun pendingValue(w: Who): String? = when (w) { Who.ME -> null; Who.LINK -> "link"; Who.FRIENDS -> "friends" }

    private fun dropPending(c: Context, id: String) {
        val p = prefs(c)
        val now = p.getStringSet("vis_pending", null) ?: return
        if (id in now) p.edit().putStringSet("vis_pending", (now - id).toSet()).remove("vis_to_$id").apply()
    }

    /**
     * At every start: once (2.105) every "Only me" list is marked to become "My friends"; then each marked list is
     * switched. Lists you set to "Only me" yourself after that stay so.
     */
    suspend fun trySwitch(c: Context) {
        if (!Config.enabled) return
        val p = prefs(c)
        if (!p.getBoolean("vis_mig_2105", false)) {
            // (Also a new install's first list: it follows App settings' choice, 7 November 2026.)
            loadDefault(c)
            val me = if (newDefault == Who.ME) emptySet() else Repo.allMine(c).filter { it.code == null }.map { it.id }.toSet()
            val e = p.edit().putStringSet("vis_pending", (p.getStringSet("vis_pending", null).orEmpty() + me).toSet())
                .putBoolean("vis_mig_2105", true)
            if (newDefault == Who.LINK) me.forEach { e.putString("vis_to_$it", "link") }
            e.apply()
        }
        val todo = p.getStringSet("vis_pending", null)?.toSet().orEmpty()
        for (id in todo) {
            if (id !in Repo.mineIds) { dropPending(c, id); continue }
            if (of(c, id) != Who.ME) { dropPending(c, id); continue }
            try {
                // Lists made since 7 November 2026 remember where they should go; older ones go to "My friends".
                set(c, id, if (p.getString("vis_to_$id", null) == "link") Who.LINK else Who.FRIENDS)
            } catch (e: Exception) {
                return // offline: next start
            }
        }
    }
}

/** List settings > "Who can see it", for a list of your own (the open one). */
@Composable
fun WhoCanSeeSection(snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clip = LocalClipboardManager.current
    val cs = MaterialTheme.colorScheme
    ListLink.load(ctx)
    Friends.load(ctx)
    val id = Repo.openMine
    val code = Repo.shareCode

    // A list shared with a link before 2.95 wasn't visible to friends: the link choice includes friends, so it is now.
    LaunchedEffect(id, code) {
        // (Not a list that is online only for wishlist groups: its link is off, 2.108.)
        if (code != null && !Friends.isVisible(id) && id !in ListLink.off && Config.enabled) {
            try { Friends.setVisible(ctx, id, true) } catch (e: Exception) {}
        }
    }

    Text(
        tr("They can reserve gifts; you never see what. Private wishes stay hidden."),
        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant
    )
    if (!Config.enabled) {
        Text(tr("Online sharing isn’t set up in this build yet."), color = cs.onSurfaceVariant)
        return
    }
    val now = WhoChoices(id, snack)

    if (now == Who.LINK && code != null) {
        Text(shareLink(code), color = cs.onSurface, modifier = Modifier.padding(top = 4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { NameGate.ensureListName { startShare(ctx, scope, snack) } }) { Text(tr("Share link")) }
            OutlinedButton(onClick = {
                clip.setText(AnnotatedString(shareLink(code)))
                scope.launch { snack.showToast(tr("Link copied")) }
            }) { Text(tr("Copy link")) }
        }
        Text(
            tr("Don’t open your own link: you’d see what’s reserved."),
            color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall
        )
    }
    if (now != Who.ME && Sync.photoStatus.isNotEmpty()) {
        Text(Sync.photoStatus, color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

/**
 * The three radio choices for your list [id] (list settings, and "Visible to" in the long-press menu on Home), with
 * the "Only you?" question. Returns the current choice.
 */
@Composable
fun WhoChoices(id: String, snack: SnackbarHostState, sheet: Boolean = false, onChosen: () -> Unit = {}): Who {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    val now = remember(id, tick, ListVisibility.version, Repo.mineVersion, Repo.shareCode, ListLink.off) { ListVisibility.of(ctx, id) }
    var busy by remember { mutableStateOf(false) }
    var askPrivate by remember { mutableStateOf(false) }

    fun go(w: Who) {
        busy = true
        scope.launch {
            val msg = try {
                ListVisibility.set(ctx, id, w)
            } catch (e: Exception) {
                tr("Couldn’t reach the server. Check your connection.")
            }
            busy = false
            tick++
            onChosen()
            snack.showToast(msg)
        }
    }
    fun choose(w: Who) {
        if (w == now) { onChosen(); return }
        if (busy) return
        if (w == Who.ME) askPrivate = true else go(w)
    }

    val inGroups = remember(id, Groups.groups, Repo.mineVersion) { Groups.groupsOf(ctx, id) }
    if (sheet) {
        // The Visibility sheet (2.212, owner 15 November 2026): three rows with an icon; a tap chooses and closes.
        val cs = MaterialTheme.colorScheme
        fun row(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String, w: Who): @Composable () -> Unit = {
            SheetRow(
                { Icon(icon, null, tint = cs.onSurfaceVariant) }, title, { choose(w) },
                detail = detail, chosen = now == w
            )
        }
        val lock = AppIcons.Lock; val group = AppIcons.Group; val link = AppIcons.Share
        SheetGroup(listOf(
            row(lock, tr("Only me"), if (inGroups.isEmpty()) tr("Nobody else sees this wishlist.") else tr("Only your wishlist groups see it."), Who.ME),
            row(group, tr("My friends"), tr("Friends you added in the app."), Who.FRIENDS),
            row(link, tr("Friends + anyone with the link"), tr("Also people without the app, in their browser."), Who.LINK)
        ))
    } else {
    Choice(
        tr("Only me"),
        if (inGroups.isEmpty()) tr("Nobody else sees this wishlist.") else tr("Only your wishlist groups see it."),
        now == Who.ME, !busy
    ) { choose(Who.ME) }
    Choice(tr("My friends"), tr("Friends you added in the app."), now == Who.FRIENDS, !busy) { choose(Who.FRIENDS) }
    Choice(
        tr("Friends + anyone with the link"), tr("Also people without the app, in their browser."),
        now == Who.LINK, !busy
    ) { choose(Who.LINK) }
    }

    if (askPrivate) {
        AlertDialog(
            onDismissRequest = { askPrivate = false },
            title = { Text(tr("Only you?")) },
            text = {
                Text(
                    if (inGroups.isEmpty()) tr("Friends will lose access, the link will stop working and reservations will be deleted.")
                    else tr("Friends will lose access and the link will stop working. Your groups still see it; reservations stay.")
                )
            },
            confirmButton = {
                TextButton(onClick = { askPrivate = false; go(Who.ME) }) { Text(tr("Only me")) }
            },
            dismissButton = { TextButton(onClick = { askPrivate = false }) { Text(tr("Cancel")) } }
        )
    }
    return now
}

/**
 * "Privacy" (was "Who can see it"; owner, 21 November 2026) in the New wishlist form: the same three choices as in list settings,
 * starting on App settings' choice; nothing changes online until Create. Picking here is for this wishlist only.
 */
@Composable
fun WhoPicker(value: Who, onPick: (Who) -> Unit) {
    // Quiet: rows with a tick, as in a list's settings (owner, 5 December 2026, big round: "Rows with a tick
    // everywhere"). Gen Z chaos keeps the round buttons below.
    if (LocalLook.current.design == "quiet") {
        fun row(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String, w: Who): @Composable () -> Unit = {
            SheetRow({ Icon(icon, null) }, title, { onPick(w) }, detail = detail, chosen = value == w)
        }
        // The label as the fields' labels above it (ThemedFields.QuietLabelled); the group as wide as the fields.
        Text(
            tr("Privacy"), color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(start = 4.dp, top = 8.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
        )
        SheetGroup(inset = 0.dp, rows = listOf(
            row(AppIcons.Lock, tr("Only me"), tr("Nobody else sees this wishlist."), Who.ME),
            row(AppIcons.Group, tr("My friends"), tr("Friends you added in the app."), Who.FRIENDS),
            row(AppIcons.Share, tr("Friends + anyone with the link"), tr("Also people without the app, in their browser."), Who.LINK)
        ))
        return
    }
    Text(tr("Privacy"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Choice(tr("Only me"), tr("Nobody else sees this wishlist."), value == Who.ME, true) { onPick(Who.ME) }
    Choice(tr("My friends"), tr("Friends you added in the app."), value == Who.FRIENDS, true) { onPick(Who.FRIENDS) }
    Choice(tr("Friends + anyone with the link"), tr("Also people without the app, in their browser."), value == Who.LINK, true) { onPick(Who.LINK) }
}

@Composable
private fun Choice(title: String, detail: String, on: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = on, onClick = onClick, enabled = enabled)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}

/** App settings > "New wishlists are visible to" (owner, 7 November 2026). */
@Composable
fun NewListVisibilitySetting() {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    ListVisibility.loadDefault(ctx)
    val now = ListVisibility.newDefault
    Text(tr("Visibility of new wishlists"), style = MaterialTheme.typography.bodyLarge)
    Text(
        tr("You can still change it for each wishlist in its settings."),
        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant
    )
    Choice(tr("Only me"), tr("Nobody else sees new wishlists."), now == Who.ME, true) { ListVisibility.setNewDefault(ctx, Who.ME) }
    Choice(tr("My friends"), tr("Friends you added in the app."), now == Who.FRIENDS, true) { ListVisibility.setNewDefault(ctx, Who.FRIENDS) }
    Choice(
        tr("Friends + anyone with the link"), tr("Also people without the app, in their browser."),
        now == Who.LINK, true
    ) { ListVisibility.setNewDefault(ctx, Who.LINK) }
}
