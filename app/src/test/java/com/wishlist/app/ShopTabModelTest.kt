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

    @Test fun aNewPersonSeesPopularAndNoRecentlyOpened() {
        val m = model()
        assertTrue(m.recent().isEmpty())
        assertEquals("bol.com first", "bol.com", m.popular().first().shop.host)
        assertTrue(m.added().isEmpty())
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

    @Test fun addShopSaysWhenTheShopIsAlreadyInTheList() {
        val m = model()
        assertEquals("Coolblue", m.addShop("", "coolblue.nl"))
        assertEquals("", m.addShop("", "not an address"))
        assertNull(m.addShop("Mijn winkel", "mijnwinkel.example"))
        assertEquals(listOf("Mijn winkel"), m.added().map { it.shop.name })
        assertEquals("Mijn winkel", m.addShop("", "mijnwinkel.example"))
    }

    @Test fun searchTheWebOpensGoogleInsideTheApp() {
        val m = model()
        m.searchWeb("wool blanket")
        assertTrue(m.open!!.url.startsWith("https://www.google.com/search?q=wool"))
        m.close()
        assertNull(m.open)
    }

    @Test fun allShopsAZIsGroupedByLetterWithYoursIn() {
        val m = model()
        Shops.add(ctx, "Qwerty Toys", "qwertytoys.example")
        val az = m.az()
        assertEquals("A", az.first().first)
        assertTrue(az.first { it.first == "Q" }.second.any { it.shop.name == "Qwerty Toys" && it.own })
        assertTrue("& Other Stories is under O", az.first { it.first == "O" }.second.any { it.shop.name == "& Other Stories" })
        assertTrue(m.kinds().size == 10 && m.ofKind("tech").isNotEmpty())
    }
}
