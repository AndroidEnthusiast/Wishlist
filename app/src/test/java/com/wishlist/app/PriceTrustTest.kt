package com.wishlist.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config as Robo

/**
 * A price checker that is never wrong silently (owner, 7 December 2026; docs/decisions/prices.md, last section): a
 * price that couldn't be confirmed for a day is marked "Not checked since …", a price that depends on a size nobody
 * chose says "Choose size", and a confirmed price says nothing.
 */
@RunWith(RobolectricTestRunner::class)
@Robo(sdk = [34])
class PriceTrustTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val day = PriceWatch.FAIL_SHOWS_AFTER
    private val now = 1_765_000_000_000L // 6 December 2025, around midday
    private val url = "https://www.zalando.nl/pepe-jeans-leanne-blazer-black-pe121u0cy-q11.html"
    private val w = Wish(7, url, "LEANNE", "", "", 129.9, null, "EUR", "")
    private val sizes = ShopSizes.Sizes("EUR", listOf("XS" to 103.95, "S" to 129.9))

    @Before fun fresh() { c.getSharedPreferences("wishlist", Context.MODE_PRIVATE).edit().clear().commit(); PriceTrust.reset() }

    private fun row(id: Long, okAt: Long, failSince: Long) = PriceWatchRow(id, url, 129.9, "EUR", 129.9, false, null, okAt, failSince)

    @Test fun aConfirmedPriceSaysNothing() {
        assertNull(PriceTrust.doubt(w, null, null, now))
        assertNull(PriceTrust.doubt(w.copy(size = "S"), sizes, null, now))
        // No link or no price: nothing to check.
        assertNull(PriceTrust.doubt(w.copy(url = ""), sizes, now - 3 * day, now))
        assertNull(PriceTrust.doubt(w.copy(price = null), sizes, now - 3 * day, now))
    }

    @Test fun aSizeNobodyChoseOrTheShopDoesntSellSaysChooseSize() {
        assertEquals("Choose size", PriceTrust.doubt(w, sizes, null, now))
        assertEquals("Choose size", PriceTrust.doubt(w.copy(size = "XXL"), sizes, null, now))
    }

    @Test fun anUnconfirmedPriceSaysSinceWhen() {
        val since = 1_764_930_000_000L // 5 December 2025
        assertEquals("Not checked since 5\u00a0Dec", PriceTrust.doubt(w, null, since, now))
    }

    @Test fun aCoopPriceNoPhoneReadForADayIsMarked() {
        assertNull(PriceTrust.doubt(w.copy(checked = now - day / 2), null, null, now))
        assertEquals("Not checked since 4\u00a0Dec", PriceTrust.doubt(w.copy(checked = 1_764_850_000_000L), null, null, now)) // 4 December, two days ago
    }

    @Test fun onlyNotesFailingForADayAreKeptAndRemembered() {
        PriceTrust.update(c, listOf(
            row(1, okAt = now - 2 * day, failSince = now - 2 * day + 1000), // failing for two days
            row(2, okAt = now - 1000, failSince = 0L),                     // fine
            row(3, okAt = 0L, failSince = now - day / 2)                    // failing, but not a day yet
        ), now)
        assertEquals(mapOf(1L to now - 2 * day), PriceTrust.since)
        // A new start of the app reads them back.
        PriceTrust.reset(); PriceTrust.load(c)
        assertEquals(mapOf(1L to now - 2 * day), PriceTrust.since)
        // Once reading works again the mark goes.
        PriceTrust.update(c, listOf(row(1, okAt = now, failSince = 0L)), now)
        assertEquals(emptyMap<Long, Long>(), PriceTrust.since)
    }
}
