package com.wishlist.app

import androidx.activity.compose.setContent
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Test

/**
 * The last screens of the big round (5 December 2026): Welcome, Rescue, Block and Report, and "Delete wish?" on a
 * shared list, in the calm style, light and dark. Pictures in app/build/outputs/roborazzi/rest_*.png; only with
 * -Pwl.screens.
 */
class RestScreenshotTest : NavigationBase() {
    private fun each(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        for (m in listOf("light", "dark")) {
            compose.runOnUiThread { compose.activity.setContent {} }
            repeat(4) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
            compose.runOnUiThread { compose.activity.setContent { LookTheme(lookFor("quiet", "blue", m)) { content() } } }
            repeat(8) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
            val path = "build/outputs/roborazzi/rest_${name}_$m.png"
            compose.guard(path); captureScreenRoboImage(path)
        }
    }

    private val snack = androidx.compose.material3.SnackbarHostState()

    @Test fun welcome() = each("welcome") { WelcomeFlow {} }
    @Test fun rescue() = each("rescue") { RescueScreen() }
    @Test fun block() = each("block") { BlockDialog("p1", "Ben", snack, {}, {}) }
    @Test fun report() = each("report") { ReportDialog("p1", "Ben", snack) {} }
    @Test fun deleteWish() = each("delete") {
        DeleteQuestion(DeleteFlow.Ask(listOf(Wish(1L, "", "Wool socks", "", "", 12.5, null, "EUR", ""))) {}, {}, {})
    }
}
