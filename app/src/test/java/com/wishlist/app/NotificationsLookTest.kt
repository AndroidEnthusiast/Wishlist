package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Notifications in Quiet (D3 big round, owner 5 December 2026: pages full of rows "Like Gifts I reserved"): the screen
 * top with the big title and "Delete all" in the bar, one white group of rows, swipe to delete with Undo. Gen Z chaos
 * keeps its page (old/NotificationsScreen.kt).
 */
class NotificationsLookTest {
    private val dir = File("src/main/java/com/wishlist/app")
    private val page = File(dir, "NotificationsScreen.kt").readText()

    @Test fun theLines() {
        assertEquals("4 notifications", notesLine(4))
        assertEquals("Nothing new yet", notesLine(0))
        val n = PriceNote(1, "f:X", "Alex", "", 0.0, 0L, false, "friend_req", 0.0, "")
        assertEquals("wants to be your friend", noteLine(n))
    }

}
