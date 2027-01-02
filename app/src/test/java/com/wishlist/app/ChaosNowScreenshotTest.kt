package com.wishlist.app

import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Test

/**
 * Gen Z chaos as it is before the overhaul (owner, 2 January 2027): Home and a wishlist, light and dark, for the design
 * book and for `themes/gen-z-chaos-2.366/`. Pictures in app/build/outputs/roborazzi/chaosnow_*.png.
 */
class ChaosNowScreenshotTest : NavigationBase() {
    private val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun settle() = repeat(10) { Thread.sleep(30); compose.mainClock.advanceTimeBy(250); org.robolectric.shadows.ShadowLooper.idleMainLooper() }

    private fun shot(mode: String, list: Boolean) {
        compose.runOnUiThread {
            Shared.lastName = "Sam"
            Repo.setLook(app, "chaos", mode, "blue"); Repo.setView(app, "grid"); MoreTip.finish(app)
            listOf(
                Wish(9501, "https://shop.example/a", "Wireless headphones", "", "", 219.0, 249.0, "EUR", ""),
                Wish(9502, "https://shop.example/b", "Reading chair in moss green", "", "", 229.0, null, "EUR", ""),
                Wish(9503, "https://shop.example/c", "Table lamp, opal glass", "", "", 59.99, null, "EUR", "")
            ).forEach { w -> if (Repo.myWishes.none { it.id == w.id }) Repo.addMine(app, w) }
        }
        if (list) send(open(MainActivity.OPEN_NOTE, "m:" + Repo.mineIds.first()))
        compose.mainClock.autoAdvance = false
        settle()
        captureScreenRoboImage("build/outputs/roborazzi/chaosnow_${if (list) "list" else "home"}_$mode.png")
    }

    @Test fun homeLight() = shot("light", false)
    @Test fun homeDark() = shot("dark", false)
    @Test fun listLight() = shot("light", true)
    @Test fun listDark() = shot("dark", true)
}
