package com.wishlist.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A friend's page (design reset part 5, owner 4 December 2026; docs/decisions/design-reset.md): the person, a birthday
 * line whenever they shared it, Message and the private note; with one list its wishes right on the page under
 * "Birthday · 2 wishes ›" (› opens the full list); a friend's list with the new top (count only, no total); "Reserved by
 * you" dark with the gold padlock, unreserving at once with Undo. Pictures in build/outputs/roborazzi/friendpage_*.png.
 */
class FriendPageTest : NavigationBase() {
    private fun w(id: Long, t: String, p: Double) = Wish(id, "https://shop.example/$id", t, "", "", p, null, "EUR", "")
    private val ws = listOf(w(301, "Watercolour set", 34.0), w(302, "Linen apron", 22.5))

    private fun listJson(name: String, wishes: List<Wish>) =
        JSONObject().put("name", name).put("items", JSONArray().apply { wishes.forEach { put(wishToJson(it)) } }).toString()

    private fun friend(lists: List<FriendList>, reserved: Set<Long> = emptySet()) {
        Cloud.pretendServer = { fn, body ->
            when (fn) {
                "wl_fr_list" -> listJson(if (body.optString("p_code") == "L2") "Mexico" else "Birthday", ws)
                "wl_get_reservations" -> JSONArray().apply { reserved.forEach { put(JSONObject().put("id", it).put("mine", true)) } }.toString()
                "wl_unreserve_item", "wl_unreserve", "wl_reserve_item" -> "true"
                else -> throw java.io.IOException("offline")
            }
        }
        compose.runOnUiThread {
            Friends.pretend(FriendsState("ME", listOf(Person("p1", "Magdalena", 0, lists = lists, birthday = "04-01",
                bio = "Painter and candle collector")), emptyList(), emptyList()))
            FriendCache.loaded = lists.associate { it.code to RemoteList(it.name, emptyList(), ws) }
        }
        tap("Friends"); tap("Magdalena")
        repeat(10) { compose.mainClock.advanceTimeBy(300); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
    }

    @After fun noServer() { Cloud.pretendServer = null }

    @Test fun theBirthdayLine() {
        assertNull(birthdayLine("", null))
        assertEquals("Birthday · 1 April", birthdayLine("04-01", 120))
        assertEquals("Birthday · 1 April · in 3 weeks", birthdayLine("04-01", 20))
        assertEquals("Birthday · 1 April · in 5 days", birthdayLine("04-01", 5))
        assertEquals("Birthday · 1 April · tomorrow", birthdayLine("04-01", 1))
        assertEquals("Birthday · 1 April · today", birthdayLine("04-01", 0))
    }

    @Test fun aFriendsLineIsOnlyTheCount() {
        assertEquals("2 wishes", friendLine(ws))
        assertEquals("No wishes yet", friendLine(emptyList()))
        assertEquals("the bin doesn't count", "1 wish", friendLine(listOf(ws[0], ws[1].copy(bin = 5L))))
    }

    @Test fun oneListIsRightOnThePage() {
        friend(listOf(FriendList("L1", "Birthday", 2)))
        shows("Magdalena"); shows("Message"); shows("Add a private note")
        shows("Watercolour set"); shows("Reserve")
        assertEquals("no covers", 0, compose.onAllNodes(hasText("Wishlists")).fetchSemanticsNodes().size)
        assertEquals("no tools on the page", 0, compose.onAllNodes(hasText("Newest", substring = true)).fetchSemanticsNodes().size)
        val file = "build/outputs/roborazzi/friendpage_one.png"
        compose.guard(file); captureScreenRoboImage(file)
        // The heading opens the full list: the new top with only the count, and the tools.
        compose.onAllNodes(hasText("2 wishes") and hasClickAction(), useUnmergedTree = false).onFirst().performClick()
        repeat(8) { compose.mainClock.advanceTimeBy(300); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        compose.onAllNodes(hasText("Search this list", substring = true)).fetchSemanticsNodes()
        tap("Search this list")
        compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("Close search")).onFirst().performClick()
        assertEquals("no total on a friend's list", 0, compose.onAllNodes(hasText("€56.50", substring = true)).fetchSemanticsNodes().size)
    }

    @Test fun twoListsAreCovers() {
        friend(listOf(FriendList("L1", "Birthday", 2), FriendList("L2", "Mexico", 2)))
        shows("Wishlists"); shows("Birthday"); shows("Mexico")
        shows("Add a private note")
    }

    @Test fun reservedByYouUnreservesWithUndo() {
        friend(listOf(FriendList("L1", "Birthday", 2)), reserved = setOf(301L))
        shows("Reserved by you")
        compose.onAllNodes(hasText("Reserved by you") and hasClickAction()).onFirst().performClick()
        repeat(4) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        assertEquals("no Unreserve? pop-up", 0, compose.onAllNodes(hasText("Unreserve?")).fetchSemanticsNodes().size)
        shows("Unreserved"); shows("Undo")
    }

    @Test fun theCodeKeepsItsPromises() {
        val dir = File("src/main/java/com/wishlist/app")
        val friend = File(dir, "Friend.kt").readText()
        assertFalse("no loose bin icon in a friend's bar", friend.contains("Icon(AppIcons.Delete, tr(\"Remove this list\"))"))
        assertTrue(File(dir, "FriendTop.kt").readText().contains("tr(\"Remove this list\")"))
        assertTrue("dark Reserved by you", File(dir, "WishCardParts.kt").readText().contains("Color(0xFF1B1B1F)"))
    }
}
