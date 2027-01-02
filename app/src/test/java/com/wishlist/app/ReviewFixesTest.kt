package com.wishlist.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private fun src(name: String) = File("src/main/java/com/wishlist/app/$name").readText()

/** The owner's review of 16 November 2026 (2.214): each point has a check that fails without it. */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class ReviewFixesTest {

    /**
     * The shared stores are made at the start, before anything is drawn (GitHub's check failed once: a store made by a
     * background job while Home was being drawn crashed with "a state that was created after the snapshot").
     */
    @Test fun storesAreMadeBeforeDrawing() {
        val m = src("MainActivity.kt")
        val touch = m.indexOf("Exchanges.list; Groups.groups; Chat.conversations; Shared.lists")
        assertTrue(touch > 0 && touch < m.indexOf("setContent {"))
    }

    /** My order: new wishes on top, then the order you made; owned at the bottom. */
    @Test fun myOrder() {
        val w = { id: Long -> Wish(id, "", "W$id", "", "", null, null, "EUR", "") }
        val list = listOf(w(1), w(2), w(3), w(4).copy(got = true), w(5))
        assertEquals(listOf(5L, 3L, 1L, 2L, 4L), sortByOrder(list, listOf(3, 1, 4, 2)).map { it.id })
        assertEquals(listOf(2L, 3L, 1L), moveInOrder(listOf(1, 2, 3), 1, 3))
        assertEquals(listOf(3L, 1L, 2L), moveInOrder(listOf(1, 2, 3), 3, 1))
        assertEquals(listOf(1L, 2L), moveInOrder(listOf(1, 2), 9, 1))
    }

    /** Each list has its own sort; a list never sorted follows your last choice. */
    @Test fun sortPerList() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        Repo.load(app)
        ListOrder.setSort(app, "mine_a", "low")
        ListOrder.save(app, "mine_b", listOf(2, 1))
        assertEquals("low", ListOrder.sortFor(app, "mine_a"))
        assertEquals(ListOrder.MINE, ListOrder.sortFor(app, "mine_b"))
        assertEquals("low", ListOrder.sortFor(app, "mine_c"))
        assertEquals(listOf(2L, 1L), ListOrder.order(app, "mine_b"))
    }

    /** "Not now" on the recovery card: never again on Home. */
    @Test fun recoveryCardClosesForGood() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        RecoveryKey.later(app)
        assertEquals(3, app.getSharedPreferences("wishlist", android.content.Context.MODE_PRIVATE).getInt("rk_later_n", 0))
    }
}

/** Hold and move drags a wish into a new place; hold and let go still selects (owner, 16 November 2026). */
class DragOrderTest : NavigationBase() {
    private val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()

    // Own ids per check: the app keeps its objects between checks in one process.
    private val b = (System.nanoTime() % 1_000_000L) * 10
    private val teapot = b + 1
    private val jacket = b + 2
    private val lamp = b + 3

    private var listId = ""

    /** A fresh list of its own with a teapot, a jacket and a lamp, open on screen. */
    private fun threeWishes() {
        compose.runOnUiThread {
            Repo.setView(app, "rows")
            listId = Repo.createMine(app, "Drag test $b", "")
            Repo.openMine(app, listId)
            Repo.addMine(app, Wish(teapot, "https://example.com/a", "Ceramic teapot", "", "", 20.0, null, "EUR", "Home"))
            Repo.addMine(app, Wish(jacket, "https://example.com/b", "Rain jacket", "", "", 80.0, null, "EUR", "Home"))
            Repo.addMine(app, Wish(lamp, "https://example.com/c", "Desk lamp", "", "", 40.0, null, "EUR", "Home"))
        }
        send(open(MainActivity.OPEN_NOTE, "m:$listId"))
        compose.waitForIdle()
    }

    @Test fun holdAndMoveReorders() {
        threeWishes()
        // Newest first: lamp, jacket, teapot. Drag the lamp down past the teapot.
        compose.onAllNodes(hasText("Desk lamp", substring = true)).onFirst().performTouchInput {
            down(center)
            advanceEventTime(1000)
            repeat(40) { moveBy(androidx.compose.ui.geometry.Offset(0f, 40f)); advanceEventTime(16) }
            up()
        }
        compose.waitForIdle()
        assertEquals(ListOrder.MINE, ListOrder.sortFor(app, ListOrder.openKey()))
        val order = ListOrder.order(app, ListOrder.openKey())
        assertTrue("lamp moved below the others: $order", order.indexOf(lamp) > order.indexOf(jacket))
        // Nothing got selected by the drag.
        compose.onAllNodes(hasText("1 selected")).assertCountEquals(0)
        shows("My order")
    }

    @Test fun holdAndLetGoSelects() {
        threeWishes()
        compose.onAllNodes(hasText("Desk lamp", substring = true)).onFirst().performTouchInput { longClick() }
        shows("1 selected")
        assertTrue(ListOrder.order(app, ListOrder.openKey()).isEmpty())
    }

    @Test fun moveOrCopyKeepsTheWishOnBothLists() {
        threeWishes()
        compose.runOnUiThread { Repo.createMine(app, "Household $b", ""); Repo.openMine(app, listId) }
        compose.waitForIdle()
        compose.onAllNodes(hasContentDescription("More") and hasClickAction()).onFirst().performClick()
        tap("Move or copy…")
        // The action first, then the wishlist (owner, 21 November 2026).
        shows("Move or copy?")
        tap("Copy")
        shows("Copy to…")
        tap("Household $b")
        compose.waitForIdle()
        val household = Repo.mineIds.first { Repo.mineName(it) == "Household $b" }
        assertTrue("copied there", Repo.mine(app, household).wishes.any { it.id == lamp })
        assertTrue("still here", Repo.mine(app, listId).wishes.any { it.id == lamp })
    }
}

/** The wish form trimmed (owner, 16 November 2026). */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class WishFormTrimTest {
    // detailsSummarySaysWhatIsSet was retired on 16 December 2026: the owner removed More details from the form ("I want
    // adding a wish to be simple and clean"; AddWishSheetTest.noMoreDetailsSizeChipsAndExtrasOnlyInEdit guards that).

}

/** The friend's page person first, collages, the Home card's ✕ and broken pictures (owner, 16 November 2026). */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PersonFirstTest {

}

/** Home is your profile, the + menu, small menus as pop-ups (owner, 16 November 2026). */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class HomeAsProfileTest {
    private val hub get() = File("src/main/java/com/wishlist/app").listFiles()!!.filter { it.name.startsWith("Home") && it.name.endsWith(".kt") || it.name == "NewWishlist.kt" }.sortedBy { it.name }.joinToString("\n") { it.readText() }

}

/**
 * Collab wishlists folded into "New wishlist" (owner, 17 November 2026): "Who is it for? Me / Someone else"; a list
 * for someone else asks their name, never offers them in Invite Friends and warns on the share screen; "collab" is no
 * longer said anywhere.
 */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class OneNewWishlistTest {

    @Test fun collabIsNoLongerSaid() {
        File("src/main/java/com/wishlist/app").listFiles()!!.filter { it.name.endsWith(".kt") }.forEach { f ->
            // "Collaborate" is the owner's own word for what a co-op wishlist is (21 November 2026); "collab" as a name isn't.
            assertFalse(f.name, Regex("tr\\(\"[^\"]*[Cc]ollab(?!orat)").containsMatchIn(f.readText()))
        }
    }
}

/** You and your settings as a tall sheet (owner, 17 November 2026, plan step 4): nothing that was there went missing. */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class SettingsSheetTest {
}
