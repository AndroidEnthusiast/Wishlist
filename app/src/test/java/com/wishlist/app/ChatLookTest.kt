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

    /** Owner, 23 December 2026: "28 Nov" instead of "28-11-26". */
    @Test fun theDateNextToAChat() {
        val now = at(2026, Calendar.DECEMBER, 23, 15)
        assertEquals("09:05", chatDate(at(2026, Calendar.DECEMBER, 23, 9, 5), now))
        assertEquals("Yesterday", chatDate(at(2026, Calendar.DECEMBER, 22, 23), now))
        assertEquals("28 Nov", chatDate(at(2026, Calendar.NOVEMBER, 28), now))
        assertEquals("another year says so", "28 Nov 2025", chatDate(at(2025, Calendar.NOVEMBER, 28), now))
        assertEquals("New Year's Eve, seen on 1 January", "Yesterday", chatDate(at(2026, Calendar.DECEMBER, 31, 23), at(2027, Calendar.JANUARY, 1, 9)))
    }

}
