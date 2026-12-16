package com.wishlist.app

import kotlin.math.abs
import org.jsoup.nodes.Document

// The shop's own product data and the price shown on its page, leaving out other products (a part of price reading
// since the data rebuild, owner 19 November 2026; nothing in it changed). Same rules as web/parse.js (Rule 2).

/** What the shop's own product data (JSON-LD, schema.org) says: the product itself, never "related" products. */
internal data class LdProduct(
    val name: String, val image: String, val price: Double?, val currency: String, val soldOut: Boolean? = null, val desc: String = "",
    /** Every photo in the product data (owner, 16 December 2026; FetchPhotos.kt). */
    val images: List<String> = emptyList(),
    /** Every price the shop's data lists for its sizes or colours, when none of them could be chosen as this page's. */
    val prices: List<Double> = emptyList(),
    /**
     * The shop's sizes with their own price, in the shop's order, only when they don't all cost the same (owner,
     * 7 December 2026, "sizes with their own price"; prices.md): what "Which size?" offers.
     */
    val sizes: List<Pair<String, Double>> = emptyList(),
    /** The one shop size the link names (Zalando "?size=XS" or one size in "selectedsizes"), else "". */
    val linkSize: String = ""
)

/**
 * True when [amount], read somewhere else on the page, may be this product's price (owner, 7 December 2026: Zalando's
 * jacket at €63.99 got €39.99 from another product's "Normale prijs"): when the shop's data lists prices it couldn't
 * choose between, only one of those. Same rules as mayBe in web/parse-product.js.
 */
internal fun LdProduct?.mayBe(amount: Double): Boolean =
    this == null || price != null || prices.isEmpty() || prices.any { abs(it - amount) <= 0.005 }

/**
 * Sold out (owner, 30 November 2026): only from the shop's own product data (schema.org availability), never from words
 * on the page. True = the whole product is sold out, false = it can be bought, null = unsure. Several offers (sellers,
 * sizes, colours): sold out only when every one says so; one that can be bought is enough for "in stock". Same rules as
 * ldStock in web/parse.js.
 */
private val STOCK_OUT = setOf("outofstock", "soldout", "discontinued")
private val STOCK_IN = setOf("instock", "limitedavailability", "onlineonly", "instoreonly", "preorder", "presale", "backorder")

internal fun ldStock(offers: Any?): Boolean? = when (offers) {
    is org.json.JSONArray -> stockOfAll((0 until offers.length()).map { ldStock(offers.opt(it)) })
    is org.json.JSONObject -> {
        val a = offers.optString("availability").trim().substringAfterLast('/').lowercase()
        when {
            a in STOCK_OUT -> true
            a in STOCK_IN -> false
            else -> ldStock(offers.opt("offers"))
        }
    }
    else -> null
}

/** Many answers as one: any "can be bought" wins; sold out only when every answer is sold out; else unsure. */
internal fun stockOfAll(all: List<Boolean?>): Boolean? = when {
    all.any { it == false } -> false
    all.isNotEmpty() && all.all { it == true } -> true
    else -> null
}

/** True for a JSON-LD @type of Product or ProductGroup (a string or a list). */
private fun ldIsProduct(o: org.json.JSONObject): Boolean {
    val t = o.opt("@type")
    val types = if (t is org.json.JSONArray) (0 until t.length()).map { t.optString(it) } else listOf(t?.toString().orEmpty())
    return types.any { it.endsWith("Product") || it.endsWith("ProductGroup") }
}

/** The top-level objects of one JSON-LD block: itself, a list, or its @graph (not nested properties). */
private fun ldNodes(v: Any?): List<org.json.JSONObject> = when (v) {
    is org.json.JSONArray -> (0 until v.length()).flatMap { ldNodes(v.opt(it)) }
    is org.json.JSONObject -> listOf(v) + ldNodes(v.opt("@graph")).filter { it !== v }
    else -> emptyList()
}

