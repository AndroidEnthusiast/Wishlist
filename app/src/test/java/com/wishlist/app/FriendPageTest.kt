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

    @Test fun reservedByYouUnreservesWithUndo() {
        friend(listOf(FriendList("L1", "Birthday", 2)), reserved = setOf(301L))
        shows("Reserved by you")
        compose.onAllNodes(hasText("Reserved by you") and hasClickAction()).onFirst().performClick()
        repeat(4) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        tap("Unreserve")
        repeat(4) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        assertEquals("no Unreserve? pop-up", 0, compose.onAllNodes(hasText("Unreserve?")).fetchSemanticsNodes().size)
        shows("Not reserved any more"); shows("Undo")
    }

}
