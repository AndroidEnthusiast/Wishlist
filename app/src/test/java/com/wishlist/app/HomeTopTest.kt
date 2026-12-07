package com.wishlist.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * Home (design reset part 4, owner 4 December 2026; docs/decisions/design-reset.md): one grey line "8 wishes · €…"
 * with the level's tag (a tap opens the levels page) instead of your photo, name and three numbers; tabs as words with
 * a gliding underline; one notice at a time under the lists (the recovery key only when there is something to lose,
 * then Secret Santa); the pages of all your wishes and lists are gone; "Saved" moved to the Bought & received tile.
 */
class HomeTopTest : NavigationBase() {
    private fun w(id: Long, p: Double?) = Wish(id, "https://shop.example/$id", "Wish $id", "", "", p, null, "EUR", "")

    @Test fun theGreyLine() {
        assertEquals("No wishes yet", homeLine(emptyList()))
        assertEquals("1 wish", homeLine(listOf(w(1, null))))
        assertEquals("never €0.00", "2 wishes", homeLine(listOf(w(1, null), w(2, null))))
        assertEquals("2 wishes · €52.50", homeLine(listOf(w(1, 40.0), w(2, 12.5))))
        // What you saved at the end, once above 0 (owner, 6 December 2026).
        assertEquals("2 wishes · €52.50 · saved €65.00", homeLine(listOf(w(1, 40.0), w(2, 12.5)), "€65.00"))
        assertEquals("1 wish · saved €5.00", homeLine(listOf(w(1, null)), "€5.00"))
    }

    @Test fun oneNoticeAtATime() {
        assertEquals("safety", homeNotice(safety = true, santa = true))
        assertEquals("santa", homeNotice(safety = false, santa = true))
        assertNull(homeNotice(safety = false, santa = false))
        assertTrue(santaSeason(LocalDate.of(2026, 11, 1)) && santaSeason(LocalDate.of(2026, 12, 20)))
        assertFalse(santaSeason(LocalDate.of(2026, 12, 21)) || santaSeason(LocalDate.of(2026, 10, 31)))
        // Only when there is something to lose: 5 wishes, or a Co-op list.
        assertFalse(RecoveryKey.worthIt(4, coop = false))
        assertTrue(RecoveryKey.worthIt(5, coop = false) && RecoveryKey.worthIt(0, coop = true))
    }

    @Test fun homeHasTheLineAndItOpensTheLevels() {
        tabOn("Home")
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val all = homeWishes(Repo.allMine(ctx))
        val line = homeLine(all)
        shows(line)
        assertEquals("no numbers block", 0, compose.onAllNodes(hasText("Total value")).fetchSemanticsNodes().size)
        compose.onAllNodes(hasText(line) and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        shows(levelHeadline(ValueLevels.ofSaved(Repo.myBin)))
    }

    @Test fun whatWentAndWhatMoved() {
        val dir = File("src/main/java/com/wishlist/app")
        assertFalse("All your wishes went", File(dir, "OverviewScreen.kt").exists())
        // Only Gen Z chaos (the 2.312 app, Chaos.kt) still opens them, from its own old screens.
        assertFalse(dir.listFiles()!!.filter { it.isFile }.any { f -> f.readLines().any { l -> (l.contains("homePage = \"wishes\"") || l.contains("homePage = \"lists\"")) && !l.contains("chaosApp") } })
        val home = File(dir, "Home.kt").readText()
        assertFalse("no divider, no big you", home.contains("HorizontalDivider(") || home.contains("HomeHero("))
        assertTrue("the safety card is a notice under the lists", home.contains("HomeNotices(") && !home.contains("RecoveryCard()"))
        assertTrue("tabs as words", home.contains("UnderlineTabs(") && !home.contains("SegmentedTabs("))
        assertTrue("Saved is on the Bought & received tile", File(dir, "Account.kt").readText().contains("savedTotal(Repo.myBin)"))
        assertFalse("the tabs' words never shrink", File(dir, "HomeTop.kt").readText().contains("FitText("))
    }
}
