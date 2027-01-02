package com.wishlist.app

import androidx.activity.compose.setContent
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Stage D1, the shared parts of the design reset (owner, 4 December 2026; docs/ROADMAP.md, docs/STYLE.md "Shared parts"): one screen top
 * ([ScreenTop]: ←, the fading name, icons, ⋮ as a sheet, search in the bar), one big title ([BigTitle]), the tabs as
 * words ([UnderlineTabs]) and the one-line notice ([OneLineNotice]). A list and a friend's list use the same top, so a
 * change to a part reaches every screen; no screen draws its own copy.
 */
class ScreenPartsTest : NavigationBase() {
    private fun src(f: String) = File("src/main/java/com/wishlist/app", f).readText()

    @Test fun theScreensUseTheSharedParts() {
        for (f in listOf("ListTop.kt", "FriendTop.kt")) {
            val s = src(f)
            assertTrue("$f uses the screen top", s.contains("ScreenTop("))
            assertFalse("$f has no top bar of its own", s.contains("TopAppBar(") || s.contains("DropdownMenu("))
        }
        assertTrue(src("ListTop.kt").contains("BigTitle(") && src("Friend.kt").contains("BigTitle("))
        assertTrue(src("HomeNotices.kt").contains("OneLineNotice("))
        // Each part is made in one place only.
        val dir = File("src/main/java/com/wishlist/app")
        for ((part, home) in listOf("fun ScreenTop(" to "ScreenTop.kt", "fun BigTitle(" to "ScreenTop.kt",
            "fun ListSearchField(" to "ScreenTop.kt", "fun UnderlineTabs(" to "ScreenParts.kt", "fun OneLineNotice(" to "ScreenParts.kt")) {
            val where = dir.walk().filter { it.isFile && it.name.endsWith(".kt") && it.readText().contains(part) }.map { it.name }.toList()
            assertEquals(part, listOf(home), where)
        }
    }

}
