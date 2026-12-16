package com.wishlist.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * The app's half of tests/shared/same-answers.json (ROADMAP S0.2): Fetch.kt and Occasion.kt must give the answers
 * listed there, the same ones web/parse.js and web/occasion.js give (tests/shared/test.js checks those).
 */
class SameAnswersTest {
    private val cases: JSONObject = run {
        // Gradle runs the tests in app/; from the repository root it is one folder up.
        val f = listOf("../tests/shared/same-answers.json", "tests/shared/same-answers.json").map(::File).first { it.exists() }
        JSONObject(f.readText())
    }

    private fun rows(name: String): List<JSONArray> = cases.getJSONArray(name).let { a -> (0 until a.length()).map { a.getJSONArray(it) } }

    @Test fun prices() {
        for (r in rows("toNum")) {
            val want = if (r.isNull(1)) null else r.getDouble(1)
            assertEquals("toNum \"${r.getString(0)}\"", want, r.getString(0).toNum())
        }
    }

    @Test fun currencies() {
        for (r in rows("currency")) assertEquals("${r.getString(0)} on ${r.getString(1)}", r.getString(2), currencyOf(r.getString(0), r.getString(1)))
    }

    /** Links (30 November 2026): Amazon's product code in any case, "ref" and "th" parts dropped. */
    @Test fun links() {
        for (r in rows("cleanUrl")) assertEquals(r.getString(0), r.getString(1), cleanUrl(r.getString(0)))
    }

    /** Whole product pages (2.178): the same page, the same price, currency and "the page named the currency itself". */
    @Test fun pages() {
        val a = cases.getJSONArray("pages")
        for (i in 0 until a.length()) {
            val pg = a.getJSONObject(i)
            val name = pg.getString("name")
            // "size": the wish's own size (owner, 7 December 2026: sizes with their own price).
            val got = parsePage(org.jsoup.Jsoup.parse(pg.getString("html"), pg.getString("url")), pg.getString("host"), pg.getInt("status"), pg.optString("size"))
            assertEquals("$name: price", if (pg.isNull("price")) null else pg.getDouble("price"), got?.price)
            if (pg.has("currency")) assertEquals("$name: currency", pg.getString("currency"), got?.currency)
            if (pg.has("sure")) assertEquals("$name: sure", pg.getBoolean("sure"), got?.currencySure)
            // Where on the page the price was read (owner, 23 November 2026: "same place on the page").
            if (pg.has("src")) assertEquals("$name: src", pg.getString("src"), got?.src)
            // Sold out (6 December 2026): "out" = the whole product, "in" = can be bought, "unsure" = not marked.
            if (pg.has("stock")) assertEquals("$name: stock", pg.getString("stock"), when (got?.soldOut) { true -> "out"; false -> "in"; else -> "unsure" })
            // The shop's description (6 December 2026): the same plain text, cut at the same place.
            if (pg.has("about")) assertEquals("$name: about", pg.getString("about"), got?.about)
            if (pg.has("product")) assertEquals("$name: product", pg.getBoolean("product"), got?.product)
            if (pg.has("image")) assertEquals("$name: image", pg.getString("image"), got?.image)
            // The photo row (16 December 2026): the same photos, in the same order.
            if (pg.has("images")) assertEquals("$name: images", pg.getJSONArray("images").let { a -> (0 until a.length()).map { a.getString(it) } }, got?.images)
            // The shop's sizes with their own price, and the one size the link names.
            if (pg.has("sizes")) {
                val want = pg.getJSONArray("sizes").let { z -> (0 until z.length()).map { z.getJSONArray(it).let { p -> p.getString(0) to p.getDouble(1) } } }
                assertEquals("$name: sizes", want, got?.sizes)
            }
            // The cross-check (owner, 7 December 2026): the price printed right after the product's name.
            if (pg.has("check")) assertEquals("$name: check", pg.getString("check"), got?.check)
            if (pg.has("linkSize")) assertEquals("$name: linkSize", pg.getString("linkSize"), got?.size)
        }
    }

    @Test fun occasions() {
        for (r in rows("occasion")) {
            val o = Occasion.fromJson(r.getJSONObject(0))
            val today = LocalDate.parse(r.getString(1))
            assertEquals("${r.getJSONObject(0)} on $today", r.getString(2), Occasions.line(o, today) ?: "")
        }
    }
}
