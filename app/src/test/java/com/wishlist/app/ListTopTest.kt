package com.wishlist.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A list's top (design reset part 3, owner 4 December 2026; docs/decisions/design-reset.md): the big name with one grey
 * line "2 wishes · €…" (a tap opens Price changes), the bar's Search, Share and ⋮ (List settings, Select wishes, Price
 * changes), search in the bar, and the settings cuts (no Display page, prices every 6 hours, no circles in top bars).
 */
class ListTopTest : NavigationBase() {
    private val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun w(id: Long, t: String, p: Double?) = Wish(id, "https://shop.example/$id", t, "", "", p, null, "EUR", "")

    private fun openOwnList() {
        compose.runOnUiThread {
            Repo.setLook(app, "quiet", "light", Repo.palette); Repo.setView(app, "grid"); MoreTip.finish(app)
            listOf(w(9501, "Garden chair", 40.0), w(9502, "Seed box", 12.5))
                .forEach { x -> if (Repo.myWishes.none { it.id == x.id }) Repo.addMine(app, x) else Repo.replaceMine(app, x) }
        }
        send(open(MainActivity.OPEN_NOTE, "m:" + Repo.mineIds.first()))
        compose.waitForIdle()
    }

    private fun count(m: androidx.compose.ui.test.SemanticsMatcher) = compose.onAllNodes(m).fetchSemanticsNodes().size

    @Test fun theGreyLine() {
        assertEquals("No wishes yet", listLine(emptyList()))
        assertEquals("1 wish", listLine(listOf(w(1, "a", null))))
        assertEquals("never €0.00", "2 wishes", listLine(listOf(w(1, "a", null), w(2, "b", null))))
        assertEquals("2 wishes · €52.50", listLine(listOf(w(1, "a", 40.0), w(2, "b", 12.5))))
        assertEquals("the bin doesn't count", "1 wish · €40.00", listLine(listOf(w(1, "a", 40.0), w(2, "b", 12.5).copy(bin = 5L))))
    }

    @Test fun theLineReplacesTheCardAndOpensPriceChanges() {
        openOwnList()
        val line = listLine(Repo.wishes)
        shows(line)
        assertEquals("no summary card", 0, count(hasText("Total value")))
        compose.onAllNodes(hasText(line) and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        shows("Price changes")
    }

    @Test fun theMoreMenuAndSelectWishes() {
        openOwnList()
        assertEquals("settings moved into ⋮", 0, count(hasContentDescription("Wishlist settings")))
        tap("More options")
        shows("List settings"); shows("Price changes")
        tap("Select wishes")
        shows("Select wishes")
        assertEquals("nothing ticked: no Move or Delete yet", 0, count(hasText("Move or copy…")))
        tap("Garden chair")
        shows("1 selected")
        tap("Garden chair")
        shows("Select wishes")
        phoneBack()
        compose.waitForIdle()
        assertEquals(0, count(hasText("Select wishes")))
    }

    @Test fun searchIsInTheBar() {
        openOwnList()
        tap("Search this list")
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("zzz")
        compose.waitForIdle()
        shows("Nothing on this list matches “zzz”.")
        tap("Close search")
        shows("Garden chair")
    }

    @Test fun theSettingsCuts() {
        assertEquals(6, Repo.intervalHours)
        assertTrue(Show.FIXED.containsAll(listOf("show_summary", "home_summary", "home_swipe", ValueLevels.SHOW)))
        val settings = java.io.File("src/main/java/com/wishlist/app/Settings.kt").readText()
        assertFalse("App settings › Display went", settings.contains("label = tr(\"Display\")"))
        assertFalse(java.io.File("src/main/java/com/wishlist/app/SettingsPages.kt").readText().contains("tr(\"Check prices\")"))
        assertFalse("no circles in top bars", java.io.File("src/main/java/com/wishlist/app/StyledBars.kt").readText().contains("Modifier.size(40.dp).clip(CircleShape)"))
    }
}
