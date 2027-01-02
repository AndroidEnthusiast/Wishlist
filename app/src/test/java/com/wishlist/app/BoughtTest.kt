package com.wishlist.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config as Robo

/**
 * "Mark as bought" and what you saved (owner, 1 December 2026; docs/decisions/prices.md "Bought and saved";
 * Bought.kt): saved = the starting price minus what you paid, never below 0; Home's total is the biggest
 * currency; the paid price never goes online; Put back forgets it.
 */
@RunWith(RobolectricTestRunner::class)
@Robo(sdk = [34])
class BoughtTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    /** The Armani perfume of the owner's screenshot: €104.95 when added, €39.95 now. */
    private val perfume = Wish(31, "https://shop.example/p", "MY WAY", "", "", 39.95, 104.95, "EUR", "")

    private fun start() {
        c.getSharedPreferences("wishlist", Context.MODE_PRIVATE).edit().clear().commit()
        ListStore.reset(); WishlistDb.reset(); c.deleteDatabase("wishlist.db")
        Repo::class.java.getDeclaredField("loaded").apply { isAccessible = true }.setBoolean(Repo, false)
        Repo.load(c)
    }

    @Test fun savedIsTheStartingPriceMinusWhatYouPaid() {
        assertEquals(65.0, perfume.savedFor(39.95), 0.001)
        // Only a drop the app saw counts (owner, 7 December 2026, levels by what you saved): a coupon or a typed €0
        // (paid less than the app's last price) adds nothing more.
        assertEquals(65.0, perfume.savedFor(30.0), 0.001)
        assertEquals(65.0, perfume.savedFor(0.0), 0.001)
        // Paid more than the app's last price: what you really saved.
        assertEquals(54.95, perfume.savedFor(50.0), 0.001)
        // Dearer than when added: nothing saved, never negative (owner: the total never goes down).
        assertEquals(0.0, perfume.savedFor(120.0), 0.0)
        // No drop the app saw (no old price): nothing, whatever was typed.
        val plain = perfume.copy(oldPrice = null, price = 50.0)
        assertEquals(0.0, plain.savedFor(50.0), 0.0)
        assertEquals(0.0, plain.savedFor(45.0), 0.0)
        assertEquals(0.0, plain.savedFor(0.0), 0.0)
        // No price at all.
        assertEquals(0.0, perfume.copy(price = null, oldPrice = null).savedFor(10.0), 0.0)
        // Not bought.
        assertEquals(0.0, perfume.savedFor(), 0.0)
    }

    @Test fun whatYouTypeAndWhatIsFilledIn() {
        assertEquals("39.95", paidStart(perfume))
        assertEquals("", paidStart(perfume.copy(price = null)))
        assertEquals(39.95, parsePaid("39,95")!!, 0.0)
        assertEquals(39.95, parsePaid(" 39.95 ")!!, 0.0)
        assertNull(parsePaid("abc")); assertNull(parsePaid("")); assertNull(parsePaid("-3"))
        // Left empty: counted as bought at the starting price, so no saving is made up.
        assertEquals(104.95, paidOnSave(perfume, ""), 0.0)
        assertEquals(0.0, perfume.savedFor(paidOnSave(perfume, "")), 0.0)
    }

    /** The paid price stays on the phone and in the backup (owner): saved, read back, never sent online. */
    @Test fun thePaidPriceNeverGoesOnline() {
        val b = perfume.copy(recv = 5L, bin = 5L, got = true, paid = 39.95)
        assertEquals(39.95, wishFromJson(wishToJson(b)).paid!!, 0.0)
        assertFalse(wishToJson(perfume).has("paid"))
        assertNull(wishFromJson(wishToJson(perfume)).paid)
        val online = Cloud.listItems(listOf(b))
        assertFalse(online.getJSONObject(0).has("paid"))
        // Still sent with bin and recv, so givers say thank you.
        assertTrue(online.getJSONObject(0).has("recv"))
        val src = java.io.File("src/main/java/com/wishlist/app/Cloud.kt").readText()
        assertTrue("shPut leaves the paid price out", src.contains(".copy(paid = null)"))
    }

    @Test fun markAsBoughtKeepsThePaidPriceAndPutBackForgetsIt() {
        start()
        Repo.addMine(c, perfume)
        Repo.receive(c, MAIN_LIST, setOf(31L), paid = 39.95)
        val b = Repo.myBin.single()
        assertTrue(b.bought); assertEquals(39.95, b.paid!!, 0.0); assertTrue(Repo.myWishes.isEmpty())
        assertEquals(money(65.0, "EUR"), com.wishlist.app.ui.savedWords(Repo.myBin))
        // Kept after the app starts again (the database).
        ListStore.flush(); ListStore.reset(); WishlistDb.reset()
        Repo::class.java.getDeclaredField("loaded").apply { isAccessible = true }.setBoolean(Repo, false)
        Repo.load(c)
        assertEquals(39.95, Repo.myBin.single().paid!!, 0.0)
        assertTrue(Repo.unreceive(c, 31))
        assertNull(Repo.myWishes.single().paid)
        assertNull(com.wishlist.app.ui.savedWords(Repo.myBin))
        // Mark as received: no paid price.
        Repo.receive(c, MAIN_LIST, setOf(31L))
        assertFalse(Repo.myBin.single().bought)
    }

    @Test fun whatYouSavedPerCurrency() {
        val usd = perfume.copy(id = 33, currency = "USD", price = 5.0, oldPrice = 6.0)
        assertEquals(money(65.0, "EUR"), savedNow(listOf(perfume), mapOf(31L to 39.95)))
        assertNull("no saving", savedNow(listOf(perfume), mapOf(31L to 104.95)))
        assertEquals(money(65.0, "EUR") + "+", savedNow(listOf(usd, perfume), mapOf(31L to 39.95, 33L to 5.0)))
    }
}
