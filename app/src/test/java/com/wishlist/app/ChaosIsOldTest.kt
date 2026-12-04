package com.wishlist.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Gen Z chaos is the 2.312 app (owner, 4 December 2026: "I regret touching Gen Z chaos"; docs/decisions/design-reset.md,
 * last section; Chaos.kt): with chaos on, the app draws the 2.312 screens (package `old`) and works as 2.312 did
 * ("Delete wish?" first, One-tap delete, Large cards, the Display switches, the price check interval, no wish pages);
 * Quiet keeps the design reset.
 */
class ChaosIsOldTest : NavigationBase() {
    private val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    private fun chaos() { compose.runOnUiThread { Repo.setLook(app, "chaos", "light", Repo.palette) }; compose.waitForIdle() }
    private fun quiet() { compose.runOnUiThread { Repo.setLook(app, "quiet", "light", Repo.palette) }; compose.waitForIdle() }

    @Test fun chaosDrawsThe2312Home() {
        // Quiet: the design reset's Home (no "Total value" card, no "Total value" in the three numbers).
        compose.onAllNodes(hasText("Total value")).assertCountEquals(0)
        chaos()
        repeat(8) { compose.mainClock.advanceTimeBy(250); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        com.github.takahirom.roborazzi.captureScreenRoboImage("build/outputs/roborazzi/chaos_home.png")
        assertTrue("2.312's Home", compose.onAllNodes(hasText("Total value")).fetchSemanticsNodes().isNotEmpty())
        quiet()
        compose.onAllNodes(hasText("Total value")).assertCountEquals(0)
    }

    @Test fun chaosWorksAs2312() {
        compose.runOnUiThread {
            Repo.setLook(app, "chaos", "light", Repo.palette)
            // "Delete wish?" first on your own list, unless One-tap delete is on.
            val w = Wish(77, "", "Mug", "", "", null, null, "EUR", "")
            Repo.addMine(app, w)
            DeleteFlow.request(app, w)
            assertTrue(DeleteFlow.asking != null)
            DeleteFlow.cancel()
            DeleteFlow.setOneTap(app, true)
            DeleteFlow.request(app, w)
            assertEquals(null, DeleteFlow.asking)
            DeleteFlow.setOneTap(app, false)
            // Large cards stay; Quiet reads them as the grid.
            Repo.setView(app, "list")
            assertEquals("list", Repo.view)
            // The Display switches count again; the interval is a choice.
            Show.set(app, "home_summary", false)
            assertFalse(Show["home_summary"])
            Repo.setInterval(app, 12)
            assertEquals(12, Repo.intervalHours)
            // No wish pages.
            WishFocus.openPage(77)
            assertFalse(WishFocus.takePage(77))
            Repo.setLook(app, "quiet", "light", Repo.palette)
            assertEquals("grid", Repo.view)
            assertTrue(Show["home_summary"])
            assertEquals(PRICE_CHECK_HOURS, Repo.intervalHours)
            DeleteFlow.request(app, w)
            assertEquals("Quiet deletes at once", null, DeleteFlow.asking)
        }
    }

    @Test fun theOldScreensAreThe2312Code() {
        val dir = File("src/main/java/com/wishlist/app/old")
        val files = dir.listFiles()!!.filter { it.name.endsWith(".kt") }.map { it.name }.toSet()
        for (f in listOf("AppScreen.kt", "Home.kt", "ListScreen.kt", "WishForm.kt", "WishCard.kt", "HomeShare.kt", "Friend.kt", "WishSheet.kt"))
            assertTrue(f, f in files)
        val main = File("src/main/java/com/wishlist/app/MainActivity.kt").readText()
        assertTrue(main.contains("if (Repo.design == \"chaos\") com.wishlist.app.old.App(deep)"))
        // Unchanged screens that open a changed one ask which.
        assertTrue(File("src/main/java/com/wishlist/app/ShotsFlow.kt").readText().contains("if (chaosApp) com.wishlist.app.old.WishDialog("))
        assertTrue(File("src/main/java/com/wishlist/app/GroupScreen.kt").readText().contains("if (chaosApp) com.wishlist.app.old.FriendScreen("))
    }
}

/** Leaving a wish's page (owner, 4 December 2026): it fades out as it lands in its card, with no see-through crawl. */
class WishPageCloseTest {
    @Test fun closingFadesAsItLands() {
        assertEquals(1f, wishPageAlpha(1f, closing = true), 0.001f)
        assertEquals(0f, wishPageAlpha(0f, closing = true), 0.001f)
        assertEquals(0.5f, wishPageAlpha(0f, closing = false), 0.001f)
        // A back swipe leaves it at about half: closing goes on from the same look, with no jump.
        assertEquals(wishPageAlpha(0.5f, false), wishPageAlpha(0.5f, true), 0.001f)
        assertTrue(WISH_PAGE_CLOSE_MS < WISH_PAGE_MS)
    }
}
