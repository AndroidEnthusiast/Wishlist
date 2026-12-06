package com.wishlist.app

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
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
 * What used to fail without a word when offline now happens later (owner, 6 December 2026, the experience review;
 * docs/decisions/experience-review.md): a deleted list still goes offline, "No thanks" still reaches the server, a chat
 * message waits with a clock (or says "Not sent"), and a giver hears once when a list with their gifts was removed.
 * With a pretend server (Cloud.pretendServer) that answers, or throws to play "offline".
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LaterTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val calls = mutableListOf<String>()
    private var offline = true

    @Before fun fresh() {
        c.getSharedPreferences("wishlist", 0).edit().clear().commit()
        Notifications.forget(c) { true }
        calls.clear(); offline = true
        Cloud.pretendServer = { fn, b ->
            if (offline) throw java.io.IOException("offline")
            calls += fn + ":" + (b.optString("p_code").ifBlank { b.optString("p_group").ifBlank { b.optString("p_gx") } })
            if (fn == "wl_get_list") "null" else "{}"
        }
    }

    @After fun noPretendServer() {
        Cloud.pretendServer = null
        ChatOutbox.send = { c, peer, content -> Chat.send(c, peer, content) }
        ChatOutbox.online = { isOnline(it) }
    }

    private fun mine(code: String) = MineData("l1", "Mine", "", emptyList(), emptyList(), code, "tok", setOf("p1.jpg"))

    @Test fun aListDeletedOfflineGoesOfflineLater() = runBlocking {
        // Offline: the delete on the phone goes ahead, the list waits in the queue.
        Sync.dropOnline(c, mine("AB12"))
        assertEquals(listOf("AB12"), PendingUnpublish.read(c).map { it.code })
        assertEquals(setOf("p1.jpg"), PendingUnpublish.read(c).single().photos)
        // Still offline at the next start: it stays.
        PendingUnpublish.retry(c)
        assertEquals(1, PendingUnpublish.read(c).size)
        // Online: taken offline (pictures too) and out of the queue.
        offline = false
        PendingUnpublish.retry(c)
        assertTrue(PendingUnpublish.read(c).isEmpty())
        assertTrue(calls.any { it.startsWith("wl_delete_list:AB12") })
        // Online right away: no queue at all; a list never shared needs nothing.
        Sync.dropOnline(c, mine("CD34"))
        assertTrue(PendingUnpublish.read(c).isEmpty())
        Sync.dropOnline(c, mine("x").copy(code = null))
        assertTrue(PendingUnpublish.read(c).isEmpty())
        // The app's start and the background check send what waits.
        assertTrue(File("src/main/java/com/wishlist/app/Share.kt").readText().contains("PendingUnpublish.retry(c)"))
    }

    @Test fun noThanksOfflineNeverComesBack() = runBlocking {
        PendingDeclines.add(c, "g:G1")
        assertFalse(PendingDeclines.trySend(c, "g:G1"))
        assertTrue(PendingDeclines.has(c, "g:G1"))
        offline = false
        PendingDeclines.add(c, "x:X1")
        PendingDeclines.retry(c)
        assertTrue(PendingDeclines.all(c).isEmpty())
        assertTrue("wl_gr_decline:G1" in calls && "wl_gx_decline:X1" in calls)
        // Every list of invitations leaves a waiting "No thanks" out, so it never shows again before it is sent.
        for (f in listOf("Groups.kt", "Exchange.kt")) {
            val src = File("src/main/java/com/wishlist/app/$f").readText()
            assertTrue(f, Regex("notDeclined\\(").findAll(src).count() >= 3)
        }
        for (f in listOf("GroupsMembership.kt", "ExchangeMembership.kt"))
            assertTrue(f, File("src/main/java/com/wishlist/app/$f").readText().contains("PendingDeclines.add("))
    }

    @Test fun aChatMessageWaitsThenGoesOrSaysNotSent() = runBlocking {
        var up = false
        var refuse = false
        ChatOutbox.online = { up }
        ChatOutbox.send = { _, _, content ->
            if (!up) throw java.io.IOException("offline")
            if (refuse) throw CloudException("not friends")
            ChatMessage(99L, true, content, 5L, false)
        }
        val a = ChatOutbox.add(c, "P1", ChatContent(true, text = "Hello"))
        assertTrue(a.lid < 0)
        // Offline: it shows with a clock and stays.
        assertNull(ChatOutbox.sendOne(c, a))
        assertEquals(listOf(ChatOutbox.WAITING), ChatOutbox.shown(c, "P1").map { it.state })
        assertTrue(ChatOutbox.shown(c, "P2").isEmpty())
        // Online but refused: "Not sent"; it is not sent again by itself.
        up = true; refuse = true
        assertNull(ChatOutbox.sendOne(c, a))
        assertEquals(listOf(ChatOutbox.FAILED), ChatOutbox.shown(c, "P1").map { it.state })
        assertTrue(ChatOutbox.flush(c).isEmpty())
        // Try again works once it can go.
        refuse = false
        assertEquals(99L, ChatOutbox.retry(c, a.lid)!!.id)
        assertTrue(ChatOutbox.read(c).isEmpty())
        // Waiting ones go oldest first; Delete takes one away.
        val b = ChatOutbox.add(c, "P1", ChatContent(true, text = "One"))
        val d = ChatOutbox.add(c, "P1", ChatContent(true, text = "Two"))
        assertTrue(b.lid != d.lid)
        ChatOutbox.remove(c, d.lid)
        assertEquals(1, ChatOutbox.flush(c, "P1").size)
        assertTrue(ChatOutbox.read(c).isEmpty())
    }

    @Test fun aGiverHearsOnceWhenAListWithTheirGiftsWasRemoved() = runBlocking {
        val w = Wish(1L, "https://shop.example/1", "Lamp", "", "", 30.0, null, "EUR", "")
        FriendWatch.reserved(c, "F1", w)
        FriendWatch.reserved(c, "F1", w.copy(id = 2L, title = "Mug"))
        // Offline: nothing is concluded.
        FriendWatch.checkAll(c)
        assertEquals(2, (FriendWatch.all(c)["F1"] ?: emptyMap()).size)
        assertTrue(Notifications.all.none { it.kind == "list_gone" })
        // The server says the list is gone: one notification, and the gifts leave Gifts I reserved.
        offline = false
        FriendWatch.checkAll(c)
        assertTrue((FriendWatch.all(c)["F1"] ?: emptyMap()).isEmpty())
        val n = Notifications.all.single { it.kind == "list_gone" }
        assertEquals("A wishlist was removed", n.title)
        assertEquals("The 2 gifts you reserved there are free again.", noteLine(n))
        assertEquals("v:", n.listKey) // opens Gifts I reserved
        // Once.
        FriendWatch.checkAll(c)
        assertEquals(1, Notifications.all.count { it.kind == "list_gone" })
        assertEquals("The gift you reserved there is free again.", listGoneText(1))
    }

    @Test fun theShopsDescriptionTravelsWithTheWish() {
        val w = Wish(3L, "https://shop.example/3", "Kettle", "", "", 49.0, null, "EUR", "", about = "A quiet kettle.")
        assertEquals("A quiet kettle.", wishToJson(w).getString("info"))
        assertEquals("A quiet kettle.", wishFromJson(wishToJson(w)).about)
        assertFalse(wishToJson(w.copy(about = "")).has("info"))
        assertEquals(SHOP_TEXT_MAX, wishFromJson(JSONObject(wishToJson(w).toString()).put("info", "x".repeat(5000))).about.length)
        // Co-op lists save it like any other field (Rule 1).
        assertEquals(listOf("info"), Shared.changedFields(w.copy(about = ""), w).toList())
        assertEquals("A quiet kettle.", Shared.applyFields(w.copy(about = ""), w, listOf("info")).about)
        // On the wish page only, when there is one.
        assertEquals("A quiet kettle.", aboutText(w))
        assertNull(aboutText(w.copy(about = "  ")))
        // Plain text, never HTML; cut at a word.
        assertEquals("Soft & warm. Tom's pick", shopText("<p>Soft &amp; warm</p>. Tom&#39;s pick"))
        val long = shopText("word ".repeat(1000))
        assertTrue(long.length <= SHOP_TEXT_MAX && long.endsWith("…") && !long.contains("wor…"))
        // Not on cards or the web pages.
        for (f in listOf("RowCard.kt", "CompactCard.kt")) assertFalse(f, File("src/main/java/com/wishlist/app/$f").readText().contains(".about"))
        assertFalse(File("../web/index.html").readText().contains(".info"))
        // Never the same key as the list's own description (item 0, "about").
        assertTrue(File("../web/edit.js").readText().contains("\"self\", \"info\"]"))
        // A wish added from a shop page keeps what the shop said; an imported one gets it when its page is read.
        val m = Meta("Kettle", "", "", null, "EUR", product = true, about = "Quiet.")
        assertEquals("Quiet.", ImportFill.filled(w.copy(about = ""), m).about)
        assertEquals("A quiet kettle.", ImportFill.filled(w, m).about)
    }
}
