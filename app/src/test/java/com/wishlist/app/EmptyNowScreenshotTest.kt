package com.wishlist.app

import androidx.activity.compose.setContent
import androidx.compose.material3.SnackbarHostState
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Test

/**
 * Empty and offline as they are before the overhaul (2 January 2027): Friends without a connection and Gifts I reserved
 * with nothing in it, in both styles, light and dark, for the design book. Pictures in
 * app/build/outputs/roborazzi/emptynow_*.png; only with -Pwl.screens.
 */
class EmptyNowScreenshotTest : NavigationBase() {
    private val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun settle() = repeat(8) { Thread.sleep(20); compose.mainClock.advanceTimeBy(250); org.robolectric.shadows.ShadowLooper.idleMainLooper() }

    private fun each(name: String, content: @androidx.compose.runtime.Composable (chaos: Boolean) -> Unit) {
        compose.mainClock.autoAdvance = false
        StillSpinners.on = true
        for (style in listOf("quiet", "chaos")) for (mode in listOf("light", "dark")) {
            compose.runOnUiThread { compose.activity.setContent {} }
            settle()
            compose.runOnUiThread { compose.activity.setContent { LookTheme(lookFor(style, "blue", mode)) { content(style == "chaos") } } }
            settle()
            captureScreenRoboImage("build/outputs/roborazzi/emptynow_${name}_${style}_$mode.png")
        }
    }

    @Test fun friendsOffline() {
        Cloud.pretendServer = { _, _ -> throw java.io.IOException("offline") }
        compose.runOnUiThread { Shared.lastName = "Sam"; Friends.load(app); Friends.state = null }
        each("friends") { chaos ->
            val snack = SnackbarHostState()
            if (chaos) com.wishlist.app.old.FriendsHome(snack, {}, {}) else FriendsHome(snack, {}, {})
        }
        Cloud.pretendServer = null
    }

    @Test fun nothingReserved() = each("reserved") { chaos ->
        if (chaos) com.wishlist.app.old.ReservedScreen(onClose = {}, onOpen = {}) else ReservedScreen(onClose = {}, onOpen = {})
    }
}
