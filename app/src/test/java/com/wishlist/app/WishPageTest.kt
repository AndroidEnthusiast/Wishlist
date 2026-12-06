package com.wishlist.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A wish's own page (design reset part 2, owner 4 December 2026; docs/decisions/look.md "part 2"): a tap on a card
 * opens it (Grid and Rows, Quiet and Gen Z chaos); ⌄ or Back closes it; only the details that are filled in; the red
 * tag; "Open in shop" only with a link; Delete from its ⋮ closes it quietly; a Co-op wish that goes while it is open
 * closes it with "This wish was removed"; a notification opens the list and then the page.
 */
class WishPageTest : NavigationBase() {
    private val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private val shirt = Wish(9201, "https://shop.example/shirt", "Linen shirt", "Light and loose", "", 30.0, 40.0, "EUR", "")
        .copy(size = "M", note = "Sage green", qty = 2)
    private val mug = Wish(9202, "", "Plain mug", "", "", null, null, "EUR", "")

    private fun openOwnList(view: String, design: String = "quiet") {
        compose.runOnUiThread {
            Repo.setLook(app, design, "light", Repo.palette); Repo.setView(app, view)
            // The pretend phone keeps its lists between checks of one run: add only what isn't there yet.
            // Exactly as written here, whatever an earlier check did to them.
            listOf(shirt, mug).forEach { w -> if (Repo.myWishes.none { it.id == w.id }) Repo.addMine(app, w) else Repo.replaceMine(app, w) }
            MoreTip.finish(app)
        }
        send(open(MainActivity.OPEN_NOTE, "m:" + Repo.mineIds.first()))
        compose.waitForIdle()
    }

    private fun count(text: String) = compose.onAllNodes(hasText(text)).fetchSemanticsNodes().size

    private fun pageOpen(design: String, view: String) {
        openOwnList(view, design)
        tap("Linen shirt")
        assertTrue(pageShown())
        shows("Open in shop")
        shows("Price history")
                shows("−25% since added")
        // Note and Note for givers are gone, old ones too (owner, 6 December 2026).
        assertEquals(0, count("Light and loose")); assertEquals(0, count("Sage green"))
        shows("Size"); shows("How many")
        assertEquals("Added by is for Co-op lists only", 0, count("Added by"))
        phoneBack()
        compose.waitForIdle()
        assertFalse("Back closes it", pageShown())
    }

    @Test fun aTapOnAGridCardOpensItsPage() = pageOpen("quiet", "grid")
    @Test fun aTapOnARowOpensItsPage() = pageOpen("quiet", "rows")
    // Gen Z chaos is the 2.312 app (owner, 4 December 2026; Chaos.kt): no wish pages, a tap shows the photo or the shop.
    @Test fun genZChaosHasNoWishPage() {
        openOwnList("grid", "chaos")
        tap("Linen shirt")
        assertFalse(pageShown())
    }

    @Test fun noLinkMeansNoButtonOnYourOwnWish() {
        openOwnList("rows")
        tap("Plain mug")
        shows("Plain mug")
        assertEquals("no Open in shop without a link", 0, count("Open in shop"))
        assertEquals("no Price history without a link", 0, count("Price history"))
        assertEquals("no empty details", 0, count("Note"))
        // ⌄ closes it too.
        compose.onAllNodes(hasContentDescription("Close") and hasClickAction()).onLast().performClick()
        compose.waitForIdle()
        assertFalse(pageShown())
    }

    /** Delete from the page's ⋮: the page closes at once, "Moved to the bin" with Undo, and no "removed" message. */
    @Test fun deleteFromThePageClosesItQuietly() {
        openOwnList("grid")
        val before = Repo.wishes.count { it.bin == 0L }
        tap("Linen shirt")
        compose.onAllNodes(hasContentDescription("More") and hasClickAction()).onLast().performClick()
        compose.waitForIdle()
        compose.onAllNodes(hasText("Delete") and hasClickAction()).onLast().performClick()
        compose.waitForIdle()
        assertEquals(before - 1, Repo.wishes.count { it.bin == 0L })
        assertFalse("the page closed", pageShown())
        shows("Moved to the bin")
        assertEquals(0, count("This wish was removed"))
        tap("Undo")
        compose.waitForIdle()
        assertEquals(before, Repo.wishes.count { it.bin == 0L })
    }

