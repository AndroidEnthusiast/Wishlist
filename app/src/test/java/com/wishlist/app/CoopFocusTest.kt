package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Owner, 30 November 2026 (a screen recording): tapping a price notification of a Co-op list that wasn't open yet
 * opened the list at the top; a second tap, with the list loaded, scrolled to the wish and let it glow. The list shows
 * its saved copy first and the server's answer a moment later: the wish is now looked for again when it arrives.
 */
class CoopFocusTest : NavigationBase() {
    private fun settle() = repeat(12) { Thread.sleep(20); compose.mainClock.advanceTimeBy(250); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
    private fun w(id: Long, t: String) = Wish(id, "https://shop.example/$id", t, "", "", 10.0, null, "EUR", "")

    @Test fun aWishThatArrivesFromTheServerAMomentLaterStillGlows() {
        compose.mainClock.autoAdvance = false
        val c = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread { Shared.lists = listOf(SharedList("SHCODE1", "SHKEY1234567890", "Clothing")) }
        // The saved copy on the phone doesn't have the wish yet.
        compose.runOnUiThread { Shared.content = SharedContent("Clothing", wishes = listOf(w(1, "Blazer"))) }
        send(Alerts.priceIntent(c, 42L, "s:SHCODE1"))
        settle()
        assertEquals("waits for the list", 42L, WishFocus.target)
        // The server's answer: now the wish is there.
        compose.runOnUiThread { Shared.content = SharedContent("Clothing", wishes = listOf(w(1, "Blazer"), w(42, "Polo shirt"))) }
        // Watched while waiting: the glow lasts 1.8 s, so with the wish already in sight it can be over by the end.
        var glowed = false
        repeat(12) {
            Thread.sleep(20); compose.mainClock.advanceTimeBy(250); org.robolectric.shadows.ShadowLooper.idleMainLooper()
            if (WishFocus.glowing?.first == 42L) glowed = true
        }
        org.junit.Assert.assertTrue("it glows", glowed)
    }
}
