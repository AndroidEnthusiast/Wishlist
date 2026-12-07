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
 * Sizes with their own price (owner, 23 November and 7 December 2026; docs/decisions/prices.md, last section): the
 * shop's sizes are kept per link on the phone (works offline), the wish's page says which size the price is for or
 * offers "Choose size", and picking one gives the wish that size and its price.
 */
@RunWith(RobolectricTestRunner::class)
@Robo(sdk = [34])
class ShopSizesTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val url = "https://www.zalando.nl/pepe-jeans-leanne-blazer-black-pe121u0cy-q11.html"
    private val sz = listOf("XS" to 103.95, "S" to 129.9, "M" to 129.9)
    private val blazer = Wish(41, url, "LEANNE", "", "", 89.95, 99.0, "EUR", "")

    @Before fun fresh() { c.getSharedPreferences("wishlist", Context.MODE_PRIVATE).edit().clear().commit(); ShopSizes.reset() }

    @Test fun keptPerLinkAndForgottenWhenTheShopHasOnePrice() {
        assertNull(ShopSizes.of(c, url))
        ShopSizes.note(c, url, PriceWatch.Reading(0.0, "EUR", false, noPrice = true, sizes = sz))
        val s = ShopSizes.of(c, url)!!
        assertEquals(sz, s.sizes); assertEquals("EUR", s.cur); assertEquals(103.95, s.from, 0.0)
        assertEquals("s", s.find("s")!!.first.lowercase())
        // A check that can't read the page (no reading) changes nothing; one price without sizes forgets them.
        ShopSizes.note(c, url, PriceWatch.Reading(0.0, "EUR", false, noPrice = true))
        assertEquals(sz, ShopSizes.of(c, url)!!.sizes)
        ShopSizes.note(c, url, PriceWatch.Reading(99.0, "EUR", true, "data"))
        assertNull(ShopSizes.of(c, url))
    }

    @Test fun theLineUnderThePrice() {
        assertNull("no sizes known", sizeLine(blazer, null))
        val s = ShopSizes.Sizes("EUR", sz)
        val none = sizeLine(blazer, s)!!
        assertEquals("The price depends on the size, from ${money(103.95, "EUR")}.", none.text)
        assertEquals("Choose size", none.button)
        assertEquals("Price for size S", sizeLine(blazer.copy(size = "s"), s)!!.text)
        assertEquals("Change size", sizeLine(blazer.copy(size = "S"), s)!!.button)
        // A size the shop doesn't sell asks again.
        assertEquals("Choose size", sizeLine(blazer.copy(size = "XL"), s)!!.button)
        assertNull("no link, no sizes", sizeLine(blazer.copy(url = ""), s))
    }

    @Test fun pickingASizeGivesItsPriceAndAFreshStart() {
        val w = withSize(blazer, "XS", 103.95, "EUR")
        assertEquals("XS", w.size); assertEquals(103.95, w.price!!, 0.0)
        assertNull("not a price drop: no crossed-out price", w.oldPrice)
    }
}
