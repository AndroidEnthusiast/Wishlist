package com.wishlist.app

import androidx.test.core.app.ApplicationProvider
import com.wishlist.app.ui.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config as Robo
import java.time.LocalDate

/** The rules behind the new screens (the overhaul, January 2027): what shows, in which order and in which words. */
@RunWith(RobolectricTestRunner::class)
@Robo(sdk = [34])
class NewScreensRulesTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun w(id: Long, title: String = "Wish $id", price: Double? = 10.0) = Wish(id, "https://shop.example/$id", title, "", "", price, null, "EUR", "")

    // ---- a friend's wishes ----

    private fun theirs(vararg ws: Pair<Wish, String>): List<Theirs> {
        val st = FriendListState(c, Friend("A", "A"), androidx.compose.material3.SnackbarHostState(), kotlinx.coroutines.MainScope(), "p")
        return ws.map { Theirs(it.first, st, it.second) }
    }
    private fun ids(l: List<Theirs>) = l.map { it.w.id }

    @Test fun aFriendsWishesShowTogetherOrPerWishlist() {
        val all = theirs(w(1, price = 30.0) to "A", w(2, price = 10.0) to "A", w(3, price = 20.0) to "B")
        fun of(chosen: String? = null, q: String = "", order: String = ListOrder.MINE, hide: Boolean = false, fresh: Set<Long> = emptySet()) =
            ids(theirWishes(all, chosen, q, order, hide, fresh) { it.w.id == 2L })
        assertEquals("their own order stays as it came", listOf(1L, 2L, 3L), of())
        assertEquals(listOf(3L), of(chosen = "B"))
        assertEquals(listOf(2L, 3L, 1L), of(order = "low"))
        assertEquals("without reserved gifts", listOf(1L, 3L), of(hide = true))
        assertEquals("what is new to you leads", 1L, of(order = "new", fresh = setOf(1L)).first())
        assertEquals(listOf(2L), of(q = "wish 2"))
    }

    @Test fun whatTheyHaveAlreadyIsLastAndAWishShowsOnce() {
        val a = w(1).copy(got = true); val b = w(2)
        assertEquals(listOf(2L, 1L), ids(theirWishes(theirs(a to "A", b to "A", b to "B"), null, "", ListOrder.MINE, false, emptySet()) { false }))
    }

    // ---- notifications ----

    private fun note(id: Long, kind: String, key: String = "m:$id") = PriceNote(id, key, "N$id", "", -10.0, id, false, kind)

    @Test fun cheaperWishesAreOneLineAndQuestionsAreNotInTheList() {
        val l = noteLines(listOf(note(1, "friend_req"), note(2, "price"), note(3, "friend_ok"), note(4, "price"), note(5, "gx_late")))
        assertEquals(listOf(listOf(2L, 4L), listOf(3L)), l.map { x -> x.notes.map { it.wishId } })
        assertTrue(l[0].cheaper); assertFalse(l[1].cheaper)
        assertFalse("one drop is an ordinary line", noteLines(listOf(note(2, "price"))).single().cheaper)
    }

    // ---- reserved gifts ----

    private fun item(id: Long, price: Double?, bought: Boolean = false, cur: String = "EUR") = ReservedItem(id, "G$id", "", bought = bought, price = price, cur = cur)

    @Test fun reservedGiftsPerPerson() {
        val sam = Person("p1", "Sam", 0L)
        val l = perPerson(
            listOf(ReservedGroup("A", "Sam’s wishlist", true, listOf(item(1, 5.0, bought = true), item(2, 5.0))), ReservedGroup("S", "For Mum", false, listOf(item(3, 5.0))), ReservedGroup("B", "Kitchen", true, listOf(item(4, 5.0)))),
            { if (it == "S") null else sam }, { null }
        )
        assertEquals(listOf("Sam", "For Mum"), l.map { it.name })
        assertEquals("what you still have to buy first", listOf(2L, 4L, 1L), l[0].gifts.map { it.second.id })
    }

    @Test fun theTotalOnlyWhenItIsSure() {
        assertEquals("2 still to buy · " + money(15.0, "EUR"), giftsLine(listOf(item(1, 5.0), item(2, 10.0), item(3, 99.0, bought = true))))
        assertEquals("2 still to buy", giftsLine(listOf(item(1, 5.0), item(2, null))))
        assertEquals("2 still to buy", giftsLine(listOf(item(1, 5.0), item(2, 5.0, cur = "GBP"))))
        assertEquals("Everything is bought", giftsLine(listOf(item(1, 5.0, bought = true))))
    }

    // ---- friends and groups ----

    @Test fun addingAFriendSaysWhatHappened() {
        assertEquals("Request sent to Sam" to false, friendAnswer("sent", "Sam"))
        assertEquals("That’s your own code." to true, friendAnswer("self", ""))
        assertTrue("an unknown answer is never good news", friendAnswer("", "").second)
    }

    @Test fun fiveReactionsYoursFirst() {
        assertEquals(listOf("😍", "🎉", "👍", "😂", "🎁"), fiveEmojis(emptyList()))
        assertEquals(listOf("🎁", "🦄", "😍", "🎉", "👍"), fiveEmojis(listOf("🎁", "🦄")))
    }

    @Test fun groupWords() {
        assertEquals("3 people · 1 invited", groupLine(3, 1))
        assertEquals("3 people", groupLine(3, 0))
        assertEquals("Reserved by you", stripWords(w(1), "mine", false))
        assertEquals("Bought", stripWords(w(1), "mine", true))
        assertEquals("Reserved", stripWords(w(1), "taken", false))
        assertEquals(money(10.0, "EUR"), stripWords(w(1), null, false))
        assertEquals("", stripWords(w(1, price = null), null, false))
    }

    // ---- gift exchange ----

    private fun member(id: String, seen: Boolean? = false, waiting: Boolean = false) = GxMember(id, id, 0L, false, "C$id", true, seen, waiting, null)
    private fun gx(drawn: Boolean = true, revealed: Boolean = false, organiser: String = "me", seen: Boolean = false, waiting: Boolean = false, giftee: GxGiftee? = null, reminded: Boolean? = false) = Exchange(
        "X1", "L", "Office", organiser, "Me", 25.0, "EUR", LocalDate.of(2027, 12, 5), "", "", 0L, drawn, revealed,
        listOf(member("me", seen), member("a"), member("b", true), member("late", waiting = true)), emptyList(), listOf("b" to "a", "a" to "b", "a" to "me"), null,
        GxMe(null, seen, waiting, true, giftee, 0, 0), reminded
    )

    @Test fun whatAnExchangeShows() {
        assertEquals(GxStage.BEFORE, stageOf(gx(drawn = false)))
        assertEquals("drawn, your name not opened yet", GxStage.READY, stageOf(gx()))
        assertEquals("joined after the draw", GxStage.WAITING, stageOf(gx(waiting = true)))
        assertEquals(GxStage.OVER, stageOf(gx(revealed = true, waiting = true)))
    }

    @Test fun onlyTheOrganiserSeesWhoHasNotDrawn() {
        assertEquals("not yourself, not who joined late", listOf("a"), notDrawn(gx(), "me").map { it.id })
        assertTrue(notDrawn(gx(organiser = "a"), "me").isEmpty())
        assertTrue(notDrawn(gx(drawn = false), "me").isEmpty())
        assertEquals("each pair once", listOf("a" to "b", "a" to "me"), pairsOf(gx()))
    }

    @Test fun remindersToDraw() {
        val late = note(0, "gx_late", "e:X1"); val mine = note(0, "gx_remind", "e:X1")
        assertTrue(ExchangeNag.toSend(gx(), "me", listOf(late)))
        assertFalse("once a day", ExchangeNag.toSend(gx(reminded = true), "me", listOf(late)))
        assertFalse("only after the notification", ExchangeNag.toSend(gx(), "me", emptyList()))
        assertTrue(ExchangeNag.toDraw(gx(), listOf(mine)))
        assertFalse("you drew already", ExchangeNag.toDraw(gx(seen = true), listOf(mine)))
        assertFalse("another exchange", ExchangeNag.toDraw(gx(), listOf(note(0, "gx_remind", "e:X2"))))
    }

    @Test fun exchangeWords() {
        val y = LocalDate.of(2027, 1, 2)
        assertEquals("5 December", com.wishlist.app.ui.dayWords(LocalDate.of(2027, 12, 5), y))
        assertEquals("5 December 2028", com.wishlist.app.ui.dayWords(LocalDate.of(2028, 12, 5), y))
        assertFalse("a round budget has no cents", "00" in budgetWords(25.0, "EUR"))
        assertTrue("50" in budgetWords(12.5, "EUR"))
        assertEquals("No date yet", exchangeLine(gx().copy(day = null, budget = null)))
    }

    // ---- Messages ----

    @Test fun everyChatNewestFirstAndNoNamesInAnExchange() {
        fun chat(id: String, at: Long, text: String, mine: Boolean) = Conversation(id, "N$id", 0L, "", true, 0, ChatMessage(1, mine, ChatContent(true, text = text), at, true))
        val at = java.time.Instant.ofEpochMilli(150).toString()
        val l = talks(c, listOf(chat("p1", 100, "Hi", false), chat("p2", 200, "Yes", true)), listOf(gx()), mapOf("X1:giftee" to GxMsg(1, false, "Any size?", at, false)))
        assertEquals(listOf("p2", "gx:X1:giftee", "p1"), l.map { it.key })
        assertEquals("You: Yes", l[0].line)
        assertEquals("The person you’re buying for", l[1].name)
        assertTrue(l[1].nameless)
    }

    // ---- shops, importing, App settings ----

    @Test fun aShopsAddressHoweverItIsTyped() {
        assertEquals("yest.com", com.wishlist.app.ui.shopHost("https://www.Yest.com/nl/"))
        assertEquals("yest.com", com.wishlist.app.ui.shopHost("yest.com"))
        assertNull(com.wishlist.app.ui.shopHost("yest"))
        assertNull(com.wishlist.app.ui.shopHost("javascript:alert(1)"))
        assertEquals("Yest", nameFromHost("yest.com"))
    }

    @Test fun oneLinkOrText() {
        assertEquals("https://gowish.com/a", oneLink("My list: https://gowish.com/a"))
        assertEquals("https://gowish.com/a", oneLink(" gowish.com/a "))
        assertNull("two links are wishes", oneLink("https://a.nl/1 https://a.nl/2"))
        assertNull(oneLink("blue socks"))
    }

    @Test fun everyAppToImportFromEndsWithPasting() {
        for (a in listOf("GoWish", "Giftful", "Amazon", "bol.com", "Etsy", "Pinterest")) assertEquals(a, "Come back here and paste it.", importSteps(a).last())
        assertTrue(importSteps("Something else").isEmpty())
    }

    @Test fun smallWords() {
        assertEquals("All off", notesWords(0))
        assertEquals("1 day left", daysLeftWords(1))
        assertEquals("Deleted for good today", daysLeftWords(0))
        assertFalse("nothing to tell you about yet: don’t ask", worthTelling(0, 0, 0))
        assertTrue(worthTelling(0, 1, 0))
        assertEquals("Received as a gift", howGot(w(1).copy(recv = 1L)))
    }

    // ---- moving a photo behind its frame ----

    @Test fun aPhotoNeverLeavesAGap() {
        val far = Placed(x = 9999f, y = -9999f, zoom = 9f).kept(PhotoFor.COVER, 1000f, 1000f)
        assertEquals("never more than four times", 4f, far.zoom)
        val f = frameOf(PhotoFor.COVER, 0); val s = filling(1000f, 1000f, 0, f)
        assertEquals((s.width * 4 - f.width) / 2, far.x, 0.01f)
        assertEquals("a cover always fills its frame", 1f, Placed(zoom = 0.1f).kept(PhotoFor.COVER, 1000f, 1000f).zoom)
        assertTrue("a wish may be shown whole", Placed(zoom = 0.1f).kept(PhotoFor.WISH, 2000f, 1000f).zoom < 1f)
        val t = filling(2000f, 1000f, 90, f)
        assertTrue("turned: still fills", t.width >= f.width - 0.01f && t.height >= f.height - 0.01f)
        assertEquals("the sides swap", 0.5f, t.width / t.height, 0.01f)
    }
}
