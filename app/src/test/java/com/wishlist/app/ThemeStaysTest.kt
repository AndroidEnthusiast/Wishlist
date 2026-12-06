package com.wishlist.app

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Choosing a theme keeps the Theme screen open (owner, 6 December 2026: try one, then another, without going back). */
class ThemeStaysTest : NavigationBase() {
    private fun settle() = repeat(10) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }

    @Test fun choosingAThemeKeepsTheScreenOpen() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { Repo.setLook(app, "quiet", "light", "blue") }
        settle()
        compose.onAllNodes(hasContentDescription("Profile and settings")).onFirst().performClick(); settle()
        compose.onAllNodes(hasText("Theme")).onFirst().performClick(); settle()
        assertTrue(compose.onAllNodes(hasText("Appearance")).fetchSemanticsNodes().isNotEmpty())
        compose.onAllNodes(hasText("Teal")).onFirst().performClick(); settle()
        assertEquals("teal", Repo.palette)
        assertTrue("the Theme screen is still open", compose.onAllNodes(hasText("Appearance")).fetchSemanticsNodes().isNotEmpty())
        // To Gen Z chaos and back (owner: that's where it closed, the whole app is swapped then).
        compose.onAllNodes(hasText("Gen Z chaos")).onFirst().performClick(); settle()
        assertEquals("chaos", Repo.design)
        assertTrue("still on Theme in Gen Z chaos", compose.onAllNodes(hasText("Appearance")).fetchSemanticsNodes().isNotEmpty())
        compose.onAllNodes(hasText("Lilac")).onFirst().performClick(); settle()
        assertEquals("quiet", Repo.design)
        assertTrue("still on Theme after leaving Gen Z chaos", compose.onAllNodes(hasText("Appearance")).fetchSemanticsNodes().isNotEmpty())
        compose.runOnUiThread { Repo.setLook(app, "quiet", "light", "blue") }
    }
}