/**
 * A price from schema.org offers: an Offer, a list of them, an AggregateOffer or a priceSpecification. Only a price
 * that is certainly this product's (owner, 23 November 2026, after bol.com's "−20%" that was another product): a list of
 * offers with different prices, or an AggregateOffer whose lowest and highest price differ (several sellers, or the
 * cheapest of a family of sizes and colours), gives no price. Same rules as ldPrice in web/parse.js.
 */
private fun ldPrice(offers: Any?): Pair<Double, String>? {
    when (offers) {
        is org.json.JSONArray -> {
            val all = (0 until offers.length()).mapNotNull { ldPrice(offers.opt(it)) }
            if (all.isEmpty()) return null
            return if (all.all { abs(it.first - all[0].first) <= 0.005 }) all[0] else null
        }
        is org.json.JSONObject -> {
            val cur = offers.optString("priceCurrency")
            fun num(k: String) = offers.opt(k)?.toString()?.takeIf { it.isNotBlank() && it != "null" }?.toNum()?.takeIf { it > 0 }
            num("price")?.let { return it to cur }
            num("lowPrice")?.let { low ->
                val high = num("highPrice")
                val count = offers.opt("offerCount")?.toString()?.toIntOrNull()
                // Only one seller, or every seller asks the same: that is the price. Otherwise it is only "from".
                return if ((high == null && (count == null || count <= 1)) || (high != null && abs(high - low) <= 0.005)) low to cur else null
            }
            ldPrice(offers.opt("priceSpecification"))?.let { (n, c) -> return n to c.ifEmpty { cur } }
            ldPrice(offers.opt("offers"))?.let { return it }
            return null
        }
        else -> return null
    }
}

/** Tracking bits a shop or a share adds to a link; they never say which size or colour. */
private val TRACKING = Regex("^(cid|utm_.*|gclid|fbclid|msclkid|ref|ref_|tag|srsltid|_ga|mc_.*|bltgh|promo.*|src|source|campaign)$", RegexOption.IGNORE_CASE)

/** A link split in what identifies a page: the address without the host (no trailing /) and its non-tracking details. */
internal fun linkParts(u: String): Pair<String, Set<String>> {
    val noHash = u.substringBefore('#')
    val path = noHash.substringBefore('?').replace(Regex("^[a-zA-Z]+://[^/]*"), "").trimEnd('/')
    val q = noHash.substringAfter('?', "").split('&').filter { it.isNotBlank() && !TRACKING.matches(it.substringBefore('=')) }.toSet()
    return path to q
}

/**
 * Which variant of a ProductGroup a page is (owner, 23 November 2026: bol.com's link ended in "?cid=…", no variant
 * matched and the family's cheapest price was used): the variant whose address is the page's, with every detail of the
 * variant's link (size=m) also in the page's link; tracking bits are ignored. Two variants matching equally well: none
 * (unsure). Same rules as variantOf in web/parse.js.
 */
internal fun variantOf(variants: List<org.json.JSONObject>, url: String): org.json.JSONObject? {
    val (path, q) = linkParts(url)
    val fits = variants.mapNotNull { v ->
        val u = v.optString("url").ifEmpty { return@mapNotNull null }
        val (vp, vq) = linkParts(u)
        if ((vp == path || (vp.isNotEmpty() && path.endsWith(vp)) || (path.isNotEmpty() && vp.endsWith(path))) && q.containsAll(vq)) v to vq.size else null
    }
    val best = fits.maxOfOrNull { it.second } ?: return null
    val top = fits.filter { it.second == best }
    return if (top.size == 1) top[0].first else null
}

/** The variants whose size is one of the link's details (any detail, split at commas, any case). */
private fun linkSizeHits(variants: List<org.json.JSONObject>, url: String): List<org.json.JSONObject> {
    val named = linkParts(url).second.flatMap { x ->
        val v = try { java.net.URLDecoder.decode(x.substringAfter('=', ""), "UTF-8") } catch (e: IllegalArgumentException) { x.substringAfter('=', "") }
        v.split(',')
    }.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
    if (named.isEmpty()) return emptyList()
    return variants.filter { sizeOf(it).lowercase() in named }
}

