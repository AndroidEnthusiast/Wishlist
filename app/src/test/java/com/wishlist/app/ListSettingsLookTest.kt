package com.wishlist.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A list's settings in Quiet (Stage D3, owner 5 December 2026): a calm form ("Calm form": the name and description as
 * fields, then grouped rows), who can see it as rows with a tick ("Rows with a tick"), and the occasion as one sheet
 * with two steps ("One sheet, two steps"). Gen Z chaos keeps the 2.312 screen (old/ListSettings.kt).
 */
class ListSettingsLookTest {
    private val dir = File("src/main/java/com/wishlist/app")
    private val settings = File(dir, "ListSettings.kt").readText()
    private val parts = File(dir, "ListSettingsParts.kt").readText()

    @Test fun calmFormWithGroupedRows() {
        assertFalse("no top bar of its own: ScreenTop", Regex("\\bTopAppBar\\(").containsMatchIn(settings))
        assertTrue(settings.contains("ScreenTop("))
        assertFalse("no old cards", settings.contains("ReadingCard(") || settings.contains("CoverSection("))
        for (p in listOf("SheetGroup(", "CoverRow(", "PrivacyRows(", "OccasionSheet(")) assertTrue(p, settings.contains(p))
    }

    @Test fun whoCanSeeItIsRowsWithATick() {
        assertTrue(parts.contains("WhoChoices(id, snack, sheet = true)"))
    }

    @Test fun occasionIsOneSheetWithTwoSteps() {
        val occ = parts.substring(parts.indexOf("fun OccasionSheet("))
        assertTrue("a pick sheet", occ.contains("PickSheet("))
        assertTrue("the occasions in one group with a tick", occ.contains("MenuRows {") && occ.contains("selected ="))
        assertTrue("then the day and the month, with ←", occ.contains("tr(\"Pick a day\")") && occ.contains("tr(\"Pick a month\")") && occ.contains("onBack ="))
        assertTrue("a month without the day can't be picked", occ.contains("length(true)"))
        assertTrue("Custom needs its name first", occ.contains("tr(\"Type the occasion’s name first.\")"))
    }

    @Test fun genZChaosKeepsItsOwnScreen() {
        val old = File(dir, "old/ListSettings.kt").readText()
        assertTrue(old.startsWith("package com.wishlist.app.old"))
        assertTrue("the 2.312 screen", old.contains("CoverSection(") && old.contains("TopAppBar("))
    }
}
