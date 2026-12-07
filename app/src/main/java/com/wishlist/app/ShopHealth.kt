package com.wishlist.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/*
 * The shop health list (owner, 7 December 2026, "never wrong silently"; docs/decisions/prices.md, last section): how
 * this phone's price checks went per shop and day (a price read, no price on the page, couldn't load, refused, the
 * cross-check doubted it). Only the shop's name ("zalando.nl") and counts: no links, wishes or anything about the
 * person. Once a day the earlier days go to the server (wl_shop_health_add, supabase-reports.sql), where Claude reads
 * which shops need work. Days that can't be sent are kept a week. Checks: ShopHealthTest.
 */
object ShopHealth {
    const val OK = "ok"
    const val NONE = "none"
    const val FAIL = "fail"
    const val BLOCKED = "blocked"
    const val DOUBT = "doubt"
    private val KINDS = listOf(OK, NONE, FAIL, BLOCKED, DOUBT)
    private const val KEY = "shop_health"
    private const val MAX_SHOPS = 60
    private const val KEEP_DAYS = 7L

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    private fun all(c: Context): JSONObject = try {
        JSONObject(prefs(c).getString(KEY, null) ?: "{}")
    } catch (e: org.json.JSONException) { JSONObject() }

    private fun save(c: Context, o: JSONObject) { prefs(c).edit().putString(KEY, o.toString()).apply() }

    private fun today() = java.time.LocalDate.now().toString()

    /** One price check of [url] went [what] (one of the kinds above). */
    @Synchronized fun note(c: Context, url: String, what: String, day: String = today()) {
        val host = ShopPlaces.hostOf(url)
        if (host.isEmpty() || what !in KINDS) return
        val o = all(c)
        val d = o.optJSONObject(day) ?: JSONObject().also { o.put(day, it) }
        val h = d.optJSONObject(host) ?: (if (d.length() >= MAX_SHOPS) return else JSONObject().also { d.put(host, it) })
        h.put(what, h.optInt(what) + 1)
        save(c, o)
    }

    /** What is ready to send: the days before [day], added up per shop ([{"h": "zalando.nl", "ok": 3, …}, …]). */
    @Synchronized internal fun due(c: Context, day: String = today()): JSONArray {
        val o = all(c)
        val sum = LinkedHashMap<String, IntArray>()
        for (k in o.keys()) {
            if (k >= day) continue
            val d = o.optJSONObject(k) ?: continue
            for (host in d.keys()) {
                val h = d.optJSONObject(host) ?: continue
                val n = sum.getOrPut(host) { IntArray(KINDS.size) }
                KINDS.forEachIndexed { i, kind -> n[i] += h.optInt(kind) }
            }
        }
        val rows = JSONArray()
        sum.entries.take(MAX_SHOPS).forEach { (host, n) ->
            rows.put(JSONObject().put("h", host).also { r -> KINDS.forEachIndexed { i, kind -> if (n[i] > 0) r.put(kind, n[i]) } })
        }
        return rows
    }

    /** Forgets the days before [day] (sent), or only those older than a week (couldn't be sent). */
    @Synchronized internal fun forget(c: Context, day: String, sent: Boolean) {
        val o = all(c)
        val oldest = java.time.LocalDate.parse(day).minusDays(KEEP_DAYS).toString()
        o.keys().asSequence().toList().filter { it < (if (sent) day else oldest) }.forEach { o.remove(it) }
        save(c, o)
    }

    /** Sends the earlier days, at most once a day (after a price check). */
    suspend fun send(c: Context, day: String = today()) {
        val rows = due(c, day)
        if (rows.length() == 0) return
        try {
            Cloud.rpc("wl_shop_health_add", JSONObject().put("p_rows", rows))
            forget(c, day, sent = true)
        } catch (e: java.io.IOException) {
            forget(c, day, sent = false)
        } catch (e: CloudException) {
            forget(c, day, sent = false)
        }
    }
}
