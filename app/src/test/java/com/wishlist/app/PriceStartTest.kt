package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config as Robo

/**
 * The starting price (owner, 30 November 2026, `docs/decisions/prices.md` "Since added"): a card's crossed-out price
 * and a drop notification's "was" are the price when the wish was added, on your own lists and Co-op lists alike.
 */
@RunWith(RobolectricTestRunner::class)
@Robo(sdk = [34])
class PriceStartTest {
    private fun wish(price: Double?, old: Double?) = Wish(1, "https://shop.example/a", "A", "", "", price, old, "EUR", "")

    @Test fun theStartIsTheOldPriceOrThePriceNow() {
        assertEquals(100.0, startPrice(wish(80.0, 100.0))!!, 0.0)
        assertEquals(80.0, startPrice(wish(80.0, null))!!, 0.0)
    }

    @Test fun onlyADropBelowTheStartIsTold() {
        assertTrue(tellDrop(90.0, 80.0, 100.0))
        // Added at €100, rose to €110, now €105: a drop, but still dearer than when added (owner: not told).
        assertFalse(tellDrop(110.0, 105.0, 100.0))
        // A rise is never told.
        assertFalse(tellDrop(80.0, 90.0, 100.0))
        // A bounce back down is told again (owner: "notify every drop").
        assertTrue(tellDrop(100.0, 90.0, 100.0))
    }

    @Test fun cardsShowOnlyADropBelowTheStartInRed() {
        assertTrue(priceDropped(wish(80.0, 100.0)))
        assertEquals("−20%", dropText(wish(80.0, 100.0)))
        // Dearer than when added, or the same: the plain price, no badge (no rises on cards).
        assertFalse(priceDropped(wish(115.0, 100.0)))
        assertFalse(priceDropped(wish(100.0, 100.0)))
        assertFalse(priceDropped(wish(100.0, null)))
    }

    @Test fun coopChecksKeepTheStartToo() {
        val first = SharedPrices.newPrice(wish(100.0, null), 90.0)!!
        assertEquals(100.0, first.oldPrice!!, 0.0)
        val second = SharedPrices.newPrice(first, 120.0)!!
        assertEquals(100.0, second.oldPrice!!, 0.0)
        assertNull(SharedPrices.newPrice(second, 120.0))
    }

    @Test fun coopAlertsAreDropsBelowTheStartWithTheStartAsWas() {
        val a = wish(80.0, 100.0)
        val b = wish(105.0, 100.0).copy(id = 2)
        val c = wish(120.0, 100.0).copy(id = 3)
        val (alerts, seen) = SharedPrices.drops(mapOf(1L to 90.0, 2L to 110.0, 3L to 100.0), listOf(a, b, c))
        assertEquals(listOf(1L to 100.0), alerts.map { (w, was) -> w.id to was })
        assertEquals(mapOf(1L to 80.0, 2L to 105.0, 3L to 120.0), seen)
    }

    @Test fun existingWishesStartFromTheFirstPriceOfTheirHistory() {
        History.showForPictures(1, listOf(PricePoint(1000, 100.0), PricePoint(2000, 90.0), PricePoint(3000, 95.0)))
        // Before: the old price was the price before the last change (€90); now the price when added.
        assertEquals(100.0, firstPriceStart(wish(95.0, 90.0)).oldPrice!!, 0.0)
        History.showForPictures(1, listOf(PricePoint(1000, 95.0)))
        assertNull(firstPriceStart(wish(95.0, 90.0)).oldPrice)
        // No history: the old price it has stays (Co-op wishes and wishes from before the history).
        assertEquals(90.0, firstPriceStart(wish(95.0, 90.0).copy(id = 9)).oldPrice!!, 0.0)
    }

    // Co-op lists (owner, 13 December 2026: a confirmed price always wins): a confirmed reading in another currency
    // moves the wish to it, quietly (no old price, so no drop across currencies); an unconfirmed one never does.
    @Test fun aConfirmedPriceInAnotherCurrencyMovesACoopWish() {
        val w = wish(54.99, null).copy(currency = "USD")
        val sure = PriceWatch.Reading(139.95, "EUR", true, "data", confirmed = true)
        assertEquals("EUR", SharedPrices.currencyMove(w, sure))
        assertNull(SharedPrices.currencyMove(w, sure.copy(confirmed = false)))
        assertNull(SharedPrices.currencyMove(w.copy(currency = "EUR"), sure))
        val m = SharedPrices.moved(w.copy(oldPrice = 60.0), 139.95, "EUR")
        assertEquals(139.95, m.price!!, 0.0)
        assertEquals("EUR", m.currency)
        assertNull(m.oldPrice)
    }
}
