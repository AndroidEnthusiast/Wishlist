package com.wishlist.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config as Robo

/**
 * A whole price check of your own wishlists (PriceCheck.mine, 2.178) with pretend shop pages: what ends up on the wish
 * and in the notes, through the real Repo and database.
 */
@RunWith(RobolectricTestRunner::class)
@Robo(sdk = [34])
class PriceCheckTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val url = "https://shop.example/teapot"
    /** What the pretend shop answers, reading after reading (the last answer repeats); null = couldn't be read. */
    private val answers = ArrayDeque<PriceWatch.Reading?>()
    private var asked = 0
    /** The wish size each reading was asked for. */
    private val sizes = mutableListOf<String>()
    private val oldReader = PriceCheck.reader
    private val oldWait = PriceCheck.againAfterMs

    @Before fun start() {
        val prefs = c.getSharedPreferences("wishlist", Context.MODE_PRIVATE)
        val teapot = Wish(7, url, "Teapot", "", "", 34.95, null, "EUR", "Home")
        ShopSizes.reset(); PriceTrust.reset()
        prefs.edit().clear().putString("wishes", JSONArray().put(wishToJson(teapot)).toString()).putString("cats", "Home").commit()
        // Repo loads once per process (the tests of this class share one): every test starts from the same wish again.
        Repo.load(c)
        for (id in Repo.mineIds.toList()) Repo.updateMine(c, id) { if (id == MAIN_LIST) listOf(teapot) else emptyList() }
        runBlocking { PriceWatch.prune(c, emptySet()) }
        PriceCheck.againAfterMs = 0L
        PriceCheck.reader = { _, _, _, size -> asked++; sizes += size; if (answers.size > 1) answers.removeFirst() else answers.firstOrNull() }
    }

    @After fun stop() { PriceCheck.reader = oldReader; PriceCheck.againAfterMs = oldWait }

    private fun shop(vararg prices: Double?) { answers.clear(); prices.forEach { answers.add(it?.let { p -> PriceWatch.Reading(p, "EUR", true) }) }; asked = 0 }
    private fun check(): Int = runBlocking { PriceCheck.mine(c) }
    private fun teapot() = Repo.mine(c, MAIN_LIST).wishes.single { it.id == 7L }
    private fun notes() = runBlocking { PriceWatch.get(c, 7) }

    @Test fun aRealDropIsBelievedInOneCheckAfterTwoReadings() {
        shop(34.95); assertEquals(0, check()); assertEquals(1, asked)
        shop(29.95)
        assertEquals(1, check())
        assertEquals(2, asked)
        assertEquals(29.95, teapot().price!!, 0.0)
        assertEquals(34.95, teapot().oldPrice!!, 0.0)
        // The same price again: nothing more to tell.
        shop(29.95); assertEquals(0, check()); assertEquals(1, asked)
    }

    @Test fun oneOddReadingLeavesTheWishAlone() {
        shop(34.95); check()
        shop(159.95, 34.95)
        assertEquals(0, check())
        assertEquals(34.95, teapot().price!!, 0.0)
        assertNull(teapot().oldPrice)
        assertNull(notes()!!.cand)
    }

    @Test fun theFirstCheckOfAnExistingWishIsQuiet() {
        // An update from an older version: no notes yet, and the shop reads another price than the wish shows.
        shop(31.5)
        assertEquals(0, check())
        assertEquals(31.5, teapot().price!!, 0.0)
        assertNull(teapot().oldPrice)
    }

    @Test fun theShopsPriceWinsOverATypedOne() {
        // Owner, 9 December 2026: "The shop's price always wins". A typed 34.95 takes the shop's 159.95, quietly.
        runBlocking { PriceWatch.typed(c, 7, url, 34.95) }
        shop(159.95)
        assertEquals(0, check())
        assertEquals(159.95, teapot().price!!, 0.0)
        assertNull(teapot().oldPrice)
        assertEquals(159.95, notes()!!.read!!, 0.0)
        // The shop's own price changes later: a drop is told, from the shop's price.
        shop(20.0)
        assertEquals(1, check())
        assertEquals(20.0, teapot().price!!, 0.0)
        assertEquals(159.95, teapot().oldPrice!!, 0.0)
    }

    @Test fun aShopThatCannotBeReadIsNoted() {
        shop(null)
        assertEquals(0, check())
        assertEquals(34.95, teapot().price!!, 0.0)
        assert(notes()!!.failSince > 0)
        shop(34.95); check()
        assertEquals(0L, notes()!!.failSince)
    }

    @Test fun aCopyOnTwoListsIsReadAndToldOnce() {
        shop(34.95); check()
        val second = Repo.createMine(c, "Second", "")
        Repo.updateMine(c, second) { it + teapot() }
        shop(29.95)
        assertEquals(1, check())
        assertEquals(2, asked)
        assertEquals(29.95, Repo.mine(c, second).wishes.single().price!!, 0.0)
        assertEquals(29.95, teapot().price!!, 0.0)
    }

    @Test fun notesOfRemovedWishesAreForgotten() {
        shop(34.95); check()
        Repo.updateMine(c, MAIN_LIST) { emptyList() }
        check()
        assertNull(notes())
    }

    // Since added (owner, 30 November 2026, PriceStart.kt): the old price is the price when the wish was added.
    private fun note() = Notifications.all.firstOrNull { it.wishId == 7L && it.kind == "price" }

    @Test fun theStartingPriceIsKeptThroughEveryChange() {
        shop(34.95); check()
        shop(29.95); assertEquals(1, check())
        shop(24.95); assertEquals(1, check())
        assertEquals(24.95, teapot().price!!, 0.0)
        assertEquals(34.95, teapot().oldPrice!!, 0.0)
        // The Notifications page says how much cheaper than when it was added: −29%, not −17%.
        assertEquals(-29.0, Math.round(note()!!.pct).toDouble(), 0.0)
    }

    @Test fun aRiseIsNeverToldAndADropStillAboveTheStartIsNot() {
        Notifications.forget(c) { it.wishId == 7L }
        shop(34.95); check()
        shop(40.0); assertEquals(0, check())
        assertEquals(34.95, teapot().oldPrice!!, 0.0)
        assertTrue(Notifications.shown.none { it.wishId == 7L && it.kind == "price" })
        shop(37.0); assertEquals(0, check())
        assertEquals(37.0, teapot().price!!, 0.0)
        assertEquals(34.95, teapot().oldPrice!!, 0.0)
        // Below the start again: told.
        shop(30.0); assertEquals(1, check())
    }

    @Test fun aBounceBackDownIsToldAgain() {
        shop(34.95); check()
        shop(29.95); assertEquals(1, check())
        shop(34.95); assertEquals(0, check())
        shop(29.95); assertEquals(1, check())
        assertEquals(34.95, teapot().oldPrice!!, 0.0)
    }

    // Sold out / back in stock (owner, 30 November and 6 December 2026; StockWatch).
    private fun stock(vararg r: Pair<Double, Boolean?>) {
        answers.clear(); r.forEach { (p, out) -> answers.add(PriceWatch.Reading(p, "EUR", true, soldOut = out)) }; asked = 0
    }
    private fun back() = Notifications.all.firstOrNull { it.wishId == 7L && it.kind == "stock" }

    @Test fun soldOutAfterTwoReadingsQuietlyThenBackIsToldOnceAWeek() {
        Notifications.forget(c) { true }
        stock(34.95 to false); check()
        // One reading says sold out, the second (in the same check) agrees: marked, nothing told.
        stock(34.95 to true)
        check()
        assertEquals(2, asked)
        assertTrue(teapot().sold > 0L)
        assertNull(back())
        // Back: told once with the price ("Back in stock at €34.95").
        stock(34.95 to false)
        check()
        assertEquals(0L, teapot().sold)
        assertEquals(34.95, back()!!.amount, 0.0)
        // Sold out and back again within the week: the label changes, no second notification.
        Notifications.forget(c) { true }
        stock(34.95 to true); check()
        assertTrue(teapot().sold > 0L)
        stock(34.95 to false); check()
        assertEquals(0L, teapot().sold)
        assertNull(back())
    }

    @Test fun oneSoldOutReadingOrAnUnsureOneChangesNothing() {
        stock(34.95 to false); check()
        stock(34.95 to true, 34.95 to false)
        check()
        assertEquals(0L, teapot().sold)
        stock(34.95 to null); check()
        assertEquals(0L, teapot().sold)
    }

    @Test fun aSoldOutProductWithoutAPriceIsStillMarked() {
        stock(34.95 to false); check()
        answers.clear(); answers.add(PriceWatch.Reading(0.0, "EUR", false, soldOut = true, noPrice = true)); asked = 0
        check()
        assertTrue(teapot().sold > 0L)
        // Its price is left alone.
        assertEquals(34.95, teapot().price!!, 0.0)
    }

    @Test fun noPriceDropIsToldWhileSoldOut() {
        Notifications.forget(c) { true }
        stock(34.95 to false); check()
        stock(34.95 to true); check()
        // The price drops while it is sold out: the wish follows, nothing is told.
        stock(29.95 to true)
        assertEquals(0, check())
        assertEquals(29.95, teapot().price!!, 0.0)
        assertNull(note())
        // Back: "Back in stock at €29.95".
        stock(29.95 to false); check()
        assertEquals(29.95, back()!!.amount, 0.0)
    }

    @Test fun aWishWithoutTheShopsTextGetsItFromThePriceCheck() {
        // Added before 2.339 (owner, 6 December 2026): the next price check fills it in, never over one it has.
        answers.clear(); answers.add(PriceWatch.Reading(34.95, "EUR", true, about = "A round teapot.")); asked = 0
        check()
        assertEquals("A round teapot.", teapot().about)
        answers.clear(); answers.add(PriceWatch.Reading(34.95, "EUR", true, about = "Other text.")); asked = 0
        check()
        assertEquals("A round teapot.", teapot().about)
    }

    /** Sizes with their own price (owner, 7 December 2026): the wish's size is read; the link's one size fills it in. */
    @Test fun theWishsSizeIsReadAndTheLinksSizeFillsItIn() {
        val sz = listOf("XS" to 103.95, "S" to 129.9)
        answers.clear(); answers.add(PriceWatch.Reading(129.9, "EUR", true, "data", sizes = sz, linkSize = "S")); asked = 0; sizes.clear()
        check()
        assertEquals("the wish had no size", "", sizes.first())
        assertEquals("the link's size became the wish's", "S", teapot().size)
        // The sizes are kept for "Which size?" on the wish's page.
        assertEquals(sz, ShopSizes.of(c, url)!!.sizes)
        sizes.clear(); check()
        assertEquals("S", sizes.first())
        // A size typed by hand is never replaced by the link's.
        Repo.updateMine(c, MAIN_LIST) { l -> l.map { it.copy(size = "XS") } }
        check()
        assertEquals("XS", teapot().size)
    }

    // Owner, 13 December 2026: a wish learnt wrong from one place keeps the shop's confirmed price after ONE check (two
    // readings within it), and "Report wrong price" checks just that wish (PriceFix).
    @Test fun aConfirmedPriceFixesAWrongOneInOneCheck() {
        answers.clear(); answers.add(PriceWatch.Reading(34.95, "EUR", true, "tags")); check()
        answers.clear(); answers.add(PriceWatch.Reading(139.95, "EUR", true, "data", confirmed = true)); asked = 0
        assertEquals(0, check())
        assertEquals(2, asked)
        assertEquals(139.95, teapot().price!!, 0.0)
        assertNull(teapot().oldPrice)
    }

    @Test fun oneWishCanBeCheckedOnItsOwn() {
        shop(34.95); check()
        shop(29.95)
        runBlocking { PriceCheck.mine(c, only = 8L) }
        assertEquals(0, asked)
        runBlocking { PriceCheck.mine(c, only = 7L) }
        assertEquals(29.95, teapot().price!!, 0.0)
        assertTrue(PriceFix.place(c, 7L) is PriceFix.Place.Own)
        assertTrue(PriceFix.place(c, 0L) is PriceFix.Place.None)
    }
}

