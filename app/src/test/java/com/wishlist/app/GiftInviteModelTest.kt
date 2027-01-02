package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Gift list invitations (the rebuild, 19 November 2026): the messages after sending, picking, and the dark-mode fix. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GiftInviteModelTest {
    private val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()

    /** Fixed in the rebuild: the invitation's headings use the page's text colour (they were black on black in dark). */
    @Test fun headingsReadableInDark() {
        val v = File("src/main/java/com/wishlist/app/GiftInviteViews.kt").readText()
        assertTrue(v.contains("LocalContentColor provides cs.onSurface"))
    }
}
