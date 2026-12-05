package com.wishlist.app

import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.captureScreenRoboImage
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import org.junit.Test

/**
 * The pickers of the owner's journeys (Stage D3, 5 December 2026): "How many will you buy?", a list's occasion and the
 * day-and-month picker, Quiet light and dark. Pictures in app/build/outputs/roborazzi/pickers_*.png; only with
 * -Pwl.screens. ("Move or copy?" has its own: MoveCopyScreenshotTest.)
 */
class PickersScreenshotTest : NavigationBase() {
    private fun each(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        for (m in listOf("light", "dark")) {
            compose.runOnUiThread { compose.activity.setContent {} }
            repeat(8) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
            compose.runOnUiThread { compose.activity.setContent { LookTheme(lookFor("quiet", "blue", m)) { content() } } }
            repeat(8) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
            val path = "build/outputs/roborazzi/pickers_${name}_$m.png"
            compose.guard(path); captureScreenRoboImage(path)
        }
    }

    @Test fun howMany() { each("howmany") { ReserveCountSheet(Wish(7, "https://shop.example/7", "Wool socks", "", "", 12.5, null, "EUR", "", qty = 4), max = 4, current = 1, onPick = {}, onClose = {}) } }
    // A list's occasion: one sheet, two steps (owner, 5 December 2026; ListSettingsParts.kt).
    @Test fun occasion() {
        each("occasion") { OccasionSheet(gift = false) {} }
        compose.onAllNodes(androidx.compose.ui.test.hasText("Custom") and androidx.compose.ui.test.hasClickAction()).onFirst().performClick()
        repeat(8) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        compose.guard("build/outputs/roborazzi/pickers_occasion_day_dark.png"); captureScreenRoboImage("build/outputs/roborazzi/pickers_occasion_day_dark.png")
    }
    @Test fun dayMonth() { each("daymonth") { DayMonthDialog(14, 3, { _, _ -> }, {}) } }
}