/** A variant's size as the shop writes it ("" when it has none). */
private fun sizeOf(v: org.json.JSONObject): String = (v.opt("size") as? String)?.trim().orEmpty()

/**
 * The sizes a link names (owner, 7 December 2026: Zalando's "?selectedsizes=S,M,36,38"): the variants whose size is one
 * of the link's details. Their price, when they all share one; else null. Same rules as sizesPrice in web/parse-product.js.
 */
internal fun sizesPrice(variants: List<org.json.JSONObject>, url: String): Pair<Double, String>? {
    val hits = linkSizeHits(variants, url)
    if (hits.isEmpty()) return null
    val prices = hits.map { ldPrice(it.opt("offers")) ?: return null }
    return if (prices.all { abs(it.first - prices[0].first) <= 0.005 }) prices[0] else null
}

private fun ldImage(v: Any?): String = when (v) {
    is String -> v
    is org.json.JSONArray -> if (v.length() > 0) ldImage(v.opt(0)) else ""
    is org.json.JSONObject -> v.optString("url").ifEmpty { v.optString("contentUrl") }
    else -> ""
}

/**
 * The product in the page's JSON-LD (2.145): the first Product or ProductGroup at the top of a block or in its @graph.
 * A ProductGroup (sizes, colours) takes the variant whose web address is the page's [url], else its own offers, else
 * its first variant's. Null when the page has no product data.
 */
internal fun ldProduct(d: Document, url: String, size: String = ""): LdProduct? {
    for (sc in d.select("script[type=application/ld+json]")) {
        val v = try { org.json.JSONTokener(sc.data().trim()).nextValue() } catch (e: Exception) { continue }
        val p = ldNodes(v).firstOrNull { ldIsProduct(it) } ?: continue
        var price = ldPrice(p.opt("offers"))
        var listed = emptyList<Double>()
        var sizes = emptyList<Pair<String, Double>>()
        var linkSize = ""
        val variants = p.optJSONArray("hasVariant")
        if (variants != null) {
            val list = (0 until variants.length()).mapNotNull { variants.optJSONObject(it) }
            // The wish's own size first (owner, 7 December 2026: "keep the price that's attached to the size"); then
            // this page's own variant; else only a price every variant shares, or the one the sizes in the link share.
            // Never the family's "from" price or the first variant's (another size or colour).
            val mine = if (size.isBlank()) null else list.firstOrNull { sizeOf(it).equals(size.trim(), ignoreCase = true) }
            val here = variantOf(list, url)
            val prices = list.mapNotNull { ldPrice(it.opt("offers")) }
            price = if (mine != null) ldPrice(mine.opt("offers"))
            else if (here != null) ldPrice(here.opt("offers"))
            else if (prices.isNotEmpty() && prices.size == list.size && prices.all { abs(it.first - prices[0].first) <= 0.005 }) prices[0]
            else sizesPrice(list, url)
            if (price == null) listed = prices.map { it.first }.distinct()
            // Every size with its own price, when they don't all cost the same (what "Which size?" offers).
            val all = LinkedHashMap<String, Double>()
            for (v in list) { val s = sizeOf(v); val pr = ldPrice(v.opt("offers")) ?: continue; if (s.isNotEmpty() && s !in all) all[s] = pr.first }
            if (all.values.any { abs(it - all.values.first()) > 0.005 }) sizes = all.map { it.key to it.value }
            // The one shop size the link names (it fills in the wish's size, owner).
            linkSize = here?.let { sizeOf(it) }?.takeIf { it.isNotEmpty() }
                ?: linkSizeHits(list, url).map { sizeOf(it) }.distinct().singleOrNull().orEmpty()
        }
        val image = ldImage(p.opt("image")).ifEmpty { ldImage(variants?.optJSONObject(0)?.opt("image")) }
        // The whole product: its own offers and every variant's (never one size or colour on its own).
        val own = ldStock(p.opt("offers"))
        val soldOut = if (variants == null || variants.length() == 0) own
        else stockOfAll((0 until variants.length()).map { ldStock(variants.optJSONObject(it)?.opt("offers")) } + listOfNotNull(own))
        // The shop's own words about the product (owner, 6 December 2026: "About this product" on a wish's page).
        val desc = p.opt("description").let { if (it is String) it else "" }
        val images = ldImages(p.opt("image")).ifEmpty { ldImages(variants?.optJSONObject(0)?.opt("image")) }
        return LdProduct(p.optString("name").trim(), image, price?.first, price?.second.orEmpty(), soldOut, desc, images, listed, sizes, linkSize)
    }
    return null
}

