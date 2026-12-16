package com.wishlist.app

import org.jsoup.nodes.Document

/*
 * The product's own photos (owner, 16 December 2026: "up to 5", picked in the photo row of Add a wish and Edit wish;
 * docs/decisions/shopping.md). web/parse-product.js productPhotos does exactly the same (Rule 2; SameAnswersTest and
 * tests/shared/test.js check both against the same pages).
 */

private val PHOTO_NOT = Regex("logo|icon|sprite|favicon|placeholder|blank|pixel|badge|spinner|loading", RegexOption.IGNORE_CASE)
private val PHOTO_FILE = Regex("\\.(jpe?g|png|webp|avif)$", RegexOption.IGNORE_CASE)
private val NOT_A_PHOTO_FILE = Regex("\\.(svg|gif)$", RegexOption.IGNORE_CASE)

/** Every photo in the product data (a text, a list, or objects with url / contentUrl). */
internal fun ldImages(v: Any?): List<String> = when (v) {
    is String -> listOf(v)
    is org.json.JSONArray -> (0 until v.length()).flatMap { ldImages(v.opt(it)) }
    is org.json.JSONObject -> v.optString("url").ifEmpty { v.optString("contentUrl") }.let { if (it.isEmpty()) emptyList() else listOf(it) }
    else -> emptyList()
}

/**
 * The main photo [main] first, then the product data's photos [ld] and the page's share tags and product microdata
 * (never another product's tile), without logos, icons, drawings, animations or the same file twice; at most 5.
 */
internal fun productPhotos(main: String, d: Document, ld: List<String>): List<String> {
    val base = d.location()
    val out = mutableListOf<String>()
    val seen = HashSet<String>()
    fun add(raw: String?, always: Boolean) {
        val t = raw.orEmpty().trim()
        if (t.isEmpty()) return
        val abs = try { java.net.URI.create(base).resolve(t.replace(" ", "%20")).toString() } catch (e: IllegalArgumentException) { return }
        val u = secureImage(abs)
        if (!u.startsWith("https://", ignoreCase = true)) return
        val path = u.split('?', '#')[0]
        val last = path.substringAfterLast('/')
        if (!always && (NOT_A_PHOTO_FILE.containsMatchIn(path) || PHOTO_NOT.containsMatchIn(last))) return
        val key = if (PHOTO_FILE.containsMatchIn(path)) path.lowercase() else u
        if (!seen.add(key)) return
        out.add(u)
    }
    if (main.isNotEmpty()) add(main, true)
    ld.forEach { add(it, false) }
    for (e in d.select("meta[property=\"og:image:secure_url\"], meta[property=\"og:image\"], meta[name=\"twitter:image\"], [itemprop=image]")) {
        if (foreign(e, base)) continue
        add(e.attr("content").ifEmpty { e.attr("src") }.ifEmpty { e.attr("href") }, false)
    }
    return out.take(5)
}
