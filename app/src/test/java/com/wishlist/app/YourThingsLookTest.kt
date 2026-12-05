package com.wishlist.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The bin and Bought & received in Quiet (D3 big round, owner 5 December 2026): "Restore on the row, tap for more",
 * "Tap the row for Put back", grey shapes while waiting, no spinner. Gen Z chaos keeps its pages (old/BinUi.kt,
 * old/Reminders.kt).
 */
class YourThingsLookTest {
    private val dir = File("src/main/java/com/wishlist/app")
    private val bin = File(dir, "BinUi.kt").readText()
    private val got = File(dir, "Reminders.kt").readText()

    @Test fun theBinIsOneGroupWithRestoreOnEachRow() {
        assertFalse(Regex("\\bTopAppBar\\(").containsMatchIn(bin))
        assertTrue(bin.contains("ScreenTop(") && bin.contains("BigTitle(") && bin.contains("GroupItem("))
        assertTrue("Restore on the row", bin.contains("TextButton(onClick = onRestore"))
        assertTrue("grey shapes while waiting", bin.contains("WaitingRows(") && !bin.contains("CircularProgressIndicator"))
        assertTrue("tap for more: Restore and Delete now", bin.contains("tr(\"Delete now\")"))
        assertTrue("the empty bin says so", bin.contains("tr(\"The bin is empty.\")"))
    }

    @Test fun boughtAndReceivedIsRowsWithPutBack() {
        assertFalse(Regex("\\bTopAppBar\\(").containsMatchIn(got))
        assertTrue(got.contains("ScreenTop(") && got.contains("UnderlineTabs(") && !got.contains("SegmentedTabs("))
        assertTrue(got.contains("SheetGroup(") && got.contains("tr(\"Put back on %s\""))
    }

    @Test fun genZChaosKeepsItsPages() {
        for (f in listOf("old/BinUi.kt", "old/Reminders.kt")) {
            val old = File(dir, f).readText()
            assertTrue(f, old.startsWith("package com.wishlist.app.old"))
        }
    }
}
