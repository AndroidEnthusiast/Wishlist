package com.wishlist.app

import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/**
 * Shopping list by shop (owner, 26 November and 6 December 2026; docs/decisions/five-features.md part 5): which wishes,
 * which shop (short links to their shop, Other last, most wishes first), the totals of only the ticked prices, the
 * order one product after the other with "Next", and marking several as bought at once.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShoppingListTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val dir = File("src/main/java/com/wishlist/app")
    private fun w(id: Long, url: String, price: Double? = 10.0, cur: String = "EUR", got: Boolean = false, bin: Long = 0L, qty: Int = 1, priv: Boolean = false) =
        Wish(id, url, "Wish $id", "", "", price, null, cur, "", got = got, bin = bin, qty = qty, priv = priv)

    @Before fun fresh() {
        c.getSharedPreferences("wishlist", 0).edit().clear().commit()
        pretendOnline = true
    }

    @After fun done() {
        pretendOnline = null
        Repo.updateMine(c, Repo.openMine) { ws -> ws.filter { it.id !in 500L..599L } }
    }

    @Test fun shortLinksGoToTheirShop() {
        assertEquals("amazon.nl", ShoppingList.shopOf("https://amzn.to/x", "amazon.nl"))
        assertEquals("amazon.de", ShoppingList.shopOf("https://a.co/d/x", "amazon.de"))
        assertEquals("etsy.com", ShoppingList.shopOf("https://etsy.me/x", "amazon.com"))
        assertEquals("aliexpress.com", ShoppingList.shopOf("https://s.click.aliexpress.com/e/x", "amazon.com"))
        assertEquals("bol.com", ShoppingList.shopOf("https://www.bol.com/nl/p/1", "amazon.com"))
        assertEquals("zalando.nl", ShoppingList.shopOf("https://m.zalando.nl/p", "amazon.com"))
        // Unknown short links, no link, not a web link: Other.
        assertEquals("", ShoppingList.shopOf("https://bit.ly/x", "amazon.com"))
        assertEquals("", ShoppingList.shopOf("", "amazon.com"))
        assertEquals("", ShoppingList.shopOf("javascript:alert(1)", "amazon.com"))
    }

    @Test fun cardsMostWishesFirstOtherLast() {
        val shops = ShoppingList.group(listOf(
            w(1, "https://bol.com/a"), w(2, "https://www.amazon.nl/a"), w(3, "https://amzn.to/b"), w(4, ""),
            w(5, "https://smile.amazon.nl/c"), w(6, "https://bit.ly/z"),
            // Not open: owned, in the bin, and a copy of wish 1 on another list.
            w(7, "https://bol.com/x", got = true), w(8, "https://bol.com/y", bin = 5L), w(1, "https://bol.com/a")
        ))
        assertEquals(listOf("amazon.nl", "bol.com", ""), shops.map { it.host })
        assertEquals(listOf(2L, 3L, 5L), shops[0].wishes.map { it.id })
        assertEquals(listOf(1L), shops[1].wishes.map { it.id })
        assertTrue(shops.last().other)
        // Without any Amazon link, amzn.to goes to amazon.com.
        assertEquals("amazon.com", ShoppingList.group(listOf(w(1, "https://amzn.to/b"))).single().host)
    }

    @Test fun privateWishesAreIncluded() {
        assertEquals(1, ShoppingList.group(listOf(w(1, "https://bol.com/a", priv = true))).single().wishes.size)
    }

    @Test fun onlyTheTickedPricesOnePerCurrency() {
        assertEquals("€45.00 + £12.00", ShoppingList.total(listOf(w(1, "", 20.0), w(2, "", 12.0, "GBP"), w(3, "", 12.5, qty = 2), w(4, "", null))))
        assertNull(ShoppingList.total(listOf(w(4, "", null))))
        assertNull(ShoppingList.total(emptyList()))
    }

    @Test fun orderingOneByOneWithNext() {
        Repo.addMine(c, w(501, "https://bol.com/a")); Repo.addMine(c, w(502, "https://bol.com/b")); Repo.addMine(c, w(503, "https://bol.com/c"))
        val st = ShoppingState(c, null)
        st.load()
        for (id in listOf(501L, 502L)) st.toggle(id)
        val shop = st.shops.single { it.host == "bol.com" }
        assertNull(st.startOrder(shop))
        val first = shadowOf(c).nextStartedActivity
        assertTrue(first.dataString!!.startsWith("https://bol.com/"))
        assertEquals(1, st.order!!.opened); assertEquals(2, st.order!!.next); assertFalse(st.order!!.done)
        // Kept on the phone: opening the page again (after the app closed) continues.
        val again = ShoppingState(c, null); again.load()
        assertEquals(st.order, again.order)
        assertNull(st.next())
        assertTrue(shadowOf(c).nextStartedActivity.dataString!!.startsWith("https://bol.com/"))
        assertTrue(st.order!!.done)
        // "Mark these 2 as bought?" → the sheet with today's prices.
        st.markOrdered()
        assertNull(st.order); assertNull(ShoppingList.readOrder(c))
        assertEquals(setOf(501L, 502L), st.marking!!.map { it.id }.toSet())
        assertEquals("10.00", st.typed[501L])
    }

    @Test fun offlineSaysSoAndOpensNothing() {
        Repo.addMine(c, w(511, "https://bol.com/a"))
        val st = ShoppingState(c, null); st.load(); st.toggle(511)
        pretendOnline = false
        assertEquals("You’re offline. Connect and try again.", st.startOrder(st.shops.single { it.host == "bol.com" }))
        assertNull(st.order)
        assertNull(shadowOf(c).nextStartedActivity)
    }

    @Test fun markingSeveralAsBought() {
        Repo.addMine(c, w(521, "https://bol.com/a", 40.0).copy(oldPrice = 50.0)); Repo.addMine(c, w(522, "https://bol.com/b", 20.0))
        val st = ShoppingState(c, null); st.load()
        st.askMark(st.wishes.filter { it.id in setOf(521L, 522L) })
        st.typed[522L] = "15,00"
        val ids = st.saveMarks()
        assertEquals(setOf(521L, 522L), ids.toSet())
        val bought = Repo.myBin.filter { it.id in ids }
        assertTrue(bought.all { it.bought && it.self && it.recv > 0L })
        assertEquals(15.0, bought.single { it.id == 522L }.paid!!, 0.0)
        assertEquals(40.0, bought.single { it.id == 521L }.paid!!, 0.0)
        // Saved €10 on 521 (a drop the app saw); 522's €5 was only typed, so it counts nothing (owner, 7 December 2026:
        // only drops the app saw). One piggy bank for what was saved.
        assertEquals(10.0, st.piggy!!.saved, 0.001)
        assertTrue(st.wishes.none { it.id in ids })
        // Undo: back on the list, no longer bought.
        st.undo(ids)
        assertTrue(Repo.myWishes.any { it.id == 521L && !it.self && it.paid == null })
    }

    @Test fun warnsOnlyWhenFriendsCanSeeIt() {
        Cloud.pretendServer = { _, _ -> "[]" }
        Repo.addMine(c, w(551, "https://bol.com/a")); Repo.addMine(c, w(552, "https://bol.com/b", priv = true))
        val st = ShoppingState(c, null); st.load()
        st.askMark(st.wishes.filter { it.id == 551L }); assertFalse(st.warn)
        Repo.setShareFor(c, Repo.openMine, "SHOPCODE", "tok")
        st.load(); st.askMark(st.wishes.filter { it.id == 551L }); assertTrue(st.warn)
        // A private wish never goes online: no friend can be buying it.
        st.askMark(st.wishes.filter { it.id == 552L }); assertFalse(st.warn)
        Repo.setShareFor(c, Repo.openMine, null, null)
        Cloud.pretendServer = null
    }

    @Test fun aTypoCannotBeSaved() {
        Repo.addMine(c, w(531, "https://bol.com/a"))
        val st = ShoppingState(c, null); st.load()
        st.askMark(st.wishes.filter { it.id == 531L })
        st.typed[531L] = "abc"
        assertFalse(st.typedOk)
        st.typed[531L] = ""
        assertTrue(st.typedOk)
    }

    @Test fun oneListFromItsMenu() {
        Repo.addMine(c, w(541, "https://bol.com/a"))
        val other = Repo.createMine(c, "Kitchen", "")
        val st = ShoppingState(c, other); st.load()
        assertTrue(st.wishes.isEmpty())
        assertEquals("Kitchen", st.name)
    }

    @Test fun wiredInEverywhere() {
        // In the side menu (Quiet's profile sheet) and a list's ⋮ (own lists only), a route of its own.
        assertTrue(File(dir, "Account.kt").readText().contains("tr(\"Shopping list\"), onShopping"))
        assertTrue(File(dir, "ListTop.kt").readText().contains("if (!inShared) TopMenuItem(tr(\"Shopping list\")"))
        assertTrue(File(dir, "AppScreen.kt").readText().contains("screen(Route.SHOPPING"))
        assertTrue(File(dir, "ListScreen.kt").readText().contains("Deep.Shopping(Repo.openMine)"))
        // The warning on a list friends can see, in the sheet.
        assertTrue(File(dir, "ShoppingScreen.kt").readText().contains("A friend may be buying this for you."))
    }
}