    /** A Co-op notification opens the list, then the page (Reserve + Open in shop); the wish going closes it. */
    @Test fun aCoopNotificationOpensThePageThatClosesWhenTheWishGoes() {
        compose.mainClock.autoAdvance = false
        fun settle() = repeat(12) { Thread.sleep(20); compose.mainClock.advanceTimeBy(250); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        val polo = Wish(4242, "https://shop.example/polo", "Polo shirt", "", "", 25.0, null, "EUR", "").copy(by = "Alex")
        compose.runOnUiThread {
            Shared.lists = listOf(SharedList("SHPAGE1", "SHKEY1234567891", "Clothing"))
            Shared.content = SharedContent("Clothing", wishes = listOf(polo))
        }
        send(Alerts.priceIntent(app, 4242L, "s:SHPAGE1"))
        settle()
        // The list shows its saved copy first and the server's a moment later (CoopFocusTest): here is the wish.
        compose.runOnUiThread { Shared.content = SharedContent("Clothing", wishes = listOf(polo)) }
        settle()
        assertTrue("the page opened", pageShown())
        assertTrue(count("Reserve") > 0)
        assertTrue(count("Open in shop") > 0)
        assertTrue("Added by on a Co-op list", count("Added by") > 0)
        // Someone else deleted it.
        compose.runOnUiThread { Shared.content = SharedContent("Clothing", wishes = emptyList()) }
        // Not the whole settle: the message stays 2.6 s (design reset part 6).
        repeat(6) { Thread.sleep(20); compose.mainClock.advanceTimeBy(250); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        assertFalse("it closed", pageShown())
        assertTrue(count("This wish was removed") > 0)
        compose.runOnUiThread { Shared.active = null; Shared.lists = emptyList(); Shared.content = SharedContent() }
    }

    @Test fun onlyOthersListsSayTheWishWasRemoved() {
        val m = WishPageModel { null }
        m.show(1, WishPageSource("coop", { null }))
        m.wishGone()
        assertTrue(m.closing)
        assertEquals("This wish was removed", m.closed())
        m.show(1, WishPageSource("own", { null }))
        m.wishGone()
        assertNull("your own list only changes from this phone", m.closed())
        m.show(1, WishPageSource("friend", { null }))
        m.ownAction()
        m.wishGone()
        assertNull("you deleted or moved it yourself", m.closed())
    }

    @Test fun theTagAndTheDetails() {
        assertEquals("Historic low", wishPageTag(shirt, historicLow = true))
        assertEquals("−25% since added", wishPageTag(shirt, historicLow = false))
        assertNull(wishPageTag(mug, false))
        assertEquals(listOf("Size", "How many"), wishPageDetails(shirt, coop = false).map { it.first })
        assertEquals("Added by", wishPageDetails(shirt.copy(by = "Alex"), coop = true).last().first)
        assertTrue(wishPageDetails(mug, coop = true).isEmpty())
        assertNull("only http(s) links open", shopLink(mug.copy(url = "javascript:alert(1)")))
        assertEquals("https://shop.example/shirt", shopLink(shirt))
    }

    @Test fun aPageIsAskedForOnceAndOnlyForAShortWhile() {
        WishFocus.openPage(7L, now = 1_000L)
        assertFalse("another wish", WishFocus.takePage(8L, now = 1_500L))
        assertTrue(WishFocus.takePage(7L, now = 2_000L))
        assertFalse("once", WishFocus.takePage(7L, now = 2_100L))
        WishFocus.openPage(7L, now = 1_000L)
        assertFalse("too late", WishFocus.takePage(7L, now = 60_000L))
    }

    @Test fun thePhotoZoomsAsInThePrototype() {
        assertEquals(4f, ImageZoom.MAX)
        assertEquals(2.5f, ImageZoom.DOUBLE_TAP)
        assertEquals(1.05f, ImageZoom.SETTLE)
    }

    private fun pageShown(): Boolean {
        compose.waitForIdle()
        return compose.onAllNodes(androidx.compose.ui.test.hasTestTag(WISH_PAGE_TAG)).fetchSemanticsNodes().isNotEmpty()
    }
}
