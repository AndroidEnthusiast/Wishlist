package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Stage D2, the guard check (owner, 4 December 2026: "Every screen must match the design reset. No patchwork app.";
 * docs/ROADMAP.md, docs/decisions/design-reset.md point 5). It fails when a screen uses an old part: its own top bar
 * instead of [ScreenTop], the old segmented tabs instead of [UnderlineTabs], a big banner card instead of
 * [OneLineNotice], circled icons, or a spinner instead of the grey shapes (`Waiting.kt`).
 *
 * The screens still old today are listed below with how many old parts they use, as known exceptions (docs/SCREENS.md).
 * **The list only shrinks:** when a screen moves onto the shared parts (D3), lower or remove its number; never add a
 * file or raise a number. The package `old/` is Gen Z chaos, the 2.312 app on purpose (owner), and isn't checked.
 */
class OldPartsGuardTest {
    private val dir = File("src/main/java/com/wishlist/app")
    /** Where the parts themselves are made, not used. */
    private val makers = setOf("StyledBars.kt", "ThemedControls.kt", "ScreenTop.kt")

    private fun uses(part: String): Map<String, Int> = dir.listFiles()!!
        .filter { it.isFile && it.name.endsWith(".kt") && it.name !in makers }
        .associate { it.name to Regex("\\b" + Regex.escape(part) + "\\(").findAll(it.readText()).count() }
        .filterValues { it > 0 }

    /**
     * A top bar of its own. Home (the wordmark), a list and a friend's list ("2 selected") and a friend's page (the
     * person) keep a one-line bar on purpose (docs/STYLE.md "Screen titles"); the others are old screens.
     */
    private val ownTopBars = mapOf(
        "Home.kt" to 1, "ListScreen.kt" to 1, "Friend.kt" to 1, "FriendPage.kt" to 2,
        "BinUi.kt" to 1, "ChatScreen.kt" to 1, "ExchangeScreen.kt" to 1, "ExchangesList.kt" to 1, "FriendsTab.kt" to 1,
        "GroupScreen.kt" to 1, "LevelsScreen.kt" to 1, "ListSettings.kt" to 1, "MessagesList.kt" to 1,
        "NotificationsScreen.kt" to 1, "Prices.kt" to 1, "Profile.kt" to 1, "ProfileEdit.kt" to 1, "Reminders.kt" to 1,
        "Reserved.kt" to 1, "Settings.kt" to 2, "ShopsScreen.kt" to 1, "Themer.kt" to 1
    )

    /** Spinners: pages waiting (old) and small ones in busy buttons and pop-ups (still old, SCREENS.md "Movement"). */
    private val spinners = mapOf(
        "BinUi.kt" to 1, "ChatBubbles.kt" to 1, "ChatParts.kt" to 1, "ChatPeople.kt" to 1, "ChatScreen.kt" to 1,
        "DeleteMe.kt" to 1, "ExchangeNew.kt" to 1, "ExchangeRows.kt" to 2, "ExchangeSettings.kt" to 1,
        "ExchangesList.kt" to 1, "FriendsRows.kt" to 1, "GiftInviteViews.kt" to 2, "GroupJoin.kt" to 2,
        "GroupListPick.kt" to 1, "GroupSettings.kt" to 1, "ImportUi.kt" to 1, "InvitePeople.kt" to 1,
        "MessagesList.kt" to 1, "Move.kt" to 1, "PickSheet.kt" to 1, "Profile.kt" to 1, "Reserved.kt" to 1,
        "SharedManage.kt" to 1, "ShotsFlow.kt" to 1,
        // A web page loading inside My shops: the thin line under its bar, as a browser has.
        "ShopBrowser.kt" to 1
    )

    private val segmentedTabs = mapOf("Reminders.kt" to 1)

    /** The highest totals ever allowed (2.324). Never raise them: the exceptions only shrink. */
    private val ceilings = mapOf("TopAppBar" to 24, "spinners" to 28, "SegmentedTabs" to 1)

    private fun guard(what: String, now: Map<String, Int>, known: Map<String, Int>, instead: String) {
        for ((f, n) in now) {
            val allowed = known[f] ?: 0
            assertFalse("$f uses $n × $what, allowed $allowed: use $instead (docs/STYLE.md \"Shared parts\")", n > allowed)
        }
        for ((f, n) in known) {
            val left = now[f] ?: 0
            assertFalse(
                "$f now uses $left × $what (was $n): lower its number in OldPartsGuardTest, so it can't come back",
                left < n
            )
        }
    }

    @Test fun noScreenGetsItsOwnTopBar() {
        guard("TopAppBar", uses("TopAppBar"), ownTopBars, "ScreenTop")
        assertTrue(ownTopBars.values.sum() <= ceilings.getValue("TopAppBar"))
    }

    @Test fun noOldTabs() {
        guard("SegmentedTabs", uses("SegmentedTabs"), segmentedTabs, "UnderlineTabs")
        assertTrue(segmentedTabs.values.sum() <= ceilings.getValue("SegmentedTabs"))
    }

    @Test fun greyShapesNotSpinners() {
        val now = uses("CircularProgressIndicator") + uses("LinearProgressIndicator")
        guard("a spinner", now, spinners, "WaitingCards / WaitingRows (grey shapes)")
        assertTrue(spinners.values.sum() <= ceilings.getValue("spinners"))
    }

    @Test fun noBigBannerCards() {
        // Home's banners (the recovery key card, the Secret Santa card) became one-line notices in 2.316; they live on
        // only in Gen Z chaos (old/).
        for (banner in listOf("RecoveryCard", "SeasonCard", "ChaosSeasonCard")) assertEquals(banner, emptyMap<String, Int>(), uses(banner))
    }

    @Test fun noCircledIcons() {
        // The bar's icons are bare since the design reset's part 3: our IconButton draws no circle, and no screen
        // uses Material's filled or outlined icon buttons.
        val bars = File(dir, "StyledBars.kt").readText()
        val body = bars.substring(bars.indexOf("fun IconButton("), bars.indexOf("fun ListTitle("))
        assertFalse("IconButton draws no circle", body.contains("background(") || body.contains("CircleShape") || body.contains("border("))
        for (p in listOf("FilledIconButton", "FilledTonalIconButton", "OutlinedIconButton")) assertEquals(p, emptyMap<String, Int>(), uses(p))
    }

    @Test fun everyExceptionIsAScreenInTheList() {
        val screens = File("../docs/SCREENS.md").readText()
        for (f in ownTopBars.keys + spinners.keys + segmentedTabs.keys) assertTrue("$f is in docs/SCREENS.md", screens.contains("`$f`"))
    }
}
