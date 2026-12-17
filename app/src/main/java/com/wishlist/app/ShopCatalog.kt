package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.Normalizer

/*
 * The shopping tab's shops (owner, 16–17 December 2026; docs/decisions/shopping.md, "Step 2"): about 580 shops that
 * ship to the Netherlands in 10 kinds, with full-colour logos made and checked every day on GitHub
 * (tests/shops/check.js).
 *  - The list comes with the app (assets/shops, a copy of web/shops/shops.json and status.json), so the tab works
 *    offline on day one; opening the tab fetches the newest list and which shops work, at most once a day.
 *  - Logos all at once on Wi-Fi (owner's choice), kept on the phone; only the ones whose fingerprint (`v`) changed
 *    are fetched again. Until a logo is there the tile shows the shop's name in its own colour; "Download now" uses
 *    mobile data.
 *  - A broken shop (status ok: false) is hidden everywhere, also in Recently opened, and comes back by itself.
 *  - Recently opened: the last 5, with Clear (owner).
 * The pure parts (reading, kinds, search, Recently opened) are plain functions, checked in ShopCatalogTest.
 */

data class CatShop(val id: String, val name: String, val url: String, val kinds: List<String>) {
    val shop: Shop get() = Shop(name, url)
    val host: String get() = shop.host
}

data class ShopKind(val id: String, val name: String)

/** What the daily check said: works, has a sharp logo, the tile's colour, the logo's fingerprint. */
data class ShopState(val ok: Boolean = true, val logo: Boolean = false, val fill: String? = null, val v: String? = null)

/** The shop list as read from shops.json. */
data class ShopList(val kinds: List<ShopKind>, val shops: List<CatShop>)

internal fun parseShopList(raw: String): ShopList? = try {
    val o = JSONObject(raw)
    val k = o.getJSONArray("kinds")
    val s = o.getJSONArray("shops")
    ShopList(
        (0 until k.length()).map { k.getJSONObject(it) }.map { ShopKind(it.getString("id"), it.getString("name")) },
        (0 until s.length()).map { s.getJSONObject(it) }.mapNotNull { j ->
            val url = j.optString("url")
            if (!url.startsWith("https://")) null
            else CatShop(j.getString("id"), j.getString("name"), url, j.optJSONArray("kinds")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty())
        }
    ).takeIf { it.shops.isNotEmpty() && it.kinds.isNotEmpty() }
} catch (e: org.json.JSONException) { null }

internal fun parseShopStatus(raw: String): Map<String, ShopState> = try {
    val o = JSONObject(raw).getJSONObject("shops")
    o.keys().asSequence().associateWith { id ->
        val j = o.getJSONObject(id)
        ShopState(j.optBoolean("ok", true), j.optBoolean("logo", false), j.optString("fill").ifEmpty { null }, j.optString("v").ifEmpty { null })
    }
} catch (e: org.json.JSONException) { emptyMap() }

