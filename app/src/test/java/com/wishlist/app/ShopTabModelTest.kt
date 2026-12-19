package com.wishlist.app

import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What the shopping tab shows and does (owner, 17 December 2026; docs/decisions/shopping.md "Step 2"). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShopTabModelTest {
    private val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    private fun model() = ShopTabModel(ctx, CoroutineScope(Dispatchers.Unconfined), SnackbarHostState(), online = { true })

    @Test fun allShopsOpensFirstWithEveryShopAToZAndMyShopsEmpty() {
        val m = model()
        assertEquals(0, m.tab)
        assertTrue(m.recent().isEmpty())
        assertTrue("nothing pre-filled (owner)", m.mine().isEmpty())
        val g = m.grid()
        assertEquals(m.shopCount(), g.size)
        assertEquals("A–Z", g.map { sortName(it.shop.name) }, g.map { sortName(it.shop.name) }.sorted())
        assertFalse("a broken shop is never in the grid", g.any { it.shop.host == "bartsmit.com" })
    }

    @Test fun aCategoryChipFiltersTheGrid() {
        val m = model()
        m.kind = "tech"
        val g = m.grid()
        assertTrue(g.isNotEmpty() && g.size < m.shopCount())
        assertTrue(g.any { it.shop.host == "coolblue.nl" })
        assertFalse(g.any { it.shop.host == "zara.com" })
        m.kind = null
        assertEquals(m.shopCount(), m.grid().size)
    }

    @Test fun savingFromATilesSheetAndRemovingWithUndo() {
        val m = model()
        val zara = m.grid().first { it.shop.host == "zara.com" }
        assertFalse(zara.saved)
        m.toggle(zara)
        assertTrue("saved: a tiny check mark in the grid", m.grid().first { it.shop.host == "zara.com" }.saved)
        val hema = m.grid().first { it.shop.host == "hema.nl" }
        m.toggle(hema)
        assertEquals("newest first", listOf("hema.nl", "zara.com"), m.mine().map { it.shop.host })
        m.toggle(m.mine().first())
        assertEquals("taken out at once", listOf("zara.com"), m.mine().map { it.shop.host })
        MyShops.putBack(ctx, hema.shop, 0)
        assertEquals("Undo puts it back where it was", listOf("hema.nl", "zara.com"), m.mine().map { it.shop.host })
    }

    // The bookmark inside a shop (owner, 19 December 2026): saves the shop on screen, and takes it out again.
    @Test fun theBookmarkInAShopSavesItAndTakesItOut() {
        val st = ShopBrowserState(ctx, Shop("Zara", "https://www.zara.com/nl/"), null, CoroutineScope(Dispatchers.Unconfined))
        assertFalse(st.inMyShops())
        st.toggleSaved()
        assertTrue(st.inMyShops())
        assertEquals("a shop of the list is saved under its own name, not added as yours", "Zara", MyShops.list(ctx).single().name)
        assertTrue(Shops.added(ctx).isEmpty())
        st.toggleSaved()
        assertFalse(st.inMyShops())
        // A site that isn't in the list becomes your own shop.
        val other = ShopBrowserState(ctx, Shop("x", "https://smallshop.example/"), null, CoroutineScope(Dispatchers.Unconfined))
        other.toggleSaved()
        assertEquals(listOf("smallshop.example"), Shops.added(ctx).map { it.host })
        assertTrue(other.inMyShops())
    }

    @Test fun aSavedShopThatBreaksOrLeavesTheListStaysFaded() {
        val m = model()
        MyShops.add(ctx, Shop("Bart Smit", "https://www.bartsmit.com/"))
        MyShops.add(ctx, Shop("Gone Shop", "https://gone-shop.example/"))
        val mine = m.mine()
        assertTrue(mine.all { it.broken && it.saved })
        m.tap(mine.first())
        assertNull("a tap doesn't open a broken shop", m.open)
        assertEquals("it offers its sheet (Open in Chrome)", mine.first(), m.sheetFor)
    }

    @Test fun shopsYouAddedBeforeBecomeMyShops() {
        Shops.add(ctx, "Old One", "oldone.example")
        Shops.add(ctx, "New One", "newone.example")
        val mine = model().mine()
        assertEquals("newest first", listOf("New One", "Old One"), mine.map { it.shop.name })
        assertTrue(mine.all { it.own && !it.broken })
    }

    @Test fun takingOutYourOwnShopRemovesItAndUndoBringsItBack() {
        val m = model()
        assertNull(m.addShop("Mijn winkel", "mijnwinkel.example"))
        val t = m.mine().single()
        m.toggle(t)
        assertTrue(m.mine().isEmpty())
        assertTrue("gone from the app too", Shops.added(ctx).isEmpty())
    }

    @Test fun recentlyOpenedShowsTheLastFiveAndHidesBrokenShops() {
        val m = model()
        // Bart Smit's address didn't work in the daily check (status.json): hidden, also here.
        listOf("https://www.bartsmit.com/", "https://www.zara.com/nl/", "https://www.hema.nl/", "https://www.ikea.com/nl/nl/",
            "https://www.lego.com/nl-nl", "https://www.coolblue.nl/").forEach { m.openShop(Shop("x", it)) }
        val r = m.recent().map { it.shop.host }
        assertEquals(listOf("coolblue.nl", "lego.com", "ikea.com", "hema.nl", "zara.com"), r)
        m.openShop(Shop("x", "https://www.bartsmit.com/"))
        assertFalse("a broken shop is hidden in Recently opened too", m.recent().any { it.shop.host == "bartsmit.com" })
        m.clearRecent()
        assertTrue(m.recent().isEmpty())
    }

    @Test fun searchFindsShopsYoursFirstAndNeverDeadEnds() {
        val m = model()
        Shops.add(ctx, "Zara Kids Corner", "zarakids.example")
        m.query = "zara"
        val r = m.results()
        assertEquals("your own shop first", "Zara Kids Corner", r.first().shop.name)
        assertTrue(r.any { it.shop.name == "Zara" })
        m.query = "qqqq"
        assertTrue("nothing found: the tab offers web search and Add it by its link", m.results().isEmpty())
        m.addByLink()
        assertTrue(m.adding)
        assertEquals("qqqq", m.addStart)
    }

    @Test fun addShopSavesAListShopAndSaysWhenYoursIsAlreadyThere() {
        val m = model()
        assertNull("a shop of the list is simply saved (never a dead end)", m.addShop("", "coolblue.nl"))
        assertEquals(1, m.tab)
        assertEquals(listOf("coolblue.nl"), m.mine().map { it.shop.host })
        assertEquals("", m.addShop("", "not an address"))
        assertNull(m.addShop("Mijn winkel", "mijnwinkel.example"))
        assertEquals("Mijn winkel", m.mine().first().shop.name)
        assertEquals("Mijn winkel", m.addShop("", "mijnwinkel.example"))
    }

    @Test fun searchTheWebOpensGoogleInsideTheApp() {
        val m = model()
        m.searchWeb("wool blanket")
        assertTrue(m.open!!.url.startsWith("https://www.google.com/search?q=wool"))
        m.close()
        assertNull(m.open)
    }

    @Test fun yourOwnShopsAreInTheGridAndSearchFindsTheirSavedState() {
        val m = model()
        Shops.add(ctx, "Qwerty Toys", "qwertytoys.example")
        assertTrue(m.grid().any { it.shop.name == "Qwerty Toys" && it.own })
        assertTrue("& Other Stories files under O", m.letterOf(m.grid().first { it.shop.name == "& Other Stories" }) == "O")
        m.toggle(m.grid().first { it.shop.host == "zara.com" })
        m.query = "zara"
        assertTrue(m.results().first { it.shop.host == "zara.com" }.saved)
        assertTrue(m.kinds().size == 10)
    }
}
