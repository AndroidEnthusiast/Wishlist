package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar

/**
 * A chat and Messages in Quiet (big round, owner 5 December 2026, docs/decisions/design-reset.md "Chat"): calm bubbles
 * grouped with the time under the last of a group, dates as plain words, wishes and invitations as white cards, and
 * the new-chat pencil in the top bar. Gen Z chaos keeps 2.312 (old/ChatBubbles.kt, old/MessagesList.kt).
 */
class ChatLookTest {
    private val dir = File("src/main/java/com/wishlist/app")
    private fun at(y: Int, mo: Int, d: Int, h: Int = 12, mi: Int = 0) = Calendar.getInstance().apply { clear(); set(y, mo, d, h, mi) }.timeInMillis
    private fun msg(id: Long, mine: Boolean, t: Long, kind: String = "text") = ChatMessage(id, mine, ChatContent(true, kind, "hi"), t, true)

    @Test fun datesArePlainWords() {
        val now = at(2026, Calendar.DECEMBER, 5, 15)
        assertEquals("Today", dayWords(at(2026, Calendar.DECEMBER, 5, 9), now))
        assertEquals("Yesterday", dayWords(at(2026, Calendar.DECEMBER, 4, 23), now))
        assertEquals("Tuesday 6 January", dayWords(at(2026, Calendar.JANUARY, 6), now))
        assertEquals("Friday 5 December 2025", dayWords(at(2025, Calendar.DECEMBER, 5), now))
    }

    @Test fun messagesInARowSitTogether() {
        val a = msg(1, true, at(2026, 0, 5, 10, 0))
        assertTrue(together(a, msg(2, true, at(2026, 0, 5, 10, 4))))
        assertFalse("another person", together(a, msg(2, false, at(2026, 0, 5, 10, 1))))
        assertFalse("too long after", together(a, msg(2, true, at(2026, 0, 5, 10, 6))))
        assertFalse("the newest has no next", together(a, null))
        assertTrue(isCard(msg(3, true, 0L, "wish")) && isCard(msg(3, false, 0L, "group")) && !isCard(msg(3, true, 0L, "photo")))
    }

    @Test fun theBubblesAndCards() {
        val b = File(dir, "ChatBubbles.kt").readText()
        assertTrue("chaos keeps its bubbles", b.contains("com.wishlist.app.old.ChatRow("))
        assertTrue("the time only under the last of a group (and under one still on the phone)", b.contains("if (last || m.state.isNotEmpty()) Row(") && b.contains("TimeAndTicks(m)"))
        assertTrue("theirs white, cards white on both sides", b.contains("val fill = if (m.mine && !card) look.accent else look.pageGroupFill()"))
        assertFalse("no day pill and no spinner", b.contains("lookChip(") || b.contains("CircularProgressIndicator"))
        assertTrue(File(dir, "ChatCards.kt").readText().contains("fun ChatCard("))
        assertTrue(File(dir, "ChatScreen.kt").readText().contains("next = shown.getOrNull(i + 1)"))
    }

    /** Owner, 23 December 2026: "28 Nov" instead of "28-11-26". */
    @Test fun theDateNextToAChat() {
        val now = at(2026, Calendar.DECEMBER, 23, 15)
        assertEquals("09:05", chatDate(at(2026, Calendar.DECEMBER, 23, 9, 5), now))
        assertEquals("Yesterday", chatDate(at(2026, Calendar.DECEMBER, 22, 23), now))
        assertEquals("28 Nov", chatDate(at(2026, Calendar.NOVEMBER, 28), now))
        assertEquals("another year says so", "28 Nov 2025", chatDate(at(2025, Calendar.NOVEMBER, 28), now))
        assertEquals("New Year's Eve, seen on 1 January", "Yesterday", chatDate(at(2026, Calendar.DECEMBER, 31, 23), at(2027, Calendar.JANUARY, 1, 9)))
    }

    /** Owner, 23 December 2026: people straight on the page, no box and no "1 chat". */
    @Test fun messagesHasNoBoxesAndThePencilInTheBar() {
        val m = File(dir, "MessagesList.kt").readText()
        assertTrue(m.contains("com.wishlist.app.old.ConversationList(") && m.contains("ScreenTop(") && !m.contains("GroupItem(") && !m.contains("chatsLine"))
        assertTrue(m.contains("Icon(AppIcons.Edit, tr(\"Start a chat\"))"))
        assertFalse("nothing floats over the rows", m.contains("floatingActionButton") || m.contains("StartChatButton"))
        assertTrue(File(dir, "old/MessagesList.kt").readText().contains("StartChatButton"))
    }
}
