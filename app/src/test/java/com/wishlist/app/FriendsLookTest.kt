package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The Friends tab in Quiet (big round, owner 5 December 2026: pages of rows "Like Gifts I reserved"): the screen top
 * with the big title, small headings, requests and friends in white groups, no spinner. Gen Z chaos keeps its page
 * (old/FriendsTab.kt, old/FriendsRows.kt).
 */
class FriendsLookTest {
    private val dir = File("src/main/java/com/wishlist/app")

    @Test fun theLines() {
        assertEquals("", friendsLine(null))
        assertEquals("No friends yet", friendsLine(FriendsState("C", emptyList(), emptyList(), emptyList())))
        assertEquals("2 friends · 1 request", friendsLine(FriendsState("C", listOf(Person("a", "A", 0), Person("b", "B", 0)), listOf(Person("c", "C", 0)), emptyList())))
        val f = Person("a", "A", 0, lists = listOf(FriendList("L", "Birthday", 1)))
        assertEquals("1 wishlist", friendLine(f, null, 0))
        assertEquals("🎂 Birthday tomorrow · 3 new wishes", friendLine(f, 1, 3))
        assertEquals("2 new wishes", friendLine(f, 90, 2))
    }

    @Test fun whiteGroupsUnderTheScreenTop() {
        val tab = File(dir, "FriendsTab.kt").readText()
        val home = tab.substring(tab.indexOf("internal fun FriendsHome("))
        assertTrue(home.contains("ScreenTop(") && home.contains("BigTitle(") && !Regex("\\bTopAppBar\\(").containsMatchIn(home))
        assertTrue(home.contains("GroupItem(i, ordered.size)") && home.contains("GroupItem(i, s.incoming.size)"))
        val rows = File(dir, "FriendsRows.kt").readText()
        assertFalse("no spinner and no old cards", rows.contains("CircularProgressIndicator") || rows.contains("lookCard("))
        // The row and its ⋮ never touch (LayoutGuard): the row's tap area stops before the button.
        assertTrue(rows.contains("Spacer(Modifier.width(8.dp))\n            IconButton(onClick = { menu = true }"))
    }

    @Test fun genZChaosKeepsItsRows() {
        val old = File(dir, "old/FriendsRows.kt").readText()
        assertTrue(old.contains("internal fun FriendRow(") && old.contains("lookCard("))
    }
}
