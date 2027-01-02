package com.wishlist.app

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Share (design reset part 8, owner 4 December 2026; docs/decisions/design-reset.md "Part 8"): the list on top, "Send
 * to a friend" only with friends (recent chats first, four, then More), "Who can see it", Copy link / Send to Alex,
 * More ways to share; a list a friend or a link can't open asks first; Co-op lists get the same sheet with their people.
 * Pictures in app/build/outputs/roborazzi/share_*.png with -Pwl.screens.
 */
class ShareSheetTest : NavigationBase() {
    private val ctx get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    private fun settle() = repeat(12) { compose.mainClock.advanceTimeBy(250); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
    private val friends = listOf(
        Person("p1", "Magdalena", 0L), Person("p2", "Joost", 0L), Person("p3", "Alex", 0L),
        Person("p4", "Robin", 0L), Person("p5", "Zoë", 0L), Person("p6", "Hidden", 0L, hidden = true)
    )

    @Test fun recentChatsFirstThenByName() {
        val convs = listOf(
            Conversation("p4", "Robin", 0L, "", true, 0, ChatMessage(1, true, ChatContent(true), at = 200L, read = true)),
            Conversation("p2", "Joost", 0L, "", true, 0, ChatMessage(2, true, ChatContent(true), at = 100L, read = true))
        )
        assertEquals(listOf("Robin", "Joost", "Alex", "Magdalena", "Zoë"), friendsByRecent(friends, convs).map { it.name })
    }

    @Test fun aListNobodyCanOpenAsksFirst() {
        assertEquals(ShareAsk.FRIENDS, shareNeeds(Who.ME, "C1", ShareThen.SEND))
        assertNull(shareNeeds(Who.FRIENDS, "C1", ShareThen.SEND))
        assertEquals(ShareAsk.LINK, shareNeeds(Who.FRIENDS, "C1", ShareThen.COPY))
        assertEquals(ShareAsk.LINK, shareNeeds(Who.LINK, null, ShareThen.MORE))
        assertNull(shareNeeds(Who.LINK, "C1", ShareThen.COPY))
    }

}
