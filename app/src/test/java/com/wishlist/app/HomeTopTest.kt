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
 * Home (design reset part 4, owner 4 December 2026, and "a softer app", 23 December 2026; docs/decisions/
 * design-reset.md): straight to the tabs and your lists; your numbers and level are behind your photo (a tap opens the
 * levels page); tabs as words with a gliding underline; one notice at a time under the lists (the recovery key only
 * when there is something to lose, then Secret Santa); the pages of all your wishes and lists are gone.
 */
class HomeTopTest : NavigationBase() {
    private fun w(id: Long, p: Double?) = Wish(id, "https://shop.example/$id", "Wish $id", "", "", p, null, "EUR", "")

    @Test fun yourNumbersBehindYourPhoto() {
        assertEquals(listOf("0" to "wishes"), yourNumbers(emptyList(), null))
        assertEquals(listOf("1" to "wish"), yourNumbers(listOf(w(1, null)), null))
        assertEquals("never €0.00", listOf("2" to "wishes"), yourNumbers(listOf(w(1, null), w(2, null)), null))
        assertEquals(listOf("2" to "wishes", "€52.50" to "total", "€65.00" to "saved"), yourNumbers(listOf(w(1, 40.0), w(2, 12.5)), "€65.00"))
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

    @Test fun homeStartsWithYourListsAndTheNumbersOpenTheLevels() {
        tabOn("Home")
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread { Repo.addMine(ctx, w(71, 40.0)) }
        compose.waitForIdle()
        assertEquals("no numbers on Home", 0, compose.onAllNodes(hasText("€40.00", substring = true)).fetchSemanticsNodes().size)
        tap("Profile and settings")
        compose.waitForIdle()
        val total = homeTotal(homeWishes(Repo.allMine(ctx)))
        compose.onAllNodes(androidx.compose.ui.test.hasAnyDescendant(hasText(total)) and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        shows(levelHeadline(ValueLevels.ofSaved(Repo.myBin)))
    }

    /** An empty list: a quiet + and "Add your first wish", instead of a blue button and "0 wishes". */
    @Test fun anEmptyListInvites() {
        tabOn("Home")
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        assertTrue(homeWishes(Repo.allMine(ctx)).isEmpty())
        shows("Add your first wish")
        assertEquals(0, compose.onAllNodes(hasText("0 wishes")).fetchSemanticsNodes().size)
        compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("Add a wish to ", substring = true) and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        shows("Add a wish")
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
        assertTrue("your numbers are behind your photo", File(dir, "Account.kt").readText().contains("YourNumbers(onLevels)"))
        assertFalse("the tabs' words never shrink", File(dir, "HomeTop.kt").readText().contains("FitText("))
    }
}
