package com.wishlist.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The design reset's first part (owner, 3 December 2026; docs/decisions/look.md, "The design reset, part 1"): calmer
 * cards in Quiet (the photo, name, price, heart and ⋮; share and the bin in the ⋮ sheet, Delete as its last red row),
 * a wish deleted at once with Undo, a one-time tip, and only Grid and Rows.
 */
class CalmCardsTest : NavigationBase() {
    private val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()

    private fun openOwnList(view: String) {
        compose.runOnUiThread {
            Repo.setLook(app, "quiet", "light", Repo.palette); Repo.setView(app, view)
            // The pretend phone keeps its lists between checks of one run: add only what isn't there yet.
            listOf(
                Wish(9101, "https://example.com/a", "Ceramic teapot", "", "", 20.0, null, "EUR", "Home"),
                Wish(9102, "https://example.com/b", "Rain jacket", "", "", 80.0, null, "EUR", "Home")
            ).filter { w -> Repo.myWishes.none { it.id == w.id } }.forEach { Repo.addMine(app, it) }
        }
        send(open(MainActivity.OPEN_NOTE, "m:" + Repo.mineIds.first()))
        compose.waitForIdle()
    }

    private fun count(m: androidx.compose.ui.test.SemanticsMatcher) = compose.onAllNodes(m).fetchSemanticsNodes().size

    private fun cardsCarryOnlyTheHeartAndMore(view: String) {
        openOwnList(view)
        shows("Ceramic teapot")
        assertEquals("no bin on the cards ($view)", 0, count(hasContentDescription("Delete") and hasClickAction()))
        assertEquals("no share on the cards ($view)", 0, count(hasContentDescription("Share") and hasClickAction()))
        assertTrue("a ⋮ per card ($view)", count(hasContentDescription("More") and hasClickAction()) >= 2)
        assertTrue("a heart per card ($view)", count(hasContentDescription("Love this wish")) >= 2)
    }

    @Test fun rowsCarryOnlyTheHeartAndMore() = cardsCarryOnlyTheHeartAndMore("rows")
    @Test fun gridCarriesOnlyTheHeartAndMore() = cardsCarryOnlyTheHeartAndMore("grid")

    /** ⋮ › Delete: gone at once, no question, "Wish moved to the bin" with Undo. */
    @Test fun deleteFromTheSheetIsAtOnceWithUndo() {
        openOwnList("rows")
        val before = Repo.wishes.count { it.bin == 0L }
        compose.onAllNodes(hasContentDescription("More") and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        compose.onAllNodes(hasText("Delete") and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        assertNull("no question on your own list", DeleteFlow.asking)
        assertEquals("no question on screen", 0, count(hasText("Delete wish?")))
        assertEquals("one wish fewer", before - 1, Repo.wishes.count { it.bin == 0L })
        shows("Wish moved to the bin")
        tap("Undo")
        compose.waitForIdle()
        assertEquals("Undo puts it back", before, Repo.wishes.count { it.bin == 0L })
    }

    /** The tip shows once in Quiet, goes with Got it or once a ⋮ sheet was opened, and never in Gen Z chaos. */
    @Test fun theTipShowsOnceInQuiet() {
        val w = listOf(Wish(9105, "", "Mug", "", "", null, null, "EUR", ""))
        app.getSharedPreferences("wishlist", android.content.Context.MODE_PRIVATE).edit().remove("more_tip_done").commit()
        assertFalse("no wishes, no tip", MoreTip.shows(app, emptyList(), "quiet"))
        assertFalse("Gen Z chaos keeps its buttons", MoreTip.shows(app, w, "chaos"))
        assertTrue(MoreTip.shows(app, w, "quiet"))
        MoreTip.finish(app)
        assertFalse("never again", MoreTip.shows(app, w, "quiet"))
    }

    @Test fun theTipCardGoesWithGotIt() {
        app.getSharedPreferences("wishlist", android.content.Context.MODE_PRIVATE).edit().remove("more_tip_done").commit()
        openOwnList("grid")
        shows("Tap ⋮ on a wish to share, move or delete it.")
        tap("Got it")
        compose.waitForIdle()
        assertTrue(MoreTip.done(app))
        assertEquals(0, count(hasText("Tap ⋮ on a wish to share, move or delete it.")))
    }

    /** Only Grid and Rows: Large cards (and anything older) become the grid. */
    @Test fun onlyGridAndRows() {
        assertEquals("grid", viewOrGrid("list"))
        assertEquals("grid", viewOrGrid("grid"))
        assertEquals("rows", viewOrGrid("rows"))
        compose.runOnUiThread { Repo.setView(app, "list") }
        assertEquals("grid", Repo.view)
        assertFalse(java.io.File("src/main/java/com/wishlist/app/WishCard.kt").exists())
    }
}
