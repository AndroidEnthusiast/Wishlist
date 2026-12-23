package com.wishlist.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * You and settings in Quiet (big round, owner 5 December 2026, docs/decisions/design-reset.md "You and settings"): the
 * profile sheet as rows in groups, bare icons in App settings, Profile's delete as a red row, and the app's screen top
 * on Profile, Keep your lists safe, App settings and Theme. Gen Z chaos keeps 2.312 (old/Account.kt, old/Profile.kt,
 * old/ProfileEdit.kt, old/DeleteMe.kt, old/Settings.kt).
 */
class YouLookTest {
    private val dir = File("src/main/java/com/wishlist/app")
    private fun read(f: String) = File(dir, f).readText()

    @Test fun theProfileSheetIsRowsInGroups() {
        val a = read("Account.kt")
        assertTrue(a.contains("SheetGroup(listOf(") && a.contains("tr(\"Gifts I reserved\")") && a.contains("YourNumbers(onLevels)"))
        assertFalse("what you saved is in your numbers, not twice", a.contains("Saved %s"))
        assertFalse("no tiles", a.contains("fun Tile("))
        assertTrue(read("old/Account.kt").contains("fun Tile("))
    }

    @Test fun settingsRowsHaveBareIcons() {
        val rows = read("Rows.kt")
        val value = rows.substring(rows.indexOf("fun ValueRow("))
        assertTrue(value.contains("if (look.design == \"quiet\") BareIcon(icon = icon)"))
    }

    @Test fun deleteIsARedRow() {
        val d = read("DeleteMe.kt")
        val section = d.substring(d.indexOf("fun DeleteMeSection("), d.indexOf("internal fun DeleteMeFlow("))
        assertTrue(section.contains("danger = true") && section.contains("SheetGroup("))
        assertFalse("no spinner while it looks", d.contains("CircularProgressIndicator"))
    }

    @Test fun theScreenTopEverywhere() {
        for (f in listOf("Profile.kt", "ProfileEdit.kt", "Settings.kt", "Themer.kt")) {
            val t = read(f)
            assertTrue(f, t.contains("ScreenTop(") && t.contains("BigTitle(") && !Regex("\\bTopAppBar\\(").containsMatchIn(t))
        }
        assertTrue(read("Profile.kt").contains("com.wishlist.app.old.ProfileMain("))
        assertTrue(read("ProfileEdit.kt").contains("com.wishlist.app.old.KeepSafePage("))
    }
}
