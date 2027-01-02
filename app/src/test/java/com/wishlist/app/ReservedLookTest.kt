package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Gifts I reserved in Quiet (Stage D3, owner 5 December 2026): the shared screen top with the big title, per list a
 * heading and one group of gifts with their photos ("Groups per list"), no spinner while it checks online ("Nothing,
 * update quietly": grey rows only while there is nothing to show), and "Still buying …?" as a calm block in the group
 * colour ("A calm white block"). Gen Z chaos keeps its 2.312 page (old/Reserved.kt).
 */
class ReservedLookTest {
    private val dir = File("src/main/java/com/wishlist/app")
    private val page = File(dir, "Reserved.kt").readText()

    @Test fun sharedTopAndGroupsPerList() {
        assertFalse(Regex("\\bTopAppBar\\(").containsMatchIn(page))
        assertTrue(page.contains("ScreenTop(") && page.contains("BigTitle("))
        assertTrue("a heading per list, its gifts in one group", page.contains("GroupLabel(") && page.contains("SheetGroup(g.items.map"))
        assertTrue("each gift with its photo", page.contains("WishThumb("))
    }

    @Test fun checksQuietlyWithoutASpinner() {
        assertFalse(page.contains("CircularProgressIndicator") || page.contains("LinearProgressIndicator"))
        assertTrue("grey rows only while nothing shows yet", page.contains("if (groups.isEmpty() && asks.isEmpty() && loading) WaitingRows()"))
    }

    @Test fun askIsACalmBlockInQuiet() {
        // AskBlock moved to its own file in 2.335.
        val asks = File(dir, "AskBlock.kt").readText()
        val block = asks.substring(asks.indexOf("fun AskBlock("))
        assertTrue(block.contains("if (quiet) Modifier.padding(horizontal = 16.dp, vertical = 6.dp).clip(Squircle(18.dp)).background(look.pageGroupFill())"))
    }

    @Test fun genZChaosKeepsItsPage() {
        val old = File(dir, "old/Reserved.kt").readText()
        assertTrue(old.startsWith("package com.wishlist.app.old"))
        assertTrue(old.contains("TopAppBar(") && old.contains("CircularProgressIndicator("))
    }
}