/** For search: lower case, no accents ("Samsøe" finds "samsoe", "Estée" finds "estee"). */
internal fun foldName(s: String): String =
    Normalizer.normalize(s.lowercase().replace("ø", "o").replace("æ", "ae").replace("&", " and "), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace(Regex("[^a-z0-9 ]"), "")

/**
 * The shops for what was typed: names that start with it first, then names containing it, then the shops of a kind
 * whose name matches ("tech", "toys"). Hidden shops never.
 */
internal fun searchShops(list: ShopList, shown: List<CatShop>, q: String): List<CatShop> {
    val f = foldName(q).trim()
    if (f.isEmpty()) return emptyList()
    val bare = f.replace(" ", "")
    fun name(s: CatShop) = foldName(s.name).replace(" ", "")
    // A typed address ("coolblue.nl", "www.hema.nl/...") finds its shop by its address too.
    val typedHost = q.trim().lowercase().removePrefix("https://").removePrefix("http://").removePrefix("www.").substringBefore('/')
    fun byHost(s: CatShop) = '.' in typedHost && s.host.removePrefix("www.").startsWith(typedHost)
    val starts = shown.filter { name(it).startsWith(bare) || byHost(it) }
    val has = shown.filter { it !in starts && name(it).contains(bare) }
    val kinds = list.kinds.filter { k -> foldName(k.name).split(" ").any { it.startsWith(f) } }.map { it.id }.toSet()
    val ofKind = shown.filter { it !in starts && it !in has && it.kinds.any { k -> k in kinds } }.sortedBy { foldName(it.name) }
    return starts.sortedBy { foldName(it.name) } + has.sortedBy { foldName(it.name) } + ofKind
}

/** Recently opened after opening [host]: it moves to the front, the last [max] kept. */
internal fun recentAfter(recent: List<String>, host: String, max: Int = 5): List<String> =
    (listOf(host) + recent.filter { it != host }).take(max)

/** The first letter a shop is filed under in A–Z ("& Other Stories" under O, digits under "#"). */
internal fun azLetter(name: String): String =
    foldName(name.trimStart { !it.isLetterOrDigit() }).trim().firstOrNull()?.takeIf { it in 'a'..'z' }?.uppercase() ?: "#"

/** Whether a logo needs fetching: there is one, and the phone has none or an older one. */
internal fun needsLogo(st: ShopState?, haveV: String?, haveFile: Boolean): Boolean =
    st != null && st.ok && st.logo && (!haveFile || (st.v != null && st.v != haveV))

object ShopCatalog {
    /** The web pages where the list and the logos live (GitHub Pages, web/shops). */
    const val BASE = Config.SHARE_URL + "shops/"
    private const val EVERY = 24L * 3600 * 1000

    /** The big ones, first for a new person (owner: "A Popular shelf"), the starter shops of before. */
    val popular = listOf(
        "bol-com", "amazon", "coolblue", "zalando", "ikea", "wehkamp", "hema", "de-bijenkorf", "intertoys", "lego",
        "decathlon", "douglas", "rituals", "nike", "handm", "apple"
    )

    /** Goes up when the list, the states or a logo changed, so the tab redraws. */
    var version by mutableIntStateOf(0)
        private set

    private var list: ShopList? = null
    private var states: Map<String, ShopState> = emptyMap()

    private fun dir(c: Context) = File(c.filesDir, "shops").apply { mkdirs() }
    private fun logos(c: Context) = File(dir(c), "logos").apply { mkdirs() }
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    private fun read(c: Context, name: String): String? =
        File(dir(c), name).takeIf { it.exists() }?.readText()
            ?: try { c.assets.open("shops/$name").bufferedReader().use { it.readText() } } catch (e: java.io.IOException) { null }

    /** The list (the newest on the phone, else the one that came with the app). */
    fun list(c: Context): ShopList {
        list?.let { return it }
        val l = read(c, "shops.json")?.let { parseShopList(it) }
            ?: c.assets.open("shops/shops.json").bufferedReader().use { parseShopList(it.readText()) }
            ?: ShopList(emptyList(), emptyList())
        states = read(c, "status.json")?.let { parseShopStatus(it) }.orEmpty()
        list = l
        return l
    }

    fun state(c: Context, id: String): ShopState? { list(c); return states[id] }

    /** The shops that work (hidden: the ones the daily check found broken). */
    fun shown(c: Context): List<CatShop> = list(c).shops.filter { states[it.id]?.ok != false }

    fun byHost(c: Context, host: String): CatShop? = host.removePrefix("www.").let { h -> list(c).shops.firstOrNull { it.host == h } }

    /** The shop's logo on the phone, or null (then the name tile shows). */
    fun logoFile(c: Context, id: String): File? = File(logos(c), "$id.webp").takeIf { it.exists() && states[id]?.logo == true }

    /** Shops whose logo isn't on the phone yet: "Logos download on Wi-Fi" shows while any are missing. */
    fun missingLogos(c: Context): Int = shown(c).count { needsLogo(states[it.id], null, File(logos(c), "${it.id}.webp").exists()) }

    // ---- Recently opened (owner: the last 5, with Clear) ----
    fun recent(c: Context): List<String> = try {
        JSONArray(prefs(c).getString("shop_recent", "[]")).let { a -> (0 until a.length()).map { a.getString(it) } }
    } catch (e: org.json.JSONException) { emptyList() }

    fun opened(c: Context, s: Shop) {
        if (s.host.isEmpty()) return
        prefs(c).edit().putString("shop_recent", JSONArray(recentAfter(recent(c), s.host)).toString()).apply()
        version++
    }

    fun clearRecent(c: Context) { prefs(c).edit().remove("shop_recent").apply(); version++ }

    /**
     * The newest list and states (at most once a day, or [force]), then the logos that are missing or changed: on
     * Wi-Fi, or with [mobileData] ("Download now"). Offline: what the phone has stays.
     */
    suspend fun refresh(c: Context, force: Boolean = false, mobileData: Boolean = false) = withContext(Dispatchers.IO) {
        if (Crash.onComputer) return@withContext
        val p = prefs(c)
        if (force || System.currentTimeMillis() - p.getLong("shops_at", 0L) > EVERY) {
            try {
                val l = get(BASE + "shops.json")?.takeIf { parseShopList(it) != null }
                val s = get(BASE + "status.json")?.takeIf { parseShopStatus(it).isNotEmpty() }
                l?.let { File(dir(c), "shops.json").writeText(it) }
                s?.let { File(dir(c), "status.json").writeText(it) }
                if (l != null || s != null) { list = null; p.edit().putLong("shops_at", System.currentTimeMillis()).apply(); version++ }
            } catch (e: java.io.IOException) { /* offline: the copy on the phone */ }
        }
        if (mobileData || onWifi(c)) fetchLogos(c)
    }

    private fun fetchLogos(c: Context) = fetchLogos(c) { id ->
        val res = org.jsoup.Jsoup.connect(BASE + "logos/$id.webp").ignoreContentType(true).ignoreHttpErrors(true)
            .timeout(8000).maxBodySize(256 * 1024).execute()
        res.bodyAsBytes().takeIf { res.statusCode() == 200 && it.size >= 100 }
    }

    /**
     * Downloads the logos the phone lacks with [fetch] (the logo file, or null when the web pages have none). A
     * missing logo skips only that one; a lost connection (IOException) stops the rest until next time (17 December
     * 2026: an error answer used to end the whole download). Returns how many were saved.
     */
    internal fun fetchLogos(c: Context, fetch: (String) -> ByteArray?): Int {
        val have = prefs(c).getString("shop_logo_v", "{}")!!.let { try { JSONObject(it) } catch (e: org.json.JSONException) { JSONObject() } }
        var got = 0
        for (s in shown(c)) {
            val st = states[s.id]
            val f = File(logos(c), "${s.id}.webp")
            if (!needsLogo(st, have.optString(s.id).ifEmpty { null }, f.exists())) continue
            try {
                val bytes = fetch(s.id) ?: continue
                f.writeBytes(bytes)
                st?.v?.let { have.put(s.id, it) }
                if (++got % 20 == 0) version++
            } catch (e: java.io.IOException) { break } // the connection went: the rest next time
        }
        prefs(c).edit().putString("shop_logo_v", have.toString()).apply()
        if (got > 0) version++
        return got
    }

    private fun get(u: String): String? {
        val res = org.jsoup.Jsoup.connect(u).ignoreContentType(true).timeout(8000).maxBodySize(1024 * 1024).execute()
        return if (res.statusCode() == 200) res.body() else null
    }

    fun onWifi(c: Context): Boolean = try {
        val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true
    } catch (e: SecurityException) { false }
}
