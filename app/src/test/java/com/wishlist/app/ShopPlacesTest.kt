package com.wishlist.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config as Robo

/**
 * Learn each shop and the cross-check (owner, 7 December 2026, "never wrong silently"; prices.md, last section): a
 * reading whose cross-check differs is doubted; a shop whose price was confirmed in its own data doubts a later
 * reading from the page's words; a doubted price never changes a wish (PriceWatch.judge) and isn't filled in.
 */
@RunWith(RobolectricTestRunner::class)
@Robo(sdk = [34])
class ShopPlacesTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val url = "https://www.zalando.nl/tom-tailor-bomberjacks.html"
    private fun meta(price: Double?, src: String, check: String) = Meta("Jacket", "", "", price, "EUR", src = src, check = check)

    @Before fun fresh() { c.getSharedPreferences("wishlist", Context.MODE_PRIVATE).edit().clear().commit(); ShopPlaces.reset() }

    @Test fun aCrossCheckThatDiffersIsDoubted() {
        assertTrue(ShopPlaces.doubtful(c, url, meta(39.99, "data", "differs")))
        assertFalse(ShopPlaces.doubtful(c, url, meta(63.99, "data", "ok")))
        // Nothing to believe, nothing to doubt.
        assertFalse(ShopPlaces.doubtful(c, url, meta(null, "", "")))
    }

    @Test fun aShopLearntInItsOwnDataDoubtsThePagesWords() {
        // Nothing learnt yet: a reading from the words is taken as before.
        assertFalse(ShopPlaces.doubtful(c, url, meta(39.99, "text", "")))
        assertFalse(ShopPlaces.doubtful(c, url, meta(63.99, "data", "ok")))
        assertEquals("data", ShopPlaces.of(c, "https://zalando.nl/other-product.html"))
        // Another product of the same shop: words without a cross-check are doubted, its own data isn't.
        assertTrue(ShopPlaces.doubtful(c, "https://www.zalando.nl/other.html", meta(39.99, "text", "")))
        assertFalse(ShopPlaces.doubtful(c, "https://www.zalando.nl/other.html", meta(49.99, "data", "")))
        // Another shop learnt nothing.
        assertFalse(ShopPlaces.doubtful(c, "https://www.bol.com/p/1", meta(9.99, "text", "")))
        // Remembered after the app starts again.
        ShopPlaces.reset()
        assertEquals("data", ShopPlaces.of(c, url))
        // A shop whose words were confirmed by the cross-check learns that place instead.
        assertFalse(ShopPlaces.doubtful(c, url, meta(59.99, "shown", "ok")))
        assertFalse(ShopPlaces.doubtful(c, url, meta(59.99, "text", "")))
    }

    @Test fun aDoubtedReadingNeverChangesAWish() {
        val w = Wish(5, url, "Jacket", "", "", 63.99, null, "EUR", "")
        val st = PriceWatchRow(5, url, 63.99, "EUR", 63.99, false, null, 1000L, 0L, src = "data")
        val j = PriceWatch.judge(w, st, PriceWatch.Reading(39.99, "EUR", true, "data", doubt = true), 2000L)
        assertEquals(PriceWatch.Verdict.UNREADABLE, j.verdict)
        assertEquals(st, j.row)
    }
}
