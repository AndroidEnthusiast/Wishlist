package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The shopping tab's list (owner, 17 December 2026; docs/decisions/shopping.md "Step 2"; ShopCatalog.kt). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShopCatalogTest {
    private val list = ShopList(
        listOf(ShopKind("fashion", "Fashion"), ShopKind("tech", "Tech"), ShopKind("toys", "Toys & kids")),
        listOf(
            CatShop("zara", "Zara", "https://www.zara.com/nl/", listOf("fashion")),
            CatShop("samsoe", "Samsøe Samsøe", "https://www.samsoe.com/", listOf("fashion")),
            CatShop("coolblue", "Coolblue", "https://www.coolblue.nl/", listOf("tech")),
            CatShop("lego", "LEGO", "https://www.lego.com/nl-nl", listOf("toys")),
            CatShop("a-z", "& Other Stories", "https://www.stories.com/", listOf("fashion"))
        )
    )

    @Test fun searchFindsNamesFirstThenKindsAndIgnoresAccents() {
        assertEquals(listOf("Zara"), searchShops(list, list.shops, "za").map { it.name })
        assertEquals("Samsøe is found by typing samsoe", listOf("Samsøe Samsøe"), searchShops(list, list.shops, "samsoe").map { it.name })
        assertEquals("a kind's name finds its shops", listOf("LEGO"), searchShops(list, list.shops, "toys").map { it.name })
        assertTrue(searchShops(list, list.shops, "   ").isEmpty())
        // The picture showed "No shop called “coolblue.nl”" (17 December 2026): an address finds its shop.
        assertEquals("a typed address finds its shop", listOf("Coolblue"), searchShops(list, list.shops, "coolblue.nl").map { it.name })
        assertEquals(listOf("Coolblue"), searchShops(list, list.shops, "https://www.coolblue.nl/laptops").map { it.name })
        assertEquals("a hidden shop is never found", emptyList<String>(), searchShops(list, list.shops.filter { it.id != "zara" }, "zara").map { it.name })
    }

    @Test fun recentlyOpenedKeepsTheLastFiveNewestFirst() {
        var r = emptyList<String>()
        listOf("a", "b", "c", "d", "e", "f").forEach { r = recentAfter(r, it) }
        assertEquals(listOf("f", "e", "d", "c", "b"), r)
        assertEquals("opening one again moves it to the front", listOf("c", "f", "e", "d", "b"), recentAfter(r, "c"))
    }

    @Test fun azFilesNamesUnderTheirLetter() {
        assertEquals("Z", azLetter("Zara"))
        assertEquals("S", azLetter("Samsøe"))
        assertEquals("& Other Stories under O, not \"and\"", "O", azLetter("& Other Stories"))
        assertEquals("#", azLetter("24 Kitchen"))
    }

    @Test fun aLogoIsFetchedOnlyWhenMissingOrChanged() {
        val st = ShopState(ok = true, logo = true, fill = "#000000", v = "abc")
        assertTrue(needsLogo(st, null, false))
        assertFalse(needsLogo(st, "abc", true))
        assertTrue("a new fingerprint fetches it again", needsLogo(st, "old", true))
        assertFalse("no sharp logo: nothing to fetch (the name tile shows)", needsLogo(st.copy(logo = false), null, false))
        assertFalse("a broken shop: nothing to fetch", needsLogo(st.copy(ok = false), null, false))
    }

    @Test fun theListThatComesWithTheAppReadsAndThePopularShopsAreInIt() {
        val c = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val l = ShopCatalog.list(c)
        assertTrue("about 500 shops (owner)", l.shops.size >= 500)
        assertEquals(10, l.kinds.size)
        ShopCatalog.popular.forEach { id -> assertNotNull("popular shop $id is in the list", l.shops.firstOrNull { it.id == id }) }
        assertNotNull(ShopCatalog.byHost(c, "www.bol.com"))
    }

    @Test fun brokenShopsAreHiddenAlsoInRecentlyOpened() {
        val st = parseShopStatus("""{"shops":{"zara":{"ok":false,"why":"error 404"},"lego":{"ok":true,"unsure":true,"why":"error 403","logo":true,"fill":"#ffcf00","v":"1234567890"}}}""")
        assertFalse(st.getValue("zara").ok)
        assertTrue("a shop GitHub couldn't open stays shown (owner: \"Keep them\")", st.getValue("lego").ok)
        assertEquals("#ffcf00", st.getValue("lego").fill)
    }

    @Test fun aBrokenListFileIsIgnored() {
        assertEquals(null, parseShopList("{not json"))
        assertEquals(null, parseShopList("""{"kinds":[],"shops":[]}"""))
        assertTrue(parseShopStatus("nope").isEmpty())
        // Only https shops are taken.
        val l = parseShopList("""{"kinds":[{"id":"x","name":"X"}],"shops":[{"id":"a","name":"A","url":"http://a.nl/","kinds":["x"]},{"id":"b","name":"B","url":"https://b.nl/","kinds":["x"]}]}""")
        assertEquals(listOf("b"), l?.shops?.map { it.id })
    }

    @Test fun yourOldShopsBecomeAddedByYouTheStartersDont() {
        val c = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        assertTrue("a phone that never changed its shops has none of its own", Shops.added(c).isEmpty())
        Shops.add(c, "Kruidvat", "kruidvat.nl")
        assertEquals(listOf("kruidvat.nl"), Shops.added(c).map { it.host })
        assertTrue("a shop in the list counts as known in the shop browser", Shops.has(c, "www.zalando.nl"))
    }

    // 17 December 2026: one missing logo (an error answer) ended the whole download, so later shops kept their name.
    @Test fun aMissingLogoSkipsOnlyThatOneALostConnectionStopsTheRest() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val want = ShopCatalog.shown(app).filter { ShopCatalog.state(app, it.id)?.logo == true }.map { it.id }
        assertTrue("the built-in list has logos to fetch", want.size > 10)
        val logo = ByteArray(200) { 1 }
        var asked = 0
        assertEquals("a lost connection stops the rest (2 saved first)", 2,
            ShopCatalog.fetchLogos(app) { asked++; if (asked == 3) throw java.io.IOException("gone") else logo })
        asked = 0
        val got = ShopCatalog.fetchLogos(app) { asked++; if (asked == 1) null else logo }
        assertEquals("a missing one is skipped, all the others are saved", want.size - 3, got)
        assertEquals("the missing one is asked for again next time", 1, ShopCatalog.fetchLogos(app) { logo })
        assertEquals("nothing left to fetch", 0, ShopCatalog.fetchLogos(app) { logo })
    }
}
