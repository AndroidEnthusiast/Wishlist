package com.wishlist.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Historic low (owner, 30 November 2026, `docs/decisions/five-features.md` 1): the lowest price since the wish was
 * added, only after 14 days of watching and with at least one higher price before.
 */
class HistoricLowTest {
    private val now = 100_000_000L
    private fun d(days: Int) = now - days * 86_400L
    private fun pts(vararg p: Pair<Int, Double>) = p.map { PricePoint(d(it.first), it.second) }

    @Test fun theLowestAfterTwoWeeksWithAHigherPriceBefore() =
        assertTrue(HistoricLow.isLow(pts(30 to 50.0, 10 to 45.0, 1 to 40.0), 40.0, now))

    @Test fun aNewWishIsNeverAHistoricLow() =
        assertFalse("watched only 10 days", HistoricLow.isLow(pts(10 to 50.0, 1 to 40.0), 40.0, now))

    @Test fun neverHigherIsNotALow() =
        assertFalse("the price never changed", HistoricLow.isLow(pts(30 to 40.0), 40.0, now))

    @Test fun lowerBeforeIsNotALow() =
        assertFalse("it was cheaper once", HistoricLow.isLow(pts(30 to 50.0, 20 to 35.0, 1 to 40.0), 40.0, now))

    @Test fun backToTheSameLowCounts() =
        assertTrue("equal to the earlier low", HistoricLow.isLow(pts(30 to 50.0, 20 to 40.0, 10 to 45.0, 1 to 40.0), 40.0, now))

    @Test fun aPriceTypedByHandDoesntCount() =
        assertFalse("the list says 30, the history 40", HistoricLow.isLow(pts(30 to 50.0, 1 to 40.0), 30.0, now))

    @Test fun noPriceOrNoHistory() {
        assertFalse(HistoricLow.isLow(emptyList(), 10.0, now))
        assertFalse(HistoricLow.isLow(pts(30 to 50.0, 1 to 40.0), null, now))
    }
}
