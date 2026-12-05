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

    @Test fun choicesInFormsAreRowsWithATick() {
        // "Rows with a tick everywhere" (owner, 5 December 2026): RadioRow draws a tick in Quiet, the round button
        // only in Gen Z chaos, and no form draws its own round buttons any more.
        val rows = File(dir, "Rows.kt").readText()
        val radio = rows.substring(rows.indexOf("fun RadioRow("))
        assertTrue(radio.contains("if (!quiet) RadioButton(") && radio.contains("if (quiet && selected) Icon(AppIcons.Check"))
        for (f in listOf("ExchangeSettings.kt", "Safety.kt", "SharedManage.kt", "DeleteMe.kt")) {
            assertFalse(f, File(dir, f).readText().contains("RadioButton("))
        }
        val who = File(dir, "ListSharing.kt").readText()
        val picker = who.substring(who.indexOf("fun WhoPicker("), who.indexOf("private fun Choice("))
        assertTrue("New wishlist's Privacy: rows with a tick", picker.contains("chosen = value == w") && picker.contains("SheetGroup(inset = 0.dp"))
    }

    @Test fun importWaitsWithGreyShapesAndLevelsHasTheScreenTop() {
        val import = File(dir, "ImportUi.kt").readText()
        assertTrue(import.contains("WaitingRows(edge = 0.dp)") && !import.contains("CircularProgressIndicator"))
        val levels = File(dir, "LevelsScreen.kt").readText()
        assertTrue(levels.contains("ScreenTop(") && !Regex("\\bTopAppBar\\(").containsMatchIn(levels))
        assertTrue(File(dir, "old/LevelsScreen.kt").readText().contains("TopAppBar("))
        // Grey shapes hold still in picture checks, or a picture could never be taken.
        assertTrue(File(dir, "WishPage.kt").readText().contains("if (StillSpinners.on || remember { animationsOff(ctx) })"))
    }
}
