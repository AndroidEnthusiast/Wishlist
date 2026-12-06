package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Price drop for givers (owner, 30 November and 6 December 2026; docs/decisions/five-features.md part 3): the same drops
 * as own lists, only for gifts still reserved by this phone, from the friend's list (no shop asked), the switch off by
 * default, the tip once, and the red line on Gifts I reserved in both styles.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GiverDropsTest {
    private val c get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private val dir = File("src/main/java/com/wishlist/app")

    /** A gift on a friend's list: [old] is its starting price (set by a price check), null when typed in by hand. */
    private fun w(id: Long, price: Double?, old: Double? = null, sold: Long = 0L, got: Boolean = false, bin: Long = 0L) =
        Wish(id, "https://shop.example/$id", "Lamp $id", "", "", price, old, "EUR", "", got = got, bin = bin, sold = sold)

    private fun seen(vararg p: Pair<Long, Double>) = p.associate { (id, v) -> id to GiverDrops.Seen(v, 40.0, "EUR") }

    @Before fun start() {
        c.getSharedPreferences("wishlist", 0).edit().clear().commit()
        Show.set(c, "nt_giver", false)
        Notifications.forget(c) { true }
    }

    @Test fun aCheckedDropBelowTheStartIsTold() {
        val (alerts, next) = GiverDrops.drops(seen(1L to 35.0), setOf(1L), listOf(w(1, 30.0, 40.0)))
        assertEquals(listOf(1L to 40.0), alerts.map { it.first.id to it.second })
        assertEquals(30.0, next[1L]!!.price, 0.001)
    }

    @Test fun noFalseAlarms() {
        // Seen for the first time (just reserved): nothing.
        assertTrue(GiverDrops.drops(emptyMap(), setOf(1L), listOf(w(1, 30.0, 40.0))).first.isEmpty())
        // A price typed in by hand (no starting price): nothing.
        assertTrue(GiverDrops.drops(seen(1L to 35.0), setOf(1L), listOf(w(1, 30.0, null))).first.isEmpty())
        // A rise, or the same price: nothing.
        assertTrue(GiverDrops.drops(seen(1L to 30.0), setOf(1L), listOf(w(1, 32.0, 40.0))).first.isEmpty())
        assertTrue(GiverDrops.drops(seen(1L to 30.0), setOf(1L), listOf(w(1, 30.0, 40.0))).first.isEmpty())
        // Sold out (as for every list, 2.333): nothing.
        assertTrue(GiverDrops.drops(seen(1L to 35.0), setOf(1L), listOf(w(1, 30.0, 40.0, sold = 5L))).first.isEmpty())
    }

    @Test fun onlyWhileReservedByYou() {
        // Not reserved by this phone, owned by the friend, or in the bin: nothing, and nothing is remembered.
        for (g in listOf(w(1, 30.0, 40.0, got = true), w(1, 30.0, 40.0, bin = 5L))) {
            val (alerts, next) = GiverDrops.drops(seen(1L to 35.0), setOf(1L), listOf(g))
            assertTrue(alerts.isEmpty()); assertTrue(next.isEmpty())
        }
        assertTrue(GiverDrops.drops(seen(1L to 35.0), emptySet(), listOf(w(1, 30.0, 40.0))).first.isEmpty())
    }

    @Test fun theRedLineOnlyBelowTheStart() {
        assertEquals("Now €30.00, was €40.00", GiverDrops.line(GiverDrops.Seen(30.0, 40.0, "EUR")))
        assertNull(GiverDrops.line(GiverDrops.Seen(40.0, 40.0, "EUR")))
        assertNull(GiverDrops.line(GiverDrops.Seen(30.0, null, "EUR")))
        assertEquals("Now €30.00, was €40.00", GiverDrops.line(w(1, 30.0, 40.0)))
    }

    @Test fun theSwitchIsOffByDefaultAndStillTheLineShows() {
        c.getSharedPreferences("wishlist", 0).edit().remove("nt_giver").commit()
        assertFalse(Show.on(c, "nt_giver"))
        GiverDrops.check(c, "abc", "Sam’s wishlist", setOf(1L), listOf(w(1, 35.0, 40.0)))
        GiverDrops.check(c, "abc", "Sam’s wishlist", setOf(1L), listOf(w(1, 30.0, 40.0)))
        assertTrue(Notifications.all.none { it.kind == "giver_drop" })
        assertEquals("Now €30.00, was €40.00", GiverDrops.lines(c, "abc")[1L])
    }

    @Test fun withTheSwitchOnTheDropIsOnTheNotificationsPage() {
        Show.set(c, "nt_giver", true)
        GiverDrops.check(c, "abc", "Sam’s wishlist", setOf(1L), listOf(w(1, 35.0, 40.0)))
        GiverDrops.check(c, "abc", "Sam’s wishlist", setOf(1L), listOf(w(1, 30.0, 40.0)))
        val n = Notifications.all.single { it.kind == "giver_drop" }
        assertEquals("c:abc", n.listKey)
        assertEquals(1L, n.wishId)
        assertTrue(n.pct < 0)
        assertEquals("A gift you reserved, now €30.00", noteLine(n))
        // Told once: the same price again tells nothing new.
        Notifications.forget(c) { true }
        GiverDrops.check(c, "abc", "Sam’s wishlist", setOf(1L), listOf(w(1, 30.0, 40.0)))
        assertTrue(Notifications.all.none { it.kind == "giver_drop" })
        // A removed list forgets what it saw.
        FriendWatch.forget(c, "abc")
        assertTrue(GiverDrops.lines(c, "abc").isEmpty())
    }

    @Test fun theTipShowsOnceAndNotWhenItIsOn() {
        assertTrue(GiverDrops.tipDue(c))
        assertFalse(GiverDrops.tipDue(c))
        c.getSharedPreferences("wishlist", 0).edit().remove("giver_tip").commit()
        Show.set(c, "nt_giver", true)
        assertFalse(GiverDrops.tipDue(c))
    }

    @Test fun wiredInEverywhere() {
        // FriendWatch looks at every friend's, group member's and giftee's list it reserved on.
        assertTrue(File(dir, "FriendWatch.kt").readText().contains("GiverDrops.check("))
        // The switch in both styles, the tip after reserving, the line on Gifts I reserved in both styles.
        for (f in listOf("SettingsPages.kt", "old/SettingsPages.kt")) assertTrue(f, File(dir, f).readText().contains("\"nt_giver\""))
        assertTrue(File(dir, "FriendListModel.kt").readText().contains("tip()"))
        for (f in listOf("Reserved.kt", "old/Reserved.kt")) assertTrue(f, File(dir, f).readText().contains(".drop?.let"))
        // A tap opens the friend's list on the gift (both styles' Notifications page, and the push).
        for (f in listOf("NotificationsScreen.kt", "old/NotificationsScreen.kt", "MainActivity.kt"))
            assertTrue(f, File(dir, f).readText().contains("\"giver_drop\""))
        // Gen Z chaos's Notifications page says "Back in stock" too (missing in 2.333).
        assertTrue(File(dir, "old/NotificationsScreen.kt").readText().contains("\"stock\", \"giver_drop\" -> noteLine(n)"))
    }
}
