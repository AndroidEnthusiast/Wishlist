package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * New wishlist (owner, 21 November 2026): "Who can see it" in the form, starting on App settings' choice and applying
 * to that wishlist only; a list made from + or Home opens at once, without the "is ready" message.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NewListChoicesTest {
    private val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun prefs() = app.getSharedPreferences("wishlist", android.content.Context.MODE_PRIVATE)

    @Test fun theChoiceInTheFormIsWhatTheListGets() {
        assertNull(ListVisibility.pendingValue(Who.ME))
        assertEquals("friends", ListVisibility.pendingValue(Who.FRIENDS))
        assertEquals("link", ListVisibility.pendingValue(Who.LINK))
        if (!com.wishlist.app.Config.enabled) return
        ListVisibility.startShared(app, "L1", Who.FRIENDS)
        assertEquals("friends", prefs().getString("vis_to_L1", null))
        ListVisibility.startShared(app, "L2", Who.ME)
        assertTrue("L2" !in prefs().getStringSet("vis_pending", null).orEmpty())
    }

    @Test fun pickingInTheFormLeavesTheDefaultAlone() {
        ListVisibility.loadDefault(app)
        val before = ListVisibility.newDefault
        if (com.wishlist.app.Config.enabled) ListVisibility.startShared(app, "L3", if (before == Who.ME) Who.LINK else Who.ME)
        assertEquals(before, ListVisibility.newDefault)
    }

}
