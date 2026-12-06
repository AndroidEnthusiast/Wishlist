package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.wishlist.app.StockWatch.Verdict as V

/** The rules of "Sold out / back in stock" (StockWatch, owner 30 November and 6 December 2026), as plain logic. */
class StockWatchTest {
    @Test fun unsureChangesNothingAndAWaitingReadingKeepsWaiting() {
        assertEquals(StockWatch.Judged(V.NOTHING, null), StockWatch.judge(false, null, null))
        assertEquals(StockWatch.Judged(V.NOTHING, true), StockWatch.judge(false, true, null))
    }

    @Test fun oneReadingIsNeverBelieved() {
        assertEquals(StockWatch.Judged(V.AGAIN, true), StockWatch.judge(false, null, true))
        assertEquals(StockWatch.Judged(V.AGAIN, false), StockWatch.judge(true, null, false))
        // A waiting reading the other way round starts again.
        assertEquals(StockWatch.Judged(V.AGAIN, true), StockWatch.judge(false, false, true))
    }

    @Test fun twoReadingsThatAgreeChangeIt() {
        assertEquals(StockWatch.Judged(V.SOLD_OUT, null), StockWatch.judge(false, true, true))
        assertEquals(StockWatch.Judged(V.BACK, null), StockWatch.judge(true, false, false))
    }

    @Test fun whatTheWishShowsClearsAWaitingReading() {
        assertEquals(StockWatch.Judged(V.NOTHING, null), StockWatch.judge(true, false, true))
        assertEquals(StockWatch.Judged(V.NOTHING, null), StockWatch.judge(false, true, false))
    }

    @Test fun backInStockAtMostOnceAWeek() {
        val day = 24L * 60 * 60 * 1000
        assertTrue(StockWatch.tellBack(0L, 5 * day))
        assertFalse(StockWatch.tellBack(10 * day, 16 * day))
        assertTrue(StockWatch.tellBack(10 * day, 17 * day))
    }

    /** Co-op lists: each phone tells "Back in stock" when it saw the wish sold out and now it isn't; never the first look. */
    @Test fun coopBacksOnlyAfterSeeingItSoldOut() {
        val w = Wish(1, "https://x", "Lamp", "", "", 20.0, null, "EUR", "")
        val (none, seen) = SharedPrices.backs(emptyMap(), listOf(w.copy(sold = 5L)))
        assertTrue(none.isEmpty())
        assertEquals(mapOf(1L to true), seen)
        val (back, seen2) = SharedPrices.backs(seen, listOf(w))
        assertEquals(listOf(w), back)
        assertEquals(mapOf(1L to false), seen2)
        assertTrue(SharedPrices.backs(seen2, listOf(w)).first.isEmpty())
    }

    /** Co-op lists: no price drop is told while a wish is sold out (owner, 6 December 2026). */
    @Test fun coopDropsWaitWhileSoldOut() {
        val w = Wish(1, "https://x", "Lamp", "", "", 15.0, 20.0, "EUR", "")
        assertTrue(SharedPrices.drops(mapOf(1L to 20.0), listOf(w.copy(sold = 5L))).first.isEmpty())
        assertEquals(1, SharedPrices.drops(mapOf(1L to 20.0), listOf(w)).first.size)
    }
}
