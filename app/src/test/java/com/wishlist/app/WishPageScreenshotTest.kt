package com.wishlist.app

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Test

/**
 * A wish's own page (design reset part 2) as it looks, with the layout guard (docs/STYLE.md): your own wish in Quiet
 * light and dark and in Gen Z chaos, a long name with every detail, and a Co-op wish with Reserve and Open in shop.
 * Pictures in app/build/outputs/roborazzi/wishpage_*.png.
 */
class WishPageScreenshotTest : NavigationBase() {
    private val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun settle() = repeat(10) { Thread.sleep(30); compose.mainClock.advanceTimeBy(250); org.robolectric.shadows.ShadowLooper.idleMainLooper() }

    private val board = Wish(9401, "https://www.example.com/board", "Board game for four", "", "", 39.95, 49.95, "EUR", "")
        .copy(note = "The family edition", size = "")
    private val book = Wish(9402, "https://shop.example/book", "A very long book title that does not fit on one line at all", "Hardback, about 400 pages, in English", "", 22.5, 30.0, "EUR", "")
        .copy(note = "Hardback, please", size = "M", qty = 2, star = true)

    private fun ownPage(w: Wish, design: String, mode: String, name: String) {
        compose.runOnUiThread {
            Repo.setLook(app, design, mode, Repo.palette); Repo.setView(app, "grid"); MoreTip.finish(app)
            listOf(board, book).forEach { x -> if (Repo.myWishes.none { it.id == x.id }) Repo.addMine(app, x) else Repo.replaceMine(app, x) }
        }
        send(open(MainActivity.OPEN_NOTE, "m:" + Repo.mineIds.first()))
        compose.onAllNodes(hasText(w.title)).onFirst().performClick()
        compose.mainClock.autoAdvance = false
        settle()
        val file = "build/outputs/roborazzi/wishpage_$name.png"
        compose.guard(file); captureScreenRoboImage(file)
    }

    @Test fun quietLight() = ownPage(board, "quiet", "light", "quiet_light")
    @Test fun quietDarkLongName() = ownPage(book, "quiet", "dark", "quiet_dark_long")
    @Test fun chaosLight() = ownPage(book, "chaos", "light", "chaos_light")
    /** Sold out (6 December 2026): the grey label on the photo and "Sold out at example.com" under the price. */
    @Test fun soldOut() {
        compose.runOnUiThread { Repo.addMine(app, board.copy(id = 9404, title = "Sold-out lamp", sold = 5L)) }
        ownPage(board.copy(id = 9404, title = "Sold-out lamp", sold = 5L), "quiet", "light", "soldout")
    }

    /** The shop's description (6 December 2026, the deep dive): "About this product", 4 lines, then More. */
    @Test fun aboutThisProduct() {
        val k = board.copy(id = 9405, title = "Quiet kettle", about = "A quiet kettle that boils 1.7 litres in under four minutes. " +
            "Brushed steel with a soft-touch handle, a limescale filter you can wash, and a light that shows when the water is ready. " +
            "Switches off by itself when it is empty or lifted from its base. Two-year guarantee.")
        compose.runOnUiThread { Repo.addMine(app, k) }
        ownPage(k, "quiet", "light", "about")
    }

    /** Sizes with their own price (7 December 2026): "The price depends on the size, from …" and "Choose size". */
    @Test fun chooseSize() {
        val blazer = board.copy(id = 9406, url = "https://www.zalando.nl/leanne-blazer.html", title = "LEANNE blazer", oldPrice = null, price = 89.95)
        compose.runOnUiThread {
            Repo.addMine(app, blazer)
            ShopSizes.note(app, blazer.url, PriceWatch.Reading(0.0, "EUR", false, noPrice = true,
                sizes = listOf("XS" to 103.95, "S" to 129.9, "M" to 129.9, "L" to 129.9, "XL" to 129.9)))
        }
        ownPage(blazer, "quiet", "light", "choose_size")
        // The card behind says "Choose size" too (2.352): the button on the page is the last one.
        compose.onAllNodes(hasText("Choose size")).onLast().performClick()
        settle()
        val file = "build/outputs/roborazzi/wishpage_which_size.png"
        compose.guard(file); captureScreenRoboImage(file)
    }

    /** Never wrong silently (7 December 2026): a price not confirmed for a day is greyed with "Not checked since …". */
    @Test fun notChecked() {
        val lamp = board.copy(id = 9407, url = "https://shop.example/lamp", title = "Desk lamp", oldPrice = 59.0, price = 49.0)
        val now = System.currentTimeMillis()
        compose.runOnUiThread {
            Repo.setLook(app, "quiet", "light", Repo.palette); Repo.setView(app, "grid"); MoreTip.finish(app)
            Repo.addMine(app, lamp)
            PriceTrust.update(app, listOf(PriceWatchRow(lamp.id, lamp.url, 49.0, "EUR", 49.0, false, null, now - 3 * 86_400_000L, now - 2 * 86_400_000L)), now)
        }
        send(open(MainActivity.OPEN_NOTE, "m:" + Repo.mineIds.first()))
        compose.mainClock.autoAdvance = false
        settle()
        val cards = "build/outputs/roborazzi/wishpage_not_checked_cards.png"
        compose.guard(cards); captureScreenRoboImage(cards)
        compose.mainClock.autoAdvance = true
        compose.onAllNodes(hasText(lamp.title)).onFirst().performClick()
        compose.mainClock.autoAdvance = false
        settle()
        val file = "build/outputs/roborazzi/wishpage_not_checked.png"
        compose.guard(file); captureScreenRoboImage(file)
        compose.runOnUiThread { PriceTrust.update(app, emptyList(), now) }
    }

    @Test fun coopWish() {
        compose.mainClock.autoAdvance = false
        val polo = Wish(9403, "https://shop.example/polo", "Polo shirt", "", "", 25.0, null, "EUR", "").copy(by = "Alex", size = "L")
        compose.runOnUiThread {
            Repo.setLook(app, "quiet", "light", Repo.palette); MoreTip.finish(app)
            Shared.lists = listOf(SharedList("SHSHOT1", "SHKEY1234567892", "Clothing"))
            Shared.content = SharedContent("Clothing", wishes = listOf(polo))
        }
        send(Alerts.priceIntent(app, 9403L, "s:SHSHOT1"))
        settle()
        compose.runOnUiThread { Shared.content = SharedContent("Clothing", wishes = listOf(polo)) }
        settle(); settle()
        val file = "build/outputs/roborazzi/wishpage_coop.png"
        compose.guard(file); captureScreenRoboImage(file)
        compose.runOnUiThread { Shared.active = null; Shared.lists = emptyList(); Shared.content = SharedContent() }
    }
}
