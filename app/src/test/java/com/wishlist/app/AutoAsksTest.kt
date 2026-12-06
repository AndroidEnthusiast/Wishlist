package com.wishlist.app

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/**
 * Reservations run out (2.335, owner 30 November and 6 December 2026; docs/decisions/five-features.md part 4), the
 * app's side: the question after 30 days and its reminder, many at once as one notification that opens Gifts I
 * reserved, the three answers, the grey "Bought" line, and telling the server this app can answer. The server's rules
 * are tests/sql/auto_asks_test.sql.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AutoAsksTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val nm get() = c.getSystemService(NotificationManager::class.java)
    private val dir = File("src/main/java/com/wishlist/app")
    private fun news(ask: Long, title: String) = JSONObject().put("ask", ask).put("item", ask + 100).put("title", title)
        .put("list", "Birthday").put("owner", "Sam").put("gift", false).put("auto", true)

    @Before fun fresh() {
        c.getSharedPreferences("wishlist", Context.MODE_PRIVATE).edit().clear().commit()
        shadowOf(c).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        Notifications.forget(c) { true }
        nm.cancelAll()
    }

    @After fun noServer() { Cloud.pretendServer = null }

    @Test fun theQuestionReadsAsTheOwnerChose() {
        Asks.told(c, "ask_auto", "CODE1", news(1, "AirPods"))
        val n = nm.activeNotifications.single { it.notification.extras.getString("android.title") == "Still buying “AirPods”?" }.notification
        assertEquals("You reserved it on Sam’s wishlist a month ago. Answer within 7 days, or it becomes free for others.",
            n.extras.getCharSequence("android.text").toString())
        // A tap opens Gifts I reserved, where the question waits with its three answers.
        assertEquals("v:", shadowOf(n.contentIntent).savedIntent.getStringExtra(MainActivity.OPEN_NOTE))
        val line = Notifications.all.single { it.kind == "ask_auto" }
        assertEquals("v:", line.listKey)
        assertEquals("Still buying it? You reserved it a month ago (Sam’s wishlist). Tap to answer.", noteLine(line))
    }

    @Test fun manyAtOnceAreOneNotification() {
        Asks.told(c, "ask_auto", "CODE1", news(1, "AirPods"))
        Asks.told(c, "ask_auto", "CODE1", news(2, "Socks"))
        Asks.told(c, "ask_auto", "CODE2", news(3, "Lamp"))
        val mine = nm.activeNotifications.filter { it.notification.extras.getString("android.title").orEmpty().startsWith("Still buying") }
        assertEquals(1, mine.size)
        assertEquals("Still buying 3 gifts?", mine[0].notification.extras.getString("android.title"))
        assertEquals("v:", shadowOf(mine[0].notification.contentIntent).savedIntent.getStringExtra(MainActivity.OPEN_NOTE))
    }

    @Test fun theReminderAndTheEnd() {
        Asks.told(c, "ask_remind", "CODE1", news(1, "AirPods"))
        assertTrue(nm.activeNotifications.any { it.notification.extras.getString("android.title") == "2 days left: still buying “AirPods”?" })
        Asks.told(c, "ask_ended", "CODE1", news(1, "AirPods"))
        assertTrue(nm.activeNotifications.any {
            it.notification.extras.getCharSequence("android.text").toString().startsWith("There was no answer within 7 days")
        })
    }

    @Test fun theThreeAnswers() = runBlocking {
        var said = ""
        Cloud.pretendServer = { fn, body -> if (fn == "wl_ask_reply") { said = body.getString("p_answer"); "true" } else "[]" }
        val a = AskItem(5, "CODE1", 7, "Lamp", "Birthday", "Sam", false, 0L, auto = true)
        FriendWatch.reserved(c, "CODE1", Wish(7, "", "Lamp", "", "", null, null, "", ""))
        assertTrue(Asks.reply(c, a, "yes")); assertEquals("yes", said)
        assertEquals("Thanks! We’ll ask again in a month.", Asks.replied("yes"))
        assertFalse(7L in Asks.bought(c, "CODE1"))
        // I bought it: remembered here, the grey line on Gifts I reserved.
        assertTrue(Asks.reply(c, a, "bought")); assertEquals("bought", said)
        assertTrue(7L in Asks.bought(c, "CODE1"))
        assertTrue(ReservedGifts.remembered(c).single().items.single().bought)
        assertEquals("Got it. We won’t ask about it again.", Asks.replied("bought"))
        // Unreserve: gone from this phone's reservations too (no news about it later), and no longer "Bought".
        assertTrue(Asks.reply(c, a, "free")); assertEquals("free", said)
        assertTrue(FriendWatch.all(c)["CODE1"].isNullOrEmpty())
        assertFalse(7L in Asks.bought(c, "CODE1"))
        // Already answered elsewhere: says so.
        Cloud.pretendServer = { _, _ -> "false" }
        assertFalse(Asks.reply(c, a, "yes"))
    }

    @Test fun reservingAgainIsNotBoughtYet() {
        Asks.setBought(c, "CODE1", 7)
        FriendWatch.reserved(c, "CODE1", Wish(7, "", "Lamp", "", "", null, null, "", ""))
        assertFalse(7L in Asks.bought(c, "CODE1"))
    }

    @Test fun theQuestionsComeFromTheServer() = runBlocking {
        Cloud.pretendServer = { fn, _ ->
            if (fn == "wl_ask_mine") """[{"ask":5,"code":"CODE1","item":7,"title":"Lamp","list":"B","owner":"Sam","gift":false,"auto":true,"until":"2026-12-13T10:00:00Z"},
                {"ask":6,"code":"CODE1","item":8,"title":"Cup","list":"B","owner":"Sam","gift":false,"until":"2026-12-08T10:00:00Z"}]""" else "[]"
        }
        val w = Asks.refresh()
        assertTrue(w[0].auto); assertFalse(w[1].auto)
    }

    @Test fun wiredInEverywhere() {
        // The app says it can answer (only with a profile, so the question reaches it with a push).
        assertTrue(File(dir, "GiftInvites.kt").readText().contains("Asks.autoOn()"))
        // Three answers on the question, in both styles (the same block).
        val block = File(dir, "AskBlock.kt").readText()
        assertTrue(block.contains("tr(\"Still buying\")") && block.contains("tr(\"I bought it\")") && block.contains("tr(\"Unreserve\")"))
        // The grey Bought line in both styles; the lines on both Notifications pages.
        for (f in listOf("Reserved.kt", "old/Reserved.kt")) assertTrue(f, File(dir, f).readText().contains("tr(\"Bought\")"))
        for (f in listOf("NotificationsScreen.kt", "old/NotificationsScreen.kt")) assertTrue(f, File(dir, f).readText().contains("\"ask_auto\", \"ask_remind\" -> Asks.noteLine"))
        // The server: version 3 of supabase-together.sql, with the answers and the timer.
        val sql = File("../supabase-together.sql").readText()
        assertTrue(sql.contains("wl_ask_reply") && sql.contains("wl_ask_auto_on") && sql.contains("'supabase-together.sql', 3"))
    }
}
