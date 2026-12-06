package com.wishlist.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Shopping list by shop (owner, 26 November and 6 December 2026; `docs/decisions/five-features.md` part 5): your own
 * open wishes grouped by the shop they come from, to order several from one shop in one go.
 *
 * - **Which wishes:** every open wish of all your lists (not owned, not in the bin, not received), private ones too; a
 *   wish on several of your lists once. Opened from a list's ⋮, only that list's.
 * - **Which shop:** the link's host without "www."; **known short links go to their shop** (amzn.to, a.co: Amazon, the
 *   Amazon you use most; etsy.me: Etsy; s.click.aliexpress.com, a.aliexpress.com: AliExpress); everything else (no
 *   link, an unknown short link) in **"Other"**, last. Cards with **most wishes first**.
 * - **Totals only of the ticked prices**, one per currency ("€45.00 + £12.00"), never converted; a 2× wish twice.
 * - **Ordering**: "Order at …" opens the ticked products one by one in the browser (Chrome, with your login and
 *   basket); back in the app "Next (2 of 3)" opens the next; after the last "Mark these 3 as bought?". Where you are
 *   is kept on the phone ([Order], "shop_order"), so it survives the app being closed while you shop.
 *
 * The page is ShoppingScreen.kt, its state holder ShoppingModel.kt; checks: ShoppingListTest.
 */
object ShoppingList {
    /** The card of one shop: its host ("" = Other) and its wishes. */
    data class Shop(val host: String, val wishes: List<Wish>) {
        val other: Boolean get() = host.isEmpty()
    }

    /** Short links that belong to a known shop, to the shop's host (null: an Amazon short link, see [group]). */
    private val SHORT = mapOf(
        "amzn.to" to null, "amzn.eu" to null, "amzn.asia" to null, "a.co" to null,
        "etsy.me" to "etsy.com",
        "s.click.aliexpress.com" to "aliexpress.com", "a.aliexpress.com" to "aliexpress.com"
    )

    /** Other short-link services: their shop is unknown, so "Other". */
    private val UNKNOWN_SHORT = setOf("bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "rb.gy", "cutt.ly", "is.gd", "shorturl.at")

    /** The link's host without "www.", lower case; "" without a usable http(s) link. */
    fun host(url: String): String {
        val u = url.trim()
        if (!u.startsWith("http://", true) && !u.startsWith("https://", true)) return ""
        return try {
            java.net.URI(u).host.orEmpty().lowercase().removePrefix("www.").removePrefix("m.")
        } catch (e: java.net.URISyntaxException) {
            ""
        }
    }

    private fun isAmazon(h: String) = Regex("^(smile\\.)?amazon\\.[a-z.]+$").matches(h)

    /** The shop of one link: [amazon] is the Amazon to use for Amazon's short links. "" = Other. */
    fun shopOf(url: String, amazon: String): String {
        val h = host(url)
        if (h.isEmpty() || h in UNKNOWN_SHORT) return ""
        if (h in SHORT) return SHORT[h] ?: amazon
        return h.removePrefix("smile.")
    }

    /** The wishes the page shows: open ones, each wish once (a copy on another list is the same wish). */
    fun open(wishes: List<Wish>): List<Wish> =
        wishes.filter { !it.got && it.bin == 0L && it.recv == 0L }.distinctBy { it.id }

    /** The cards: one per shop, most wishes first (then by name), Other last. */
    fun group(wishes: List<Wish>): List<Shop> {
        val ws = open(wishes)
        // The Amazon you use most, for amzn.to links; amazon.com when you have none.
        val amazon = ws.map { host(it.url).removePrefix("smile.") }.filter { isAmazon(it) }
            .groupingBy { it }.eachCount().maxWithOrNull(compareBy<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key })?.key
            ?: "amazon.com"
        val by = ws.groupBy { shopOf(it.url, amazon) }
        val shops = by.filterKeys { it.isNotEmpty() }.map { (h, l) -> Shop(h, l) }
            .sortedWith(compareByDescending<Shop> { it.wishes.size }.thenBy { it.host })
        return shops + listOfNotNull(by[""]?.let { Shop("", it) })
    }

    /** The total of the ticked wishes with a price, one per currency, biggest first; null when none has a price. */
    fun total(ticked: List<Wish>): String? {
        val sums = homeSums(ticked)
        if (sums.isEmpty()) return null
        return sums.joinToString(" + ") { (cur, sum) -> money(sum, cur) }
    }

    /** The links "Order at …" opens, in the card's order: only wishes with an http(s) link. */
    fun links(ticked: List<Wish>): List<Wish> = ticked.filter { host(it.url).isNotEmpty() }

    // ---- Ordering, one product after the other ----

    /**
     * An order under way: the shop, the wishes (ids) to open and how many are open already ([opened]); when [opened]
     * reaches the end, the page asks "Mark these N as bought?" for [ticked] (also the ticked ones without a link).
     */
    data class Order(val host: String, val ids: List<Long>, val opened: Int, val ticked: List<Long>) {
        val done: Boolean get() = opened >= ids.size
        /** "Next (2 of 3)": the number of the next product. */
        val next: Int get() = opened + 1
    }

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    fun readOrder(c: Context): Order? = try {
        prefs(c).getString("shop_order", null)?.let { s ->
            val o = JSONObject(s)
            fun ids(k: String) = o.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.getLong(it) } }.orEmpty()
            Order(o.getString("host"), ids("ids"), o.getInt("opened"), ids("ticked"))
        }
    } catch (e: org.json.JSONException) {
        Crash.report(e); null
    }

    fun writeOrder(c: Context, o: Order?) {
        val e = prefs(c).edit()
        if (o == null) e.remove("shop_order")
        else e.putString("shop_order", JSONObject().put("host", o.host).put("ids", JSONArray(o.ids)).put("opened", o.opened)
            .put("ticked", JSONArray(o.ticked)).toString())
        e.apply()
    }

    /**
     * Opens [url] in the browser (Chrome on most phones: your login and basket are there, owner 6 December 2026).
     * Only http(s) links; false when nothing could open it.
     */
    fun openInBrowser(c: Context, url: String): Boolean {
        if (host(url).isEmpty()) return false
        return try {
            c.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url.trim()))
                    .addCategory(android.content.Intent.CATEGORY_BROWSABLE)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: android.content.ActivityNotFoundException) {
            Crash.report(e); false
        }
    }
}
