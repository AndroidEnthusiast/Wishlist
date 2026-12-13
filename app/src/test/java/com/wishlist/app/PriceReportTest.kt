package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * "Price is wrong?" (PriceReport, ROADMAP R4): the first lines of a report, and since 7 December 2026 (owner: reports
 * sent online, no files) the page trimmed, never over 300 KB, at most 10 a day from a phone.
 */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PriceReportTest {
    private val w = wish(7, price = 89.95, url = "https://shop.example/jacket?size=m")

    @Test fun itSaysWhatWasAskedAndWhatWasRead() {
        val h = PriceReport.header(w, "plain request", 200, Meta("Jacket", "", "", 79.95, "EUR", product = true, currencySure = true), "2.182", "nl-NL,nl;q=0.9,en;q=0.8")
        assertTrue(h.startsWith("<!-- Wishlist price report\n"))
        assertTrue(h.contains("link: https://shop.example/jacket?size=m\n"))
        assertTrue(h.contains("on the wish: 89.95 EUR\n"))
        assertTrue(h.contains("read from this page: 79.95 EUR (the page named the currency) from ?, cross-check none\n"))
        assertTrue(h.contains("how: plain request, status 200, languages asked: nl-NL"))
        assertTrue(h.contains("app: 2.182\n"))
        assertTrue(h.endsWith("-->\n"))
    }

    @Test fun aPageWithoutAPriceOrABotCheckIsNamed() {
        assertTrue(PriceReport.header(w, "hidden browser", 200, Meta("Jacket", "", "", null, "EUR"), "", "").contains("read from this page: no price, not seen as a product page"))
        assertTrue(PriceReport.header(w, "plain request", 403, Meta("", "", "", null, "USD", true), "", "").contains("blocked"))
        assertTrue(PriceReport.header(w, "plain request", 0, null, "", "").contains("nothing"))
    }

    // Owner, 13 December 2026: a report carries the app's notes on the wish, so the cause of a wrong price can be seen.
    @Test fun itCarriesTheAppsNotes() {
        val h = PriceReport.header(w, "plain request", 200, null, "2.360", "", notes = "own list, believed 54.99 EUR from tags")
        assertTrue(h.contains("app's notes: own list, believed 54.99 EUR from tags\n"))
        assertTrue(!PriceReport.header(w, "plain request", 200, null, "2.360", "").contains("app's notes"))
        val st = PriceWatchRow(7, w.url, 54.99, "EUR", 89.95, false, 139.95, 1000L, 0L, src = "tags")
        val line = PriceFix.notesLine(st, w)
        assertTrue(line, line.startsWith("own list, believed 54.99 EUR from tags, waiting for a second reading of 139.95"))
        assertEquals("own list, never checked", PriceFix.notesLine(null, w))
    }

    // Owner, 13 December 2026: a report also fixes the price; the message names the new price only when it changed.
    @Test fun aFixIsToldOnlyWhenThePriceChanged() {
        assertEquals(null, PriceFix.changed(w, w))
        assertTrue(PriceFix.changed(w, w.copy(price = 139.95))!!.contains("139"))
        assertTrue(PriceFix.changed(w, w.copy(currency = "USD")) != null)
        assertEquals(null, PriceFix.changed(w, w.copy(price = null)))
    }

    @Test fun aLinkCannotEndTheCommentEarly() {
        val h = PriceReport.header(w.copy(url = "https://shop.example/a-->b<script>"), "plain request", 200, null, "", "")
        // One comment only: its end is the last thing in the header.
        assertEquals(h.length - "-->\n".length, h.indexOf("-->"))
    }

    @Test fun thePageIsSentTrimmedWithTheShopsDataKept() {
        val html = """<html><head><title>Jacket</title><style>.a{color:red}</style><script>track("me")</script>
            <script type="application/ld+json">{"@type":"Product","offers":{"price":"63.99"}}</script></head>
            <body onload="x()"><h1 style="color:red">Jacket</h1><svg><path d="M0"/></svg><span>€ 63,99</span></body></html>"""
        val t = PriceReport.trim(html, "https://shop.example/jacket")
        assertTrue(t.contains("application/ld+json") && t.contains("63.99") && t.contains("€ 63,99") && t.contains("<h1>Jacket</h1>"))
        listOf("track(", "color:red", "onload", "<svg", "<style").forEach { assertTrue(it, !t.contains(it)) }
        // Never over the server's limit, the first lines first.
        val big = PriceReport.page("<!-- h -->\n", "<html><body>" + "x".repeat(400_000) + "</body></html>", "https://shop.example/a")
        assertEquals(PriceReport.MAX, big.length)
        assertTrue(big.startsWith("<!-- h -->\n"))
    }

    @Test fun tenADayFromAPhone() {
        val c = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        c.getSharedPreferences("wishlist", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        repeat(10) { PriceReport.counted(c, "2026-12-07") }
        assertEquals(10, PriceReport.sentOn(c, "2026-12-07"))
        // A new day starts again.
        assertEquals(0, PriceReport.sentOn(c, "2026-12-08"))
    }

    /** Owner, 7 December 2026: "continue using the app without interrupting the sending": never a screen's scope. */
    @Test fun sendingGoesOnAfterTheScreenCloses() {
        val src = java.io.File("src/main/java/com/wishlist/app")
        val report = java.io.File(src, "PriceReport.kt").readText()
        assertTrue(report.contains("private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)"))
        for (f in listOf("PriceModel.kt", "WishFormModel.kt")) {
            val t = java.io.File(src, f).readText()
            assertTrue("$f sends in the background", t.contains("PriceReport.sendInBackground("))
            assertTrue("$f never sends from its screen", !t.contains("PriceReport.send("))
        }
    }

    /** Owner, 7 December 2026: the link on a price page is "Report wrong price" (was "Price is wrong?"). */
    @Test fun theLinkSaysReportWrongPrice() {
        for (f in listOf("PriceHistory.kt", "old/PriceHistory.kt")) {
            val t = java.io.File("src/main/java/com/wishlist/app/$f").readText()
            assertTrue(f, t.contains("tr(\"Report wrong price\")") && !t.contains("tr(\"Price is wrong?\")"))
        }
    }
}