/**
 * The price a shop shows on the page (2.145, the last try before the "Price: €…" words): the first element whose class
 * or id says "price", that holds a short amount with a currency, and isn't an old (crossed-out) price or a delivery
 * cost. Same rules as web/parse.js.
 */
internal fun shownPrice(d: Document, host: String, ok: (Double) -> Boolean = { true }): Pair<Double, String>? {
    var n = 0
    for (e in d.select("[class~=(?i)price], [id~=(?i)price]")) {
        if (++n > 400) break
        val cls = (e.className() + " " + e.id()).lowercase()
        if (OLD_PRICE.containsMatchIn(cls)) continue
        if (foreign(e, d.location())) continue
        if (e.parents().any { it.tagName() in listOf("del", "s", "strike") || OLD_PRICE.containsMatchIn((it.className()).lowercase()) }) continue
        if (e.tagName() in listOf("del", "s", "strike", "script", "style", "meta")) continue
        val t = e.ownText().ifBlank { e.text() }.trim()
        if (t.length > 40 || NOT_A_PRICE.containsMatchIn(t.lowercase())) continue
        val m = SHOWN_PRICE.find(t) ?: continue
        val amount = (m.groupValues[2].ifEmpty { m.groupValues[3] }).toNum() ?: continue
        if (amount <= 0 || !ok(amount)) continue
        return amount to currencyOf(t, host)
    }
    return null
}

/**
 * Another product on the page (owner, 8 November 2026: Zalando's "Gesponsord" tile above the product gave a wish its
 * €159,95): an element inside a sponsored, "you might also like" or related block, or inside a link to another page.
 * Its price is never this product's price. Same rules as foreign() in web/parse.js.
 */
private val FOREIGN = Regex("sponsor|gesponsord|recommend|aanbevol|related|similar|you-may|you-might|also-like|ook-leuk|upsell|cross-sell|crosssell|reco-|reco_|carousel")

private fun pathOf(u: String, base: String): String = try {
    val x = java.net.URI(base.ifEmpty { "https://x.invalid/" }).resolve(u.trim().replace(" ", "%20"))
    (x.host.orEmpty()) + (x.path.orEmpty()).trimEnd('/')
} catch (e: Exception) { "" }

internal fun foreign(e: org.jsoup.nodes.Element, base: String): Boolean {
    val here = if (base.isNotEmpty()) pathOf(base, base) else ""
    var a: org.jsoup.nodes.Element? = e
    while (a != null) {
        val tag = a.tagName().lowercase()
        if (tag == "body" || tag == "html") break
        val marks = listOf(a.className(), a.id(), a.attr("aria-label"), a.attr("data-testid")).joinToString(" ").lowercase()
        if (FOREIGN.containsMatchIn(marks)) return true
        if (tag == "a" && here.isNotEmpty()) {
            val h = a.attr("href").trim()
            if (h.isNotEmpty() && !h.startsWith("#") && !h.lowercase().startsWith("javascript:") && pathOf(h, base) != here) return true
        }
        a = a.parent()
    }
    return false
}

