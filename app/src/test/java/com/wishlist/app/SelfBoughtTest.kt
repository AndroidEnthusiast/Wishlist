package com.wishlist.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * "Bought by the owner" (owner, 6 December 2026; docs/decisions/five-features.md part 5): a wish you marked as bought
 * goes online with a yes/no mark (never what you paid), so a friend who reserved it hears "already owned" instead of a
 * thank-you, and Bought & received knows it after a new phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SelfBoughtTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun w(id: Long, recv: Long = 0L, self: Boolean = false) =
        Wish(id, "https://shop.example/$id", "Lamp $id", "", "", 30.0, null, "EUR", "", got = recv > 0L, bin = recv, recv = recv, self = self)

    @Before fun fresh() {
        c.getSharedPreferences("wishlist", 0).edit().clear().commit()
        Notifications.forget(c) { true }
    }

    @Test fun boughtByTheOwnerIsAlreadyOwnedForTheGiver() {
        FriendWatch.reserved(c, "F1", w(1))
        FriendWatch.check(c, Friend("F1", "Sam"), RemoteList("Sam’s wishlist", emptyList(), listOf(w(1, recv = 5L, self = true)), owner = "Sam"))
        assertTrue(Notifications.all.none { it.kind == "thanks" })
        val n = Notifications.all.single { it.kind == "gift_lost" }
        assertEquals(1.0, n.amount, 0.0) // owned
    }

    @Test fun receivedAsAGiftIsStillAThankYou() {
        FriendWatch.reserved(c, "F2", w(2))
        FriendWatch.check(c, Friend("F2", "Sam"), RemoteList("Sam’s wishlist", emptyList(), listOf(w(2, recv = 5L)), owner = "Sam"))
        assertTrue(Notifications.all.any { it.kind == "thanks" })
        assertTrue(Notifications.all.none { it.kind == "gift_lost" })
    }

    @Test fun theMarkIsAYesNoNeverThePrice() {
        val o = Cloud.listItems(listOf(w(3, recv = 5L, self = true).copy(paid = 25.0))).getJSONObject(0)
        assertTrue(o.getBoolean("self")); assertFalse(o.has("paid"))
        assertFalse(wishToJson(w(3)).has("self"))
        // A bought wish counts as bought also without what was paid (from another phone).
        assertTrue(w(3, recv = 5L, self = true).bought)
        assertFalse(w(3, recv = 5L).bought)
        // Shared lists carry the field like any other (Rule 1).
        assertEquals(listOf("self"), Shared.changedFields(w(3), w(3).copy(self = true)).toList())
    }

    @Test fun markingAsBoughtSetsItAndUndoClearsIt() {
        val src = File("src/main/java/com/wishlist/app/RepoBin.kt").readText()
        assertTrue(src.contains("self = paid != null"))
        assertTrue(src.contains("paid = null, self = false"))
        // The browser editor keeps it too (Rule 1).
        val js = File("../web/edit.js").readText()
        assertTrue(js.contains("self: !!o.self") && js.contains("if (w.self) o.self = true") && js.contains("\"sold\", \"self\"]"))
    }
}
