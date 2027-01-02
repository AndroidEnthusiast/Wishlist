package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/**
 * "Delete my profile and data" (ROADMAP S4.7; owner, 12 November 2026; supabase-privacy.sql). Profile, at the very
 * bottom, in red. First what other people are on is handed over, with the same "pick who takes over" step as a gift
 * exchange's hand-over: collab wishlists made here, groups and gift exchanges you organise. Only what nobody else is on
 * is deleted; a gift exchange where nobody else has the app (nobody can organise it) is cancelled. Then the warning
 * ("Delete your profile and data?", with "Save a copy first"), then everything goes: online (own lists and their
 * pictures, the profile photo, the recovery copy, wl_delete_me for the rest) and on this phone (Moved.startFresh).
 */
object DeleteMe {
    /** Something other people are on: [people] who can take over (empty: it is deleted or, an exchange, cancelled). */
    data class Item(val kind: String, val id: String, val name: String, val people: List<Pair<String, String>>)

    /** What needs a decision before deleting: collab wishlists made here, groups and exchanges you organise. */
    suspend fun plan(c: Context): List<Item> {
        val out = ArrayList<Item>()
        val me = Friends.auth(c)?.optString("p_id").orEmpty()
        for (l in Shared.lists) if (l.owner.isNotEmpty()) {
            val people = if (me.isEmpty()) emptyList() else Members.list(c, l).map { it.id to it.name }
            if (people.isNotEmpty()) out += Item("collab", l.code, l.name, people)
        }
        if (me.isNotEmpty()) {
            Groups.refresh(c)
            for (g in Groups.groups) if (g.organiser == me) {
                val people = g.members.filter { it.id != me }.map { it.id to it.name }
                if (people.isNotEmpty()) out += Item("group", g.id, g.name, people)
            }
            Exchanges.refresh(c)
            for (x in Exchanges.list) if (x.organiser == me) {
                val others = x.members.filter { it.id != me }
                if (others.isEmpty()) continue
                // Only people with the app can organise; nobody: it is cancelled (owner, 12 November 2026).
                out += Item("exchange", x.id, x.name, others.filter { !it.web }.map { it.id to it.name })
            }
        }
        return out
    }

    /** Hands over what was picked ([next]: item id to person), then deletes everything online and on this phone. */
    suspend fun run(c: Context, items: List<Item>, next: Map<String, String>) {
        val auth = Friends.auth(c)
        // 1. Hand-overs (the same server calls as the screens use).
        for (it in items) {
            val to = next[it.id] ?: continue
            when (it.kind) {
                "collab" -> Shared.lists.firstOrNull { l -> l.code == it.id }?.let { l -> Members.handOver(c, l, to) }
                "group" -> Groups.leave(c, it.id, to)
                "exchange" -> Exchanges.leave(c, it.id, to)
            }
        }
        // 2. Collab wishlists made here that nobody else is on: deleted for good.
        val handed = items.filter { it.kind == "collab" }.map { it.id }.toSet()
        for (l in Shared.lists) if (l.owner.isNotEmpty() && l.code !in handed) Cloud.deleteList(l.code, l.owner)
        // 3. Your own lists online, with their pictures.
        for (d in Repo.allMine(c)) if (d.code != null) Sync.unpublishStored(d)
        // 4. Your profile photo (a file), and the recovery copy.
        if (auth != null) try {
            PeoplePhotos.save("p/" + auth.optString("p_id"), auth, "wl_pf_photo_url", JSONObject(auth.toString()), null)
        } catch (e: Exception) {
        }
        try {
            val d = RecoveryKey.derive(RecoveryKey.key(c))
            Cloud.rpc("wl_vault_delete", JSONObject().put("p_id", d.id).put("p_proof", d.proof))
        } catch (e: Exception) {
            if (!MineSync.missingFunction(e)) throw e
        }
        // 5. Everything else in one go: the profile and what hangs on it, reservations, "Added by" your name.
        val names = JSONArray()
        for (l in Shared.lists) for (n in setOf(l.me, Shared.lastName)) if (n.isNotBlank()) names.put(JSONObject().put("k", l.key).put("n", n))
        Cloud.rpc(
            "wl_delete_me",
            JSONObject().put("p_id", auth?.optString("p_id").orEmpty()).put("p_token", auth?.optString("p_token").orEmpty())
                .put("p_devices", JSONArray().put(Repo.deviceId)).put("p_names", names)
        )
        // 6. This phone: empty, and the welcome again.
        Moved.startFresh(c)
    }
}

/** Opens the privacy page in the browser (App settings > About, the welcome). */
fun openPrivacy(c: Context) {
    try {
        c.startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(Config.PRIVACY_URL))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (e: Exception) {
    }
}
