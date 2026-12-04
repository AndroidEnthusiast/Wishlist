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
    private fun shot(name: String) { settle(); compose.guard("build/outputs/roborazzi/share_$name.png"); captureScreenRoboImage("build/outputs/roborazzi/share_$name.png") }
    private val friends = listOf(
        Person("p1", "Magdalena", 0L), Person("p2", "Joost", 0L), Person("p3", "Alex", 0L),
        Person("p4", "Robin", 0L), Person("p5", "Zoë", 0L), Person("p6", "Hidden", 0L, hidden = true)
    )

    private fun show(design: String = "quiet", mode: String = "light", withFriends: Boolean = true) {
        compose.mainClock.autoAdvance = false
        val id = Repo.mineIds.first()
        compose.runOnUiThread {
            Repo.renameMine(ctx, id, "Sam’s birthday")
            Repo.addMine(ctx, Wish(1, "https://example.com/lamp", "Paper lamp", "", "", 59.0, null, "EUR", ""))
            Friends.state = if (withFriends) FriendsState("ME", friends, emptyList(), emptyList()) else null
            compose.activity.setContent {
                LookTheme(lookFor(design, "blue", mode)) { ListShareDialog(id, androidx.compose.material3.SnackbarHostState()) {} }
            }
        }
        settle()
    }

    @Test fun recentChatsFirstThenByName() {
        val convs = listOf(
            Conversation("p4", "Robin", 0L, "", true, 0, ChatMessage(1, true, ChatContent(true), at = 200L, read = true)),
            Conversation("p2", "Joost", 0L, "", true, 0, ChatMessage(2, true, ChatContent(true), at = 100L, read = true))
        )
        assertEquals(listOf("Robin", "Joost", "Alex", "Magdalena", "Zoë"), friendsByRecent(friends, convs).map { it.name })
    }

    @Test fun theButtonSaysWhatItDoes() {
        assertEquals("Copy link", shareLabel(emptyList(), copied = false, coop = false))
        assertEquals("Link copied", shareLabel(emptyList(), copied = true, coop = false))
        assertEquals("Send to Alex", shareLabel(listOf("Alex"), false, false))
        assertEquals("Send to 2 friends", shareLabel(listOf("Alex", "Sam"), false, false))
        assertEquals("Invite Alex", shareLabel(listOf("Alex"), false, coop = true))
        assertEquals("Alex and Sam", whoList(listOf("Alex", "Sam")))
        assertEquals("3 friends", whoList(listOf("A", "B", "C")))
    }

    @Test fun aListNobodyCanOpenAsksFirst() {
        assertEquals(ShareAsk.FRIENDS, shareNeeds(Who.ME, "C1", ShareThen.SEND))
        assertNull(shareNeeds(Who.FRIENDS, "C1", ShareThen.SEND))
        assertEquals(ShareAsk.LINK, shareNeeds(Who.FRIENDS, "C1", ShareThen.COPY))
        assertEquals(ShareAsk.LINK, shareNeeds(Who.LINK, null, ShareThen.MORE))
        assertNull(shareNeeds(Who.LINK, "C1", ShareThen.COPY))
    }

    @Test fun theSheetAsThePrototype() {
        show()
        compose.onNodeWithText("Share Sam’s birthday").assertExists()
        compose.onNodeWithText("Send to a friend").assertExists()
        compose.onNodeWithText("Who can see it").assertExists()
        compose.onNodeWithText("More ways to share").assertExists()
        compose.onAllNodes(hasText("Hidden")).assertCountEquals(0)
        shot("own")
        compose.onAllNodes(hasContentDescription("Magdalena")).onFirst().performClick()
        settle()
        compose.onNodeWithText("Send to Magdalena").assertExists()
        shot("chosen")
        // Copy link on a list a link can't open: asked first, nothing changes without your OK.
        compose.onAllNodes(hasContentDescription("Magdalena")).onFirst().performClick()
        settle()
        compose.onNodeWithText("Copy link").performClick()
        settle()
        compose.onNodeWithText("A link won’t open this list yet").assertExists()
        shot("ask")
    }

    @Test fun noFriendsNoFriendRow() {
        show(withFriends = false)
        compose.onAllNodes(hasText("Send to a friend")).assertCountEquals(0)
        compose.onNodeWithText("Copy link").assertExists()
        shot("no_friends")
    }

    @Test fun darkAndChaos() {
        show(mode = "dark"); shot("own_dark")
    }

    @Test fun chaosToo() { show(design = "chaos"); shot("chaos") }

    @Test fun coopKeepsItsPeopleAndUsesTheSameSheet() {
        val s = File("src/main/java/com/wishlist/app/ShareSheet.kt").readText()
        assertTrue("fun SharedShareDialog(" in s && "if (coop != null) CoopPeople(st)" in s)
        val m = File("src/main/java/com/wishlist/app/ShareModel.kt").readText()
        assertTrue("the Co-op friends get the in-app invite", "GiftInvites.invite(ctx, coop, listOf(id))" in m)
        assertTrue("never who the list is for", "!Shared.isFor(forWho, it.name)" in m)
        assertTrue("sent once, also after Try again", "chosen.filter { it !in reached }" in m)
    }
}
