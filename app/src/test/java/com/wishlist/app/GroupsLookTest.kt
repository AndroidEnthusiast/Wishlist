package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Groups and gift exchanges in the calm style (owner, 5 December 2026): Group settings "Like a list's settings",
 * exchanges "Rows in white groups" with Remove in red words, the screen top with the big title. Gen Z chaos keeps
 * its copies in old/.
 */
class GroupsLookTest {
    private val dir = File("src/main/java/com/wishlist/app")
    private fun src(f: String) = File(dir, f).readText()

    @Test fun exchangesLine() {
        assertEquals("", exchangesLine(0, 0))
        assertEquals("1 exchange", exchangesLine(1, 0))
        assertEquals("2 exchanges · 1 invitation", exchangesLine(2, 1))
        assertEquals("3 invitations", exchangesLine(0, 3))
    }

    @Test fun groupSettingsIsTheCalmForm() {
        val s = src("GroupSettings.kt")
        assertTrue(s.contains("ListSettingsSheet(savedName, snack, { close() }, subtitle = tr(\"Group settings\"))"))
        assertTrue(s.contains("tr(\"Delete group\"), { askDelete = true }, danger = true"))
        assertTrue(s.contains("checked = inviteAll"))
        assertTrue(s.contains("com.wishlist.app.old.GroupSettingsDialog("))
        assertTrue(File(dir, "old/GroupSettings.kt").exists())
    }

    @Test fun exchangesAreRowsInWhiteGroups() {
        val page = src("ExchangeScreen.kt")
        assertTrue(page.contains("GxPeople("))
        assertTrue(page.contains("LinkButton(danger = true, onClick = { st.removing = m }) { Text(tr(\"Remove\")) }"))
        assertTrue(!page.contains("TopAppBar("))
        val list = src("ExchangesList.kt")
        assertTrue(list.contains("GroupItem(i, Exchanges.list.size"))
        assertTrue(!list.contains("TopAppBar("))
        assertTrue(!src("GroupScreen.kt").contains("TopAppBar("))
        for (f in listOf("ExchangeScreen.kt", "ExchangesList.kt", "GroupScreen.kt", "ExchangeRows.kt")) assertTrue(File(dir, "old/$f").exists())
    }
}