/** "€ 39,90", "€39.90", "39,90 €", "£12", "$9.99", "12,50 EUR". */
private val SHOWN_PRICE = Regex("([€\$£])\\s?([0-9][0-9.,]*)|([0-9][0-9.,]*)\\s?(?:€|EUR|£|GBP|USD)")
/** Classes of old prices and price ranges that aren't this product's price now. */
private val OLD_PRICE = Regex("old|was|strike|compare|before|previous|original|crossed|rrp|msrp|list-price|from-price|unit-price|unitprice|price-per|priceper|base-price|baseprice|grundpreis")
/** Amounts that aren't the price: delivery, shipping, free shipping thresholds. */
// Since 23 November 2026 also prices per unit ("€ 2,50 per kg", "/l", "per stuk"): never the product's own price.
private val NOT_A_PRICE = Regex("verzend|bezorg|shipping|delivery|versand|livraison|vanaf|from|per maand|/mnd|p/m|per kg|/kg|per liter|per litre|/l\\b|/ltr|per stuk|/st\\b|p\\.st|per 100|/100")

/*
 * The cross-check (owner, 7 December 2026, "never wrong silently"; prices.md, last section): the prices printed right
 * after the product's name (its h1), where a person reads the price. Since 8 December 2026 (owner's reports: a
 * Zalando perfume read its "Recommended retail price") a price with an old-price label before it ("Original price",
 * "Was", "Adviesprijs", "Gemiddelde prijs", "Vanaf", …) or crossed out is not the price now. "ok" when the reading is
 * one of the current ones (or, when the reading is one of the prices the shop's data lists for its sizes or colours,
 * one of those is), "differs" when not, "" when the page prints no current price there (nothing to check). A reading
 * that differs is marked and never changes a wish. Same rules as nameCheck in web/parse-product.js (Rule 2).
 */
internal fun nameCheck(d: Document, price: Double?, ld: LdProduct?, sized: Boolean = false): String {
    if (price == null) return ""
    val now = pricesNearName(d).filter { it.now(sized) }.map { it.price }
    if (now.isEmpty()) return ""
    val known = ld?.prices.orEmpty() + ld?.sizes.orEmpty().map { it.second }
    fun listed(x: Double) = known.any { abs(it - x) <= 0.005 }
    // The reading itself, or (sizes or colours with their own price) a price of the shop's list next to a reading of that list.
    return if (now.any { abs(it - price) <= 0.005 } || (listed(price) && now.any { listed(it) })) "ok" else "differs"
}

/**
 * The price printed right after the product's name, the first one without an old-price label (owner, 8 December
 * 2026: when a shop's page has no product data, as Zalando's in the hidden browser). With its currency, or null.
 * [sized]: the wish has a size, so a "from" price (the cheapest size) is not its price (owner, 11 December 2026).
 */
internal fun namePrice(d: Document, host: String, sized: Boolean = false, ok: (Double) -> Boolean = { true }): Pair<Double, String>? =
    pricesNearName(d).firstOrNull { it.now(sized) && ok(it.price) }?.let { it.price to currencyOf(it.said, host) }

/** How many characters after the name count as "right after" it. */
private const val NEAR = 160
private val SKIP_TEXT = setOf("script", "style", "noscript", "template")
private val STRUCK = setOf("del", "s", "strike")
private val SPACES = Regex("[\\s\\u00a0\\u2009\\u202f]+")

/**
 * Words before a price that say it isn't the price now (owner, 8 December 2026): an original, recommended, average,
 * lowest or "from" price, in English, Dutch, German and French. Same list as OLD_LABEL in web/parse-product.js.
 */
private val OLD_LABEL = Regex("(?i)\\b(was|voorheen|eerder|origin\\w*|oorspronkelijk\\w*|originele|adviesprijs|advies|rrp|msrp|uvp|recommended|retail|average|gemiddelde|lowest|laagste|normale|normal|regular|reguliere?|vanaf|from|statt|instead|vorher|previously|avant|conseill\\w*)\\b")

/** True when [label], the words just before a price, say it isn't the price now. */
internal fun oldLabel(label: String): Boolean = OLD_LABEL.containsMatchIn(label)

/**
 * "From" words (owner, 9 December 2026: Zalando's "Vanaf € 59,95" when the price depends on the size). Right after the
 * product's name such a price is the shop's price now (the cheapest size); anywhere else on the page it stays an old or
 * other sellers' price (bol.com, 2.282). Same list as FROM_LABEL in web/parse-product.js.
 */
