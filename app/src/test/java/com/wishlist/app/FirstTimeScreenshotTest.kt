package com.wishlist.app

import androidx.activity.compose.setContent
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Test

/**
 * The very first start as it is before the overhaul (2 January 2027): the welcome's first step and Home without wishes,
 * in both styles, light and dark, for the design book. Pictures in app/build/outputs/roborazzi/first_*.png; only with
 * -Pwl.screens.
 */
class FirstTimeScreenshotTest : NavigationBase() {
    private val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun settle() = repeat(10) { Thread.sleep(30); compose.mainClock.advanceTimeBy(250); org.robolectric.shadows.ShadowLooper.idleMainLooper() }

    private fun home(style: String, mode: String) {
        compose.runOnUiThread {
            Shared.lastName = "Sam"
            Repo.setLook(app, style, mode, "blue"); Repo.setView(app, "grid"); MoreTip.finish(app)
            Repo.renameMine(app, Repo.openMine, "Sam’s wishlist")
        }
        compose.mainClock.autoAdvance = false
        settle()
        captureScreenRoboImage("build/outputs/roborazzi/first_home_${style}_$mode.png")
    }

    private fun welcome(style: String, mode: String) {
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { compose.activity.setContent { LookTheme(lookFor(style, "blue", mode)) { WelcomeFlow {} } } }
        settle()
        captureScreenRoboImage("build/outputs/roborazzi/first_welcome_${style}_$mode.png")
    }

    @Test fun homeQuietLight() = home("quiet", "light")
    @Test fun homeQuietDark() = home("quiet", "dark")
    @Test fun homeChaosLight() = home("chaos", "light")
    @Test fun homeChaosDark() = home("chaos", "dark")
    @Test fun welcomeQuietLight() = welcome("quiet", "light")
    @Test fun welcomeQuietDark() = welcome("quiet", "dark")
    @Test fun welcomeChaosLight() = welcome("chaos", "light")
    @Test fun welcomeChaosDark() = welcome("chaos", "dark")
}
