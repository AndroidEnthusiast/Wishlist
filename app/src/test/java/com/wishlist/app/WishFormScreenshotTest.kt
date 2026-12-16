package com.wishlist.app

import androidx.activity.compose.setContent
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Test
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput

/**
 * Pictures of the Add / Edit wish form (added for the rebuild, 19 November 2026, so the before/after comparison covers
 * more than the add and edit pictures of ScreenshotTest): editing a wish with details (its category and how many, since 16 December 2026), in
 * light and dark. (Since 16 December 2026 also adding from a shop: the photo row, Price | Save to, the size chips.) Pictures in
 * app/build/outputs/roborazzi/wishform_*.png; only with -Pwl.screens (the class name has "Screenshot").
 */
class WishFormScreenshotTest : NavigationBase() {
    private fun settle() = repeat(10) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
    private fun shot(name: String) { settle(); compose.guard("build/outputs/roborazzi/wishform_$name.png"); captureScreenRoboImage("build/outputs/roborazzi/wishform_$name.png") }

    private val detailed = Wish(
        77L, "https://example.com/blanket", "Cosy wool blanket", "In forest green, please", "", 49.95, null, "EUR", "Home",
        star = true, size = "L", qty = 2
    )

    private fun show(mode: String, edit: Wish?) {
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { compose.activity.setContent { LookTheme(lookFor("quiet", "berry", mode)) { WishDialog(edit, "") {} } } }
        settle()
    }

    @Test fun editDetailed() { show("light", detailed); shot("edit_details") }

    @Test fun editDetailedDark() { show("dark", detailed); shot("edit_details_dark") }

    // Screenshot to wish (20 November 2026): "Wish 2 of 5" with Skip and "Save and next"; without a name the button
    // waits (2.319, the prototype's grey button), also with only a photo.
    @Test fun severalScreenshots() {
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { compose.activity.setContent {
            // Gen Z chaos is the 2.312 app (Chaos.kt): its old form, as in 2.312's picture.
            LookTheme(lookFor("chaos", "berry", "light")) { com.wishlist.app.old.WishDialog(null, "", step = 2 to 5, onSkip = {}, onCancelAsk = {}) {} }
        } }
        settle(); shot("steps_chaos")
        compose.runOnUiThread { compose.activity.setContent {
            LookTheme(lookFor("quiet", "berry", "light")) { WishDialog(null, "", step = 2 to 5, onSkip = {}, onCancelAsk = {}) {} }
        } }
        settle()
        compose.onNodeWithText("Save and next").assertIsNotEnabled()
    }

    @Test fun severalScreenshotsQuiet() {
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { compose.activity.setContent {
            LookTheme(lookFor("quiet", "berry", "light")) { WishDialog(null, "", step = 5 to 5, onSkip = {}, onCancelAsk = {}) {} }
        } }
        settle(); shot("steps_quiet_last")
    }

    // Add a wish (design reset part 7, 2.319): empty, then with a name typed ("No price yet", "You can add a link later").
    private fun add(design: String, mode: String) {
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { compose.activity.setContent { LookTheme(lookFor(design, "berry", mode)) { WishDialog(null, "", chooseList = true) {} } } }
        settle()
    }

    @Test fun addEmpty() {
        add("quiet", "light"); shot("add_empty")
        compose.onNodeWithText("Add to My wishlist").assertIsNotEnabled()
        // The first box is "Link or name" (the second is Price).
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("Desk lamp")
        shot("add_named")
        // A name without a link: the Price box and Save to are right there (owner, 16 December 2026).
        compose.onNodeWithText("Price").assertExists()
        compose.onNodeWithText("Save to").assertExists()
        compose.onNodeWithText("Private wish: only visible to you").assertExists()
        compose.onNodeWithText("Add your own photo", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("Add to My wishlist").assertIsEnabled()
    }

    // Owner, 16 December 2026 (after Giftful's form): a product from a shop in the app: the photo row, Name with
    // "from yest.com", Price | Save to, the size chips, Private; no link box and no More details.
    private val cardigan = Meta(
        "YYSara cardigan | Bronze, a long name that wraps onto two lines", "", "https://img.example/c1.jpg", 34.99, "EUR",
        images = listOf("https://img.example/c1.jpg", "https://img.example/c2.jpg", "https://img.example/c3.jpg"),
        sizes = listOf("XS" to 34.99, "S" to 34.99, "M" to 36.99, "L" to 36.99, "XL" to 39.99)
    )
    private fun fromShop(mode: String) {
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { compose.activity.setContent { LookTheme(lookFor("quiet", "berry", mode)) {
            WishDialog(null, "https://yest.com/products/cardigan", chooseList = true, initialMeta = cardigan, fromShop = true) {}
        } } }
        settle()
    }

    @Test fun addFromShop() {
        fromShop("light"); shot("add_from_shop")
        compose.onNodeWithText("from yest.com").assertExists()
        compose.onNodeWithText("Link or name").assertDoesNotExist()
        compose.onNodeWithText("More details").assertDoesNotExist()
        compose.onNodeWithText("M").assertExists()
        compose.onNodeWithText("Add to My wishlist").assertIsEnabled()
    }

    @Test fun addFromShopDark() { fromShop("dark"); shot("add_from_shop_dark") }

    @Test fun addDark() { add("quiet", "dark"); shot("add_empty_dark") }

    @Test fun addChaos() { add("chaos", "light"); shot("add_chaos") }
}
