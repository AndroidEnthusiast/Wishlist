package com.wishlist.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.hasSetTextAction
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Test

/**
 * Pictures of the shopping tab (owner, 17 December 2026; before: My shops, 19 November 2026): the shelves, a shop
 * you added (long press removes it), Recently opened, a kind's "See all", All shops A–Z, search with and without a
 * match, Add shop, a shop open inside the app and the product search. Logos come from the web pages: here none are
 * downloaded, so every tile shows its name in its colour (the name tile). Pictures in
 * app/build/outputs/roborazzi/shops_*.png; only with -Pwl.screens (the class name has "Screenshot").
 */
class ShopsScreenshotTest : NavigationBase() {
    private fun settle() = repeat(10) { Thread.sleep(30); compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
    private fun shot(name: String) { settle(); compose.guard("build/outputs/roborazzi/shops_$name.png"); compose.onRoot().captureRoboImage("build/outputs/roborazzi/shops_$name.png") }
    private fun screen(name: String) { settle(); compose.guard("build/outputs/roborazzi/shops_$name.png"); captureScreenRoboImage("build/outputs/roborazzi/shops_$name.png") }
    // Scrolling needs the clock running (it is paused for steady pictures, so the scroll would wait for ever).
    private fun scrolled(n: androidx.compose.ui.test.SemanticsNodeInteraction) = n.also {
        compose.mainClock.autoAdvance = true; it.performScrollTo(); compose.waitForIdle(); compose.mainClock.autoAdvance = false
    }
    private fun press(text: String) { scrolled(compose.onAllNodes(hasText(text) and hasClickAction()).onFirst()).performClick(); settle() }
    // Tiles have no words, only their name read out.
    private fun tile(name: String) { scrolled(compose.onAllNodes(hasContentDescription(name) and hasClickAction()).onFirst()).performClick(); settle() }
    private fun app() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()

    // The look lives in an object that outlives one test: set it every time (the dark picture made the next ones dark).
    private fun shops(mode: String = "light") {
        // Shop icons come from the internet and arrive at random moments in a test: none are asked for, so every
        // tile shows its letter, the same every time.
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread { Repo.setLook(app, Repo.design, mode, Repo.palette) }
        compose.runOnUiThread { (Shops.starters + Shop("x", "https://www.google.com/") + Shop("w", "https://www.wehkamp.nl/")).forEach { ShopIcons.reject(app, it.host, ShopIcons.google(it.host)) } }
        compose.mainClock.autoAdvance = false; settle(); tap("Shopping"); settle()
    }

    @Test fun shopsPage() { shops(); shot("page") }

    @Test fun shopsPageDark() {
        shops("dark"); shot("page_dark")
    }

    // A shop you added: its own shelf, long press removes it (with Undo).
    @Test fun addedByYou() {
        compose.runOnUiThread { Shops.add(app(), "Kruidvat", "kruidvat.nl") }
        shops(); shot("added")
        compose.onAllNodes(hasContentDescription("Kruidvat") and hasClickAction()).onFirst().performTouchInput { longClick() }
        shot("removed")
    }

    // Recently opened comes first once you opened a shop; Popular below it.
    @Test fun recentlyOpened() {
        compose.runOnUiThread { listOf("https://www.zara.com/nl/", "https://www.hema.nl/").forEach { ShopCatalog.opened(app(), Shop("x", it)) } }
        shops(); shot("recent")
    }

    @Test fun addShop() {
        shops()
        tile("Add shop"); screen("add")
        // The pop-up's address box (the first box is the search above it).
        compose.onAllNodes(hasSetTextAction())[1].performTextInput("coolblue.nl")
        // The pop-up's button: no scrolling there.
        compose.onAllNodes(hasText("Add") and hasClickAction()).onFirst().performClick(); screen("add_twice")
    }

    @Test fun openShop() { shops(); tile("HEMA"); screen("browser") }

    @Test fun seeAll() { shops(); press("See all"); screen("kind") }

    @Test fun allShops() { shops(); press("All shops A–Z (%d)".replace("%d", ShopCatalog.shown(app()).size.toString())); screen("az") }

    @Test fun noMatch() {
        shops()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Kruidvat Zuid")
        settle(); shot("search_nomatch")
    }

    @Test fun search() {
        shops()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("wool blanket")
        settle(); shot("search_typed")
    }

    // Search the shops (22 November 2026): the browser with the shop row and "Open in Chrome".
    @Test fun searchOpen() {
        pretendOnline = true
        shops()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("wool blanket")
        compose.onAllNodes(hasSetTextAction()).onFirst().performImeAction()
        screen("search_open")
        pretendOnline = null
    }

    // Offline (the test phone has no network): the message with Try again under the search box.
    @Test fun searchOffline() {
        pretendOnline = false
        shops()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("wool blanket")
        compose.onAllNodes(hasSetTextAction()).onFirst().performImeAction()
        shot("search_offline")
        pretendOnline = null
    }
}
