package com.wishlist.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollToKey
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Test

/**
 * Pictures of the Shopping tab (owner, 19 December 2026, step 3; before: 17 December and My shops, 19 November):
 * All shops (dark too), a category chip, + saving a shop, My shops (empty, with shops, with a shop that doesn't work
 * and its sheet), Recently opened, Add shop from My shops, a shop open inside the app, search with and without a match,
 * the product search and offline. Logos come from the web pages: here none are downloaded, so every tile shows its
 * name in its colour (the name tile). Pictures in app/build/outputs/roborazzi/shops_*.png; only with -Pwl.screens.
 */
class ShopsScreenshotTest : NavigationBase() {
    private fun settle() = repeat(10) { Thread.sleep(30); compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
    private fun shot(name: String) { settle(); compose.guard("build/outputs/roborazzi/shops_$name.png"); compose.onRoot().captureRoboImage("build/outputs/roborazzi/shops_$name.png") }
    private fun screen(name: String) { settle(); compose.guard("build/outputs/roborazzi/shops_$name.png"); captureScreenRoboImage("build/outputs/roborazzi/shops_$name.png") }
    // Scrolling needs the clock running (it is paused for steady pictures, so the scroll would wait for ever). The
    // grid is lazy: a shop far down isn't there until the grid scrolls to it.
    private fun find(m: androidx.compose.ui.test.SemanticsMatcher): androidx.compose.ui.test.SemanticsNodeInteraction {
        compose.mainClock.autoAdvance = true
        if (compose.onAllNodes(m).fetchSemanticsNodes().isEmpty()) {
            val lists = compose.onAllNodes(hasScrollToNodeAction())
            for (i in 0 until lists.fetchSemanticsNodes().size) {
                try { lists[i].performScrollToNode(m); break } catch (e: AssertionError) { /* not in this one */ }
            }
        }
        val n = compose.onAllNodes(m).onFirst()
        try { n.performScrollTo() } catch (e: AssertionError) { /* inside a lazy list: already in sight */ }
        compose.waitForIdle(); compose.mainClock.autoAdvance = false
        return n
    }
    // A shop of the grid by its key ("s" + its address), scrolled into sight.
    private fun toShop(host: String) {
        compose.mainClock.autoAdvance = true
        // The pager between the two tabs has keys too: try each list until the grid answers.
        val lists = compose.onAllNodes(androidx.compose.ui.test.hasScrollToKeyAction())
        val done = (0 until lists.fetchSemanticsNodes().size).any { i -> try { lists[i].performScrollToKey("s$host"); true } catch (e: IllegalArgumentException) { false } }
        check(done) { "no grid with $host" }
        compose.waitForIdle(); compose.mainClock.autoAdvance = false; settle()
    }
    private fun press(text: String) { find(hasText(text) and hasClickAction()).performClick(); settle() }
    // Tiles have no words on them, only their name read out.
    private fun tile(name: String) { find(hasContentDescription(name) and hasClickAction()).performClick(); settle() }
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

    // A category chip filters the grid at once.
    @Test fun chip() { shops(); press("Tech"); shot("chip") }

    // Holding a tile: its sheet with "Save to My shops"; saved, a tiny check mark; My shops shows it, "Add a shop" last.
    @Test fun saveToMyShops() {
        shops()
        toShop("hema.nl"); find(hasContentDescription("HEMA") and hasClickAction()).performTouchInput { longClick() }; settle()
        screen("hold_sheet")
        press("Save to My shops"); shot("saved")
        tap("My shops"); shot("mine")
    }

    // My shops before anything is saved: the tip and "Browse all shops".
    @Test fun myShopsEmpty() { shops(); tap("My shops"); shot("mine_empty") }

    // A saved shop that stopped working (Bart Smit) or left the list stays, faded; your own shop is there too.
    @Test fun myShopsBroken() {
        compose.runOnUiThread {
            Shops.add(app(), "Kruidvat", "kruidvat.nl")
            MyShops.add(app(), Shop("Kruidvat", "https://kruidvat.nl/"))
            MyShops.add(app(), Shop("Bart Smit", "https://www.bartsmit.com/"))
            MyShops.add(app(), Shop("Gone Shop With A Long Name", "https://gone.example/"))
        }
        shops(); tap("My shops"); shot("mine_broken")
        tile("Bart Smit"); screen("mine_broken_sheet")
    }

    // Recently opened: one small row above the chips.
    @Test fun recentlyOpened() {
        compose.runOnUiThread { listOf("https://www.zara.com/nl/", "https://www.hema.nl/").forEach { ShopCatalog.opened(app(), Shop("x", it)) } }
        shops(); shot("recent")
    }

    // The + in the top bar of My shops: the Add shop form with "Choose a logo (optional)".
    @Test fun addShop() {
        shops(); tap("My shops"); settle()
        compose.onAllNodes(hasContentDescription("Add a shop by its link") and hasClickAction()).onFirst().performClick(); settle()
        screen("add")
        compose.onAllNodes(hasSetTextAction() and hasAnyAncestor(isDialog())).onFirst().performTextInput("coolblue.nl")
        compose.onAllNodes(hasText("Add") and hasClickAction() and hasAnyAncestor(isDialog())).onFirst().performClick(); shot("add_listshop")
    }

    @Test fun openShop() { shops(); toShop("hema.nl"); tile("HEMA"); screen("browser") }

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
