package com.wishlist.app

import android.content.Context
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.After
import org.junit.Before
import org.junit.Test
import androidx.compose.ui.semantics.getOrNull
import java.io.File

/**
 * Pictures of the overhaul's screens (package `ui`) in the real app, both styles, light and dark, with a person who
 * has wishlists, friends and a wishlist made together. Pictures in app/build/outputs/roborazzi/new_*.png; only with
 * -Pwl.screens. Product photos come from the folder in WL_PICS when it is set, plain colours otherwise.
 */
abstract class NewAppShots : NavigationBase() {
    protected val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()

    private fun photo(n: Int): String {
        val made = System.getenv("WL_PICS")?.let { File(it, "$n.png") }?.takeIf { it.exists() }
        val f = File(app.filesDir, "images/p$n.png").apply { parentFile?.mkdirs() }
        if (made != null) made.copyTo(f, true) else {
            val b = android.graphics.Bitmap.createBitmap(300, 360, android.graphics.Bitmap.Config.ARGB_8888)
            b.eraseColor(android.graphics.Color.HSVToColor(floatArrayOf(n * 47f % 360, 0.25f, 0.9f)))
            f.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
        return android.net.Uri.fromFile(f).toString()
    }

    private val day = 86_400_000L
    private fun w(id: Long, pic: Int, name: String, price: Double?, old: Double?, url: String, cat: String = "") =
        Wish(System.currentTimeMillis() - 90 * day + id * day, url, name, "", photo(pic), price, old, "EUR", cat)

    @Before fun seed() {
        NewApp.on = true
        compose.runOnUiThread {
            Repo.setListName(app, "For the house")
            listOf(
                w(1, 6, "Stoneware mugs, set of two", 34.50, null, "https://www.etsy.com/mugs", "Home"),
                w(2, 2, "Tesori D’Oriente Aromatisch Musk, Spray 100 ml", 6.70, 8.91, "https://www.amazon.nl/musk"),
                w(3, 5, "Reading chair in moss green", 229.0, 279.0, "https://www.ikea.com/chair", "Home"),
                w(4, 7, "Headphones with soft ear cups", 229.0, 249.0, "https://www.bol.com/nl/headphones", "Tech"),
                w(5, 1, "Lightweight Track Jacket Reflective Effect", 168.0, null, "https://www.lululemon.com/jacket", "Clothes"),
                w(6, 3, "Table lamp, opal glass", 49.99, null, "https://www.ikea.com/lamp", "Home")
            ).forEach { Repo.addMine(app, it) }
            val second = Repo.createMine(app, "Birthday", "")
            Repo.copyInto(app, second, Repo.myWishes.take(3))
            Repo.createMine(app, "Wishes for a very long weekend away with friends", "")
            Friends.state = FriendsState("ABCD1234", listOf(Person("n", "Noor", 0), Person("a", "Alex", 0), Person("m", "Mum", 0), Person("j", "Jip", 0)), emptyList(), emptyList())
        }
    }

    @After fun off() { NewApp.on = false }

    protected fun settle(n: Int = 10) = repeat(n) { Thread.sleep(25); compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }

    protected var style = ""; private var mode = ""
    private fun look(st: String, m: String) { compose.runOnUiThread { Repo.setLook(app, st, m, "blue") }; settle(6) }

    /** One picture of what is on the screen, in the style and mode of this round. [page]: nothing lies over it, so the layout is measured too. */
    protected fun shot(name: String, page: Boolean = false) {
        settle(6)
        val path = "build/outputs/roborazzi/new_${name}_${style}_$mode.png"
        if (page) compose.guard(path)
        captureScreenRoboImage(path)
    }

    /** Walks through [go] once per style and mode, back on Home each time. */
    protected fun rounds(modes: List<Pair<String, String>> = if (System.getenv("WL_ALL") != null) listOf("quiet" to "light", "chaos" to "light", "quiet" to "dark", "chaos" to "dark") else listOf("quiet" to "light", "chaos" to "dark"), go: () -> Unit) {
        compose.mainClock.autoAdvance = false
        settle()
        for ((st, m) in modes) { style = st; mode = m; look(st, m); go() }
    }

    protected fun press(text: String, hold: Boolean = false, n: Int = 0) {
        val said = androidx.compose.ui.test.SemanticsMatcher("its tap is called $text") { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick)?.label == text }
        val node = compose.onAllNodes((hasText(text, substring = true) or hasContentDescription(text, substring = true) or said) and hasClickAction())[n]
        node.assertExists()
        if (hold) node.performTouchInput { longClick(durationMillis = 700) } else node.performClick()
        settle(8)
    }
    protected fun back(n: Int = 1) = repeat(n) { phoneBack(); settle(8) }
}

/** Home and an open wishlist. */
class NewListScreenshotTest : NewAppShots() {
    @Test fun list() = rounds {
        shot("home", page = true)
        press("For the house"); shot("list")
        press("Newest first"); shot("order"); back()
        press("More options"); shot("more"); back()
        press("Reading chair", hold = true); shot("hold"); back()
        press("More options"); press("Select wishes"); press("Reading chair"); press("Table lamp"); shot("select"); back()
        back()
    }
}

/** A wish's page, its price history, and adding and changing one. */
class NewWishScreenshotTest : NewAppShots() {
    @Test fun wish() = rounds {
        press("Add"); shot("plus"); back()
        press("For the house"); press("Reading chair"); shot("wish")
        press("Price history"); shot("price"); back()
        press("Edit"); shot("edit"); press("Category"); shot("category"); back(3)
    }
}

/** Sheets of a wishlist. */
class NewSheetsScreenshotTest : NewAppShots() {
    @Test fun sheets() = rounds {
        press("Add"); press("New wishlist"); shot("newlist"); back()
        press("For the house"); press("Share"); shot("share"); back()
        press("More options"); press("Wishlist settings"); shot("settings"); press("Change cover photo"); shot("cover"); back(2)
        press("Reading chair", hold = true); press("Move or copy"); shot("move"); back()
        press("Reading chair", hold = true); press("Share", n = 0); shot("sharewish"); back()
        press("Newest first"); press("Change the order"); shot("arrange"); back(2)
    }
}
