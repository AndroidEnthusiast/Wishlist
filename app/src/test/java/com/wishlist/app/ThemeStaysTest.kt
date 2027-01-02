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
        compose.onAllNodes(hasContentDescription("Your profile")).onFirst().performClick(); settle()
        compose.onAllNodes(hasText("App settings")).onFirst().performClick(); settle()
        fun open() = compose.onAllNodes(hasText("Same as phone")).fetchSemanticsNodes().isNotEmpty()
        assertTrue(open())
        compose.onAllNodes(hasText("Teal")).onFirst().performClick(); settle()
        assertEquals("teal", Repo.palette)
        assertTrue("App settings is still open", open())
        // To Gen Z chaos and back (owner: that's where it closed once).
        compose.onAllNodes(hasText("Gen Z chaos")).onFirst().performClick(); settle()
        assertEquals("chaos", Repo.design)
        assertTrue("still open in Gen Z chaos", open())
        compose.onAllNodes(hasText("Purple")).onFirst().performClick(); settle()
        assertEquals("quiet", Repo.design)
        assertTrue("still open after leaving Gen Z chaos", open())
        compose.runOnUiThread { Repo.setLook(app, "quiet", "light", "blue") }
    }

}
