package com.wishlist.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A list's tools as in the design reset (owner, 5 December 2026, Stage D3): "All ⌄" and "Newest ⌄" as plain white
 * pills without an outline in a 48 dp tap area, on your own, Co-op and friends' lists alike; the category sheet like the
 * sort sheet (dark words, lines between rows, the count in grey at the right, lined up, and the tick on the chosen one).
 * Gen Z chaos keeps its 2.312 tools (`old/ListTools.kt`). Pictures: `ScreenshotTest.listTools`.
 */
class ListToolsLookTest {
    private fun src(f: String) = File("src/main/java/com/wishlist/app", f).readText()

    @Test fun pillsWithoutAnOutline() {
        val tools = src("ListTools.kt")
        val pill = tools.substring(tools.indexOf("fun Modifier.toolPill("))
        assertTrue("48 dp to tap", pill.contains("height(48.dp)"))
        assertFalse("no outline", pill.contains("edgeLine(") || pill.contains("border("))
        assertTrue("the category pill", tools.contains("Modifier.toolPill { onMenu(true) }"))
        assertTrue("the sort pill", src("Browse.kt").contains(".toolPill { open = true }"))
        assertTrue("a friend's list has the same pills", src("Friend.kt").contains("pills = true"))
    }

    @Test fun theCategorySheetLooksLikeTheSortSheet() {
        val tools = src("ListTools.kt")
        assertFalse("not the older grey rows", tools.contains("CatMenuRow("))
        assertTrue("menu rows with a tick", tools.contains("selected = c == sel"))
        assertTrue("room for the tick, so the counts line up", tools.contains("if (c != sel) Spacer(Modifier.width(22.dp))"))
        val menu = src("MenuSheet.kt")
        assertTrue("a row can show its count and the tick together", menu.contains("if (trailingIcon != null) trailingIcon()\n        if (selected)"))
    }
}
