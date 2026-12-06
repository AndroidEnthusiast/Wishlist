package com.wishlist.app

import android.content.Context
import org.json.JSONObject

/**
 * For givers: when a gift you reserved on a friend's wishlist is taken off it (the friend deleted it, or made it a
 * private wish), or (2.113) the friend marked it as owned, you get a notification nudging you to pick another gift. The friend never learns that it was reserved.
 *
 * This phone remembers what it reserved on each friend's list (id -> title, "fres_<code>"), because once the wish is
 * gone online its reservation is gone too. [check] compares that with the list as friends see it now; it runs with the
 * bin check in the background ([BinWorker]) and every time a friend's list is refreshed on screen.
 */
object FriendWatch {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)
    private fun key(code: String) = "fres_$code"

    private fun read(c: Context, code: String): Map<Long, String> = try {
        val o = JSONObject(prefs(c).getString(key(code), null) ?: "{}")
        o.keys().asSequence().associate { it.toLong() to o.getString(it) }
    } catch (e: Exception) {
        emptyMap()
    }

    private fun write(c: Context, code: String, m: Map<Long, String>) {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k.toString(), v) }
        prefs(c).edit().putString(key(code), o.toString()).apply()
    }

    /**
     * The pictures of what this phone reserved (owner, 25 November 2026: "wishes are inherently visual"): wish id to
     * picture, "fresi_<code>", next to the titles (whose format older versions read) and filled in by [check].
     */
    fun images(c: Context, code: String): Map<Long, String> = try {
        val o = JSONObject(prefs(c).getString("fresi_$code", null) ?: "{}")
        o.keys().asSequence().associate { it.toLong() to o.getString(it) }
    } catch (e: Exception) {
        if (e is org.json.JSONException) emptyMap() else throw e
    }

    private fun writeImages(c: Context, code: String, m: Map<Long, String>) {
        val o = JSONObject()
        m.filterValues { it.startsWith("https://") || it.startsWith("http://") }.forEach { (k, v) -> o.put(k.toString(), v) }
        prefs(c).edit().putString("fresi_$code", o.toString()).apply()
    }

    /**
     * Which of the gifts this phone reserved are sold out (6 December 2026: givers see "Sold out" in Gifts I reserved,
     * no notification), "fress_<code>", filled in by [check].
     */
    fun soldOut(c: Context, code: String): Set<Long> =
        prefs(c).getString("fress_$code", null).orEmpty().split(',').mapNotNull { it.toLongOrNull() }.toSet()

    private fun writeSoldOut(c: Context, code: String, s: Set<Long>) =
        prefs(c).edit().putString("fress_$code", s.joinToString(",")).apply()

    /** This phone reserved [w] on the friend's list [code]. */
    @Synchronized
    fun reserved(c: Context, code: String, w: Wish) {
        write(c, code, read(c, code) + (w.id to w.title))
        Asks.clearBought(c, code, w.id)
        if (w.image.isNotBlank()) writeImages(c, code, images(c, code) + (w.id to w.image))
    }

    /** This phone took its reservation away again. */
    @Synchronized
    fun unreserved(c: Context, code: String, id: Long) { write(c, code, read(c, code) - id); Asks.clearBought(c, code, id) }

    /** The friend's list was removed from this phone. */
    fun forget(c: Context, code: String) = prefs(c).edit().remove(key(code)).remove("fresn_$code").remove("fresi_$code").remove("fress_$code").remove("resb_$code").apply().also { GiverDrops.forget(c, code) }

    /** Every list this phone reserved on: code -> (wish id -> title), for "Gifts I reserved" (2.129). */
    fun all(c: Context): Map<String, Map<Long, String>> =
        prefs(c).all.keys.filter { it.startsWith("fres_") }.map { it.removePrefix("fres_") }
            .associateWith { read(c, it) }.filterValues { it.isNotEmpty() }

    /** How a list is called on "Gifts I reserved": "Sam’s wishlist" or its name, remembered when it was last seen. */
    fun label(c: Context, code: String): String = prefs(c).getString("fresn_$code", null).orEmpty()

    /**
     * Compares what this phone reserved on friend [f]'s list with the list now ([list] when it was just fetched, else
     * it is fetched here). A reserved wish that friends can't see any more gives one notification. [mine] are the ids
     * reserved on this phone according to the server, when known: they are remembered too (for example after an update).
     */
    /**
     * Reserved wishes that left list [code] for another of the owner's lists (moved, supabase-collab.sql): wish id to
     * the new list's code. Only asked when a remembered reservation is missing from [list]; nothing when offline.
     */
    suspend fun movedFrom(c: Context, code: String, list: RemoteList): Map<Long, String> {
        val visible = list.wishes.filter { it.bin == 0L && !it.priv }.map { it.id }.toSet()
        if (read(c, code).keys.all { it in visible }) return emptyMap()
        return try {
            val a = org.json.JSONArray(Cloud.rpc("wl_moved_mine", JSONObject().put("p_code", code).put("p_device", Repo.deviceId)))
            (0 until a.length()).map { a.getJSONObject(it) }.associate { it.optLong("item") to it.optString("to") }
                .filterValues { it.isNotBlank() }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    @Synchronized
    fun check(c: Context, f: Friend, list: RemoteList, mine: Set<Long> = emptySet(), moved: Map<Long, String> = emptyMap()) {
        val visible = list.wishes.filter { it.bin == 0L && !it.priv }.associateBy { it.id }
        var m = read(c, f.code)
        val label = list.owner.takeIf { it.isNotBlank() }?.let { tr("%s’s wishlist", it) } ?: list.name.ifBlank { f.name }
        if (label.isNotBlank() && label != label(c, f.code)) prefs(c).edit().putString("fresn_${f.code}", label).apply()
        // (An owned wish is not taken in again: its old reservation stays online and would be told about every time.)
        for (id in mine) visible[id]?.takeIf { !it.got }?.let { if (id !in m) m = m + (id to it.label) }
        // The pictures of what is reserved, as the list shows them now (also for reservations made before 2.291).
        val pics = images(c, f.code)
        val fresh = m.keys.mapNotNull { id -> visible[id]?.image?.takeIf { it.isNotBlank() }?.let { id to it } }.toMap()
        if (fresh.any { (id, img) -> pics[id] != img }) writeImages(c, f.code, pics.filterKeys { it in m } + fresh)
        // Which of them are sold out now.
        val sold = m.keys.filter { (visible[it]?.sold ?: 0L) > 0L }.toSet()
        if (sold != soldOut(c, f.code)) writeSoldOut(c, f.code, sold)
        for ((id, title) in m) {
            val now = visible[id]
            // Still on the list and not owned: nothing to say.
            if (now != null && !now.got) continue
            // Moved to another of the friend's lists (owner, 7 November 2026): the reservation went along, so this
            // phone follows it there quietly instead of saying it's gone.
            val to = moved[id]
            if (now == null && to != null && to != f.code) {
                write(c, to, read(c, to) + (id to title))
                if (label(c, to).isBlank()) label(c, f.code).takeIf { it.isNotBlank() }?.let { prefs(c).edit().putString("fresn_$to", it).apply() }
                m = m - id
                continue
            }
            // Received by the friend after the occasion (2.128): a thank-you, not "pick another gift".
            // Bought by the friend themselves (self, 2.336): "already owned" below, not a thank-you.
            val recv = list.wishes.firstOrNull { it.id == id && it.recv > 0L }
            if (recv != null && !recv.self) {
                Alerts.notifyThanks(c, f.code, id, title, list.owner.ifBlank { list.name.ifBlank { f.name } })
                m = m - id
                continue
            }
            // Taken off, or (2.113, owner) marked as owned by the friend: say so once, so nobody buys a duplicate.
            // One notification for both (owner, 2.126), naming whose list it was.
            val place = list.owner.takeIf { it.isNotBlank() }?.let { tr("%s’s wishlist", it) } ?: ("“" + list.name.ifBlank { f.name } + "”")
            Alerts.notifyGiftLost(c, f.code, gift = false, id = id, title = title, image = (now ?: recv)?.image.orEmpty(), place = place, owned = now != null || recv != null)
            m = m - id
        }
        write(c, f.code, m)
        // Price drop for givers (2.334): the list's prices of what is still reserved by this phone.
        GiverDrops.check(c, f.code, label.ifBlank { f.name }, m.keys, list.wishes)
        // 7 days before the list's occasion (2.128): a reminder of what you reserved there.
        val titles = m.keys.mapNotNull { visible[it]?.takeIf { w -> !w.got }?.label }
        Reminders.giver(c, f.code, gift = false, occ = list.occ, owner = list.owner, listName = list.name.ifBlank { f.name }, titles = titles)
    }

    /**
     * The background check of every friend's list ([only]: just these; null: all). A list that can't be loaded (or
     * isn't shared any more) is skipped. Returns the lists that were looked at.
     */
    suspend fun checkAll(c: Context, only: Set<String>? = null): Set<String> {
        val handled = HashSet<String>()
        for (code in codes(c)) {
            // The background check asks only about lists that changed (Pulse.kt, ROADMAP S3.3).
            if (only != null && code !in only) continue
            val f = Repo.friends.firstOrNull { it.code == code } ?: Friend(code, "")
            if (read(c, f.code).isEmpty()) { handled += code; continue }
            val list = try {
                Cloud.fetchList(f.code)
            } catch (e: Exception) {
                // Offline or the server is away: nothing is concluded (never "removed" because of a bad connection).
                if (e is kotlinx.coroutines.CancellationException) throw e
                continue
            }
            if (list == null) { listGone(c, f.code); handled += code; continue }
            check(c, f, list, moved = movedFrom(c, f.code, list))
            handled += code
        }
        return handled
    }

    /**
     * The server says list [code] is gone (deleted, or no longer shared) while this phone had gifts reserved there
     * (owner, 6 December 2026, the experience review: "One notification"): one notification, "Sam’s wishlist was
     * removed. The 2 gifts you reserved there are free again.", and they leave Gifts I reserved. Once: what this phone
     * remembered about the list is forgotten.
     */
    @Synchronized
    fun listGone(c: Context, code: String) {
        val n = read(c, code).size
        if (n == 0) return
        val place = label(c, code).ifBlank { tr("A wishlist") }
        forget(c, code)
        Alerts.notifyListGone(c, code, place, n)
    }

    /** Every list this phone reserved on (also friends' lists opened from the Friends tab). */
    fun codes(c: Context): List<String> = prefs(c).all.keys.filter { it.startsWith("fres_") }.map { it.removePrefix("fres_") }
}
