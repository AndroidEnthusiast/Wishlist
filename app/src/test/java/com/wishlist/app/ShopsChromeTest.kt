package com.wishlist.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * "Open in Chrome" (owner, 30 November 2026): for every shop, also one opened from its tile (a shop that refuses the
 * app's browser, like bol.com, was a dead end there), and in the row of shops only an icon (the words were "very big
 * in that row"). Its name is still read out.
 */
class ShopsChromeTest : NavigationBase() {
    private fun settle() = repeat(10) { Thread.sleep(30); compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
    private fun shops() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread { (Shops.starters + Shop("x", "https://www.google.com/")).forEach { ShopIcons.reject(app, it.host, ShopIcons.google(it.host)) } }
        compose.mainClock.autoAdvance = false; settle(); tap("Shopping"); settle()
    }
    private fun chromeButtons() = compose.onAllNodes(hasContentDescription("Open in Chrome") and hasClickAction()).fetchSemanticsNodes().size
    private fun chromeWords() = compose.onAllNodes(hasText("Open in Chrome")).fetchSemanticsNodes().size

    @Test fun aShopOpenedFromItsTileCanOpenInChrome() {
        shops()
        // HEMA is off screen to the right on the Popular shelf: scroll to it first (with the clock running).
        val hema = compose.onAllNodes(hasContentDescription("HEMA") and hasClickAction()).onFirst()
        compose.mainClock.autoAdvance = true; hema.performScrollTo(); compose.waitForIdle(); compose.mainClock.autoAdvance = false
        hema.performClick(); settle()
        assertEquals("one Open in Chrome button", 1, chromeButtons())
    }

    @Test fun inASearchItIsOnlyAnIcon() {
        pretendOnline = true
        try {
            shops()
            compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("wool blanket")
            compose.onAllNodes(hasSetTextAction()).onFirst().performImeAction(); settle()
            assertEquals("one Open in Chrome button, at the end of the row", 1, chromeButtons())
            assertEquals("no words in the row", 0, chromeWords())
        } finally { pretendOnline = null }
    }
}