private val FROM_LABEL = Regex("(?i)\\b(vanaf|from|ab)\\b")

/** The words just before [start] in [text] (at most 40 characters, and never past the price before them). */
internal fun labelBefore(text: String, start: Int): String {
    val w = text.substring(maxOf(0, start - 40), start)
    val last = SHOWN_PRICE.findAll(w).lastOrNull() ?: return w
    return w.substring(last.range.last + 1)
}

/** Stands where another product starts (a link to another page, a recommended block): the words after the name end there. */
private const val OTHER = "\u0001"

/**
 * An element's words, each piece of text with one space between (also between elements), scripts left out; crossed-out
 * text starts with "was". [other]: elements that belong to another product, written as [OTHER] (owner, 9 December
 * 2026: a Zalando jacket read the "Normale prijs" of a recommended jacket below it).
 */
internal fun words(e: org.jsoup.nodes.Element, other: ((org.jsoup.nodes.Element) -> Boolean)? = null): String {
    val out = ArrayList<String>()
    fun walk(n: org.jsoup.nodes.Node, struck: Boolean) {
        for (c in n.childNodes()) when (c) {
            is org.jsoup.nodes.TextNode -> c.wholeText.replace(SPACES, " ").trim().let { if (it.isNotEmpty()) out.add(if (struck) "was $it" else it) }
            is org.jsoup.nodes.Element -> c.tagName().lowercase().let { t ->
                if (t in SKIP_TEXT) Unit else if (other != null && other(c)) out.add(OTHER) else walk(c, struck || t in STRUCK)
            }
        }
    }
    walk(e, false)
    return out.joinToString(" ")
}

/**
 * A price right after the product's name: the amount, whether a label or crossing out says it isn't the price now, the
 * text it was in, and whether a "from" word stands before it ([from]: the cheapest size's price).
 */
internal data class Near(val price: Double, val old: Boolean, val said: String, val from: Boolean = false) {
    /**
     * The price now. With a size on the wish ([sized]) a "from" price is not (owner, 11 December 2026: the LEANNE
     * blazer in size S showed Zalando's "Vanaf € 84,43" of another size; the wish keeps its size's price instead).
     */
    fun now(sized: Boolean): Boolean = !old && !(sized && from)
}

/**
 * The words right after the product's name (in the nearest block, up to 4 levels up, that has a price), or "". They
 * end where another product starts (a link to another page, a recommended block: [foreign]).
 */
internal fun textNearName(d: Document): String {
    val h = d.select("h1").firstOrNull { !foreign(it, d.location()) && words(it).isNotEmpty() } ?: return ""
    val other: (org.jsoup.nodes.Element) -> Boolean = { foreign(it, d.location()) }
    val name = words(h, other)
    var a: org.jsoup.nodes.Element = h
    repeat(4) {
        a = a.parent() ?: return ""
        if (a.tagName().lowercase() in listOf("body", "html")) return ""
        val t = words(a, other)
        val at = t.indexOf(name)
        if (at >= 0) {
            val rest = t.substring(at + name.length).substringBefore(OTHER).take(NEAR)
            if (SHOWN_PRICE.containsMatchIn(rest)) return rest
        }
    }
    return ""
}

/** The prices in the first [NEAR] characters after the product's name. */
internal fun pricesNearName(d: Document): List<Near> {
    val rest = textNearName(d)
    var from = 0
    return SHOWN_PRICE.findAll(rest).mapNotNull { m ->
        val label = rest.substring(from, m.range.first)
        from = m.range.last + 1
        // A "from" price right after the name is the price now (the cheapest size), other old-price labels are not.
        (m.groupValues[2].ifEmpty { m.groupValues[3] }).toNum()?.takeIf { it > 0 }
            ?.let { Near(it, oldLabel(label.replace(FROM_LABEL, " ")), m.value, FROM_LABEL.containsMatchIn(label)) }
    }.toList()
}
