package com.wishlist.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import org.junit.Test

/** What is left of a wish: its price over half a year, its photo on the whole screen and the photo editor. */
class NewPhotoScreenshotTest : NewAppShots() {
    @Test fun photo() = rounds {
        val w = Repo.myWishes.first { it.label.startsWith("Reading") }
        val day = 86_400L; val now = System.currentTimeMillis() / 1000
        val points = listOf(180 to 279.0, 120 to 259.0, 90 to 279.0, 45 to 249.0, 9 to 229.0).map { (d, p) -> PricePoint(now - d * day, p) }
        History::class.java.getDeclaredMethod("setAll", Map::class.java).apply { isAccessible = true }.invoke(History, mapOf(w.id to points))
        press("For the house"); press("Reading chair")
        press("Price history"); shot("pricegraph"); press("Wrong price"); shot("pricewrong"); back(2)
        press("See the photo full screen"); shot("fullphoto"); val cross = SemanticsMatcher("its tap is called Close") { it.config.getOrNull(SemanticsActions.OnClick)?.label == "Close" }
        compose.onAllNodes(cross).onLast().performClick(); settle()
        press("Edit"); press("Edit this photo"); shot("photoeditor"); back(4)
    }
}

/** A wishlist made together: on Home, open, its people, its settings and leaving it. */
class NewTogetherScreenshotTest : NewAppShots() {
    @Test fun together() = rounds {
        val ws = Repo.myWishes.mapIndexed { i, w -> w.copy(id = w.id + 9000, by = if (i % 2 == 0) "Noor" else "Sam") }
        Shared.writeCache(app, "TOGETHER", SharedContent("Our new kitchen", listOf("Home"), "Everything we still need", ws))
        Shared.lists = listOf(SharedList("TOGETHER", "KEY", "Our new kitchen", "OWNER", "Sam"))
        settle(); shot("home2"); open("Our new kitchen"); shot("together")
        press("Table lamp", hold = true); shot("togetherhold"); press("Delete"); shot("togetherask"); back()
        press("More options"); shot("togethermore"); press("Wishlist settings"); shot("togetherset"); back(2)
    }
}

/** App settings' smaller sheets: who made what, and the calls to the server behind the version. */
class NewAboutScreenshotTest : NewAppShots() {
    @Test fun about() = rounds {
        press("Your profile"); press("App settings"); scrollDown()
        press("Licences"); shot("licences"); back()
        press("Version", hold = true); shot("calls"); back(3)
    }
}
