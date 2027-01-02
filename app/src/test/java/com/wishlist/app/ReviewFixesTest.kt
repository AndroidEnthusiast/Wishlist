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

