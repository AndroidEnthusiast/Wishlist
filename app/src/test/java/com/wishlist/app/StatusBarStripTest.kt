package com.wishlist.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Owner, 28 November 2026 (Gen Z chaos screenshots): a slice of the pink circle showed next to the clock, above the
 * top bar. The style's dots and circles are never drawn under the phone's status bar on a full screen; the Theme
 * screen's small preview keeps its whole drawing.
 */
class StatusBarStripTest {
    private fun src(f: String) = File("src/main/java/com/wishlist/app", f).readText()

    @Test fun pagesStartUnderTheStatusBar() {
        for (f in listOf("ui/App.kt", "ui/Arrange.kt")) assertTrue(f, src(f).contains("windowInsetsPadding(WindowInsets.statusBars)"))
    }

}
