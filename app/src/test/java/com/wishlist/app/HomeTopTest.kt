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
