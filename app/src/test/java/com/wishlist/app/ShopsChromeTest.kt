package com.wishlist.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Test

/** "Open in Chrome" (owner, 30 November 2026): for every shop, in its ⋮: some shops refuse the app's browser. */
class ShopsChromeTest : NavigationBase() {
    private fun settle() = repeat(10) { Thread.sleep(30); compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }

    @Test fun aShopCanOpenInChrome() {
        compose.mainClock.autoAdvance = false; settle(); tap("Shops"); settle()
        // Action is one of the first shops of All shops (A–Z), on screen at once.
        compose.onAllNodes(hasText("Action") and hasClickAction()).onFirst().performClick(); settle()
        compose.onAllNodes(hasContentDescription("More options") and hasClickAction()).onLast().performClick(); settle()
        assertEquals(1, compose.onAllNodes(hasText("Open in Chrome")).fetchSemanticsNodes().size)
    }


}
