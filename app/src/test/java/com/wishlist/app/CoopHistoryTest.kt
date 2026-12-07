package com.wishlist.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Price history and your own price alert on Co-op lists, kept on each phone (owner, 6 December 2026), and "Send the
 * shop's page" when a link can't be read (after a Baracuta link read nothing on the phone).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CoopHistoryTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val src = File("src/main/java/com/wishlist/app")
    private fun w(id: Long, price: Double?, sold: Long = 0L) =
        Wish(id, "https://shop.example/$id", "Polo $id", "", "", price, null, "EUR", "", sold = sold)

    @Before fun fresh() {
        c.getSharedPreferences("wishlist", 0).edit().clear().commit()
        History.load(c); Targets.load(c)
        Notifications.forget(c) { true }
    }

    @Test fun eachPriceThisPhoneSeesIsKept() {
        CoopHistory.note(c, "AB12", listOf(w(81, 30.0), w(82, null)))
        CoopHistory.note(c, "AB12", listOf(w(81, 30.0)))
        CoopHistory.note(c, "AB12", listOf(w(81, 25.0)))
        assertEquals(listOf(30.0, 25.0), History.of(81).map { it.p })
        assertTrue(History.of(82).isEmpty())
        // Seen on opening or refreshing the list, and by the background price check.
        assertTrue(File(src, "Shared.kt").readText().contains("CoopHistory.note(c, l.code, nc.wishes)"))
        assertTrue(File(src, "SharedPrices.kt").readText().contains("CoopHistory.note(c, l.code, wishes)"))
    }

    @Test fun yourAlertOnACoopWishTellsYouOnceAndOpensItsList() {
        Targets.set(c, w(83, 40.0), 30.0)
        CoopHistory.note(c, "AB12", listOf(w(83, 35.0)))
        assertTrue(Notifications.all.none { it.kind == "target" })
        CoopHistory.note(c, "AB12", listOf(w(83, 29.0)))
        CoopHistory.note(c, "AB12", listOf(w(83, 28.0)))
        val n = Notifications.all.single { it.kind == "target" }
        assertEquals("s:AB12", n.listKey)
        // Not while it's sold out.
        Targets.set(c, w(84, 40.0), 30.0)
        CoopHistory.note(c, "AB12", listOf(w(84, 20.0, sold = 5L)))
        assertEquals(1, Notifications.all.count { it.kind == "target" })
        // The push opens the list on the wish; your own wish's opens its price history.
        val coop = Targets.openIntent(c, 83L, "s:AB12")
        assertEquals("s:AB12", coop.getStringExtra(MainActivity.OPEN_NOTE))
        assertFalse(coop.hasExtra(MainActivity.HISTORY_ID))
        assertEquals(83L, Targets.openIntent(c, 83L, "m:main").getLongExtra(MainActivity.HISTORY_ID, 0L))
        assertTrue(File(src, "NotificationsScreen.kt").readText().contains("n.kind == \"target\" && !n.listKey.startsWith(\"s:\")"))
    }

    @Test fun theCoopWishMenuAndPageHavePriceHistory() {
        val a = WishActions(onEdit = {}, onHistory = {}, shareAsIdea = true)
        assertTrue("history" in wishSheetRows(w(85, 10.0), a))
        assertFalse("history" in wishSheetRows(w(85, 10.0), WishActions(onEdit = {})))
        assertTrue(File(src, "WishPageSources.kt").readText().contains("onHistory = if (w.url.isBlank()) null else ({ model.historyId = w.id })\n    ) else"))
        assertTrue(File(src, "WishPageBody.kt").readText().contains("if (history != null) Row("))
    }

    @Test fun aLinkThatCantBeReadOffersTheShopsPage() {
        val add = File(src, "AddWish.kt").readText()
        assertTrue(add.contains("if (st.cantRead && st.url.isNotBlank()) TextButton(") && add.contains("tr(\"Send the shop’s page\")"))
        assertTrue(add.contains("ReportPageDialog(tr(\"Send the shop’s page\")"))
        // The file says what each step did, also when no page could be loaded at all.
        val h = PriceReport.header(w(86, null), "plain request", 0, null, "2.340", "nl-NL",
            listOf("plain request failed: SocketTimeoutException: Read timed out", "hidden browser: no page shown"))
        assertTrue(h.contains("step: plain request failed: SocketTimeoutException: Read timed out\n"))
        assertTrue(h.contains("step: hidden browser: no page shown\n"))
        assertTrue(File(src, "PriceReport.kt").readText().contains("val page = html ?: \"<!-- no page could be loaded -->\\n\""))
        assertNull(Targets.of(86))
    }

    /**
     * A Co-op wish's price history and alert go once the wish is gone from this phone (TODO "Known gaps", 7 December
     * 2026): when you leave or delete the list, and when the wish is deleted for good; not while the same wish is still
     * on one of your own lists or on another Co-op list.
     */
    @Test fun historyGoesWithTheListButNotWhileTheWishIsElsewhere() {
        Cloud.pretendServer = { _, _ -> "[]" }
        try {
            Repo.load(c)
            Shared.lists = listOf(SharedList("GONE1", "k1", "Gone", "", "Sam"), SharedList("STAY2", "k2", "Stays", "", "Sam"))
            Shared.writeCache(c, "GONE1", SharedContent("Gone", emptyList(), "", listOf(w(91, 10.0), w(92, 20.0), w(93, 30.0).copy(bin = 5L), w(94, 40.0))))
            Shared.writeCache(c, "STAY2", SharedContent("Stays", emptyList(), "", listOf(w(92, 20.0))))
            Repo.addMine(c, w(94, 40.0))
            CoopHistory.note(c, "GONE1", listOf(w(91, 10.0), w(92, 20.0), w(93, 30.0), w(94, 40.0)))
            Targets.set(c, w(91, 10.0), 5.0)
            Shared.leave(c, "GONE1")
            assertTrue("gone with the list", History.of(91).isEmpty())
            assertNull(Targets.of(91))
            assertTrue("a wish in the bin goes too", History.of(93).isEmpty())
            assertEquals("still on another Co-op list", 1, History.of(92).size)
            assertEquals("still on your own list", 1, History.of(94).size)
            // Deleted for good (from the bin, the 30 days, or at once) forgets it too.
            assertTrue(File(src, "Bin.kt").readText().contains("CoopHistory.forget(c, e.listCode, listOf(e.wish.id))"))
            assertTrue(File(src, "Bin.kt").readText().contains("CoopHistory.forget(c, l.code, listOf(w.id))"))
            assertTrue(File(src, "SharedWishes.kt").readText().contains("CoopHistory.forget(c, l.code, listOf(id))"))
        } finally {
            Cloud.pretendServer = null
        }
    }
}
