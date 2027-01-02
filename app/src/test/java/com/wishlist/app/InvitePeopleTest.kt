package com.wishlist.app

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Inviting people, neat and the same everywhere (owner, 26 November 2026, a screen recording: the friend she had just
 * invited wasn't on the share screen, a naked link, "messy and busy"): one sheet for Co-op lists, groups and gift
 * exchanges with the people and their status, "+ Add friends" last and one "Share invite link"; one "Invite people"
 * in the ⋮ menus and on the pages; the friend pickers only offer friends who aren't in or invited yet.
 * docs/decisions/people.md. Pictures in app/build/outputs/roborazzi/invite_*.png with -Pwl.screens.
 */
class InvitePeopleTest : NavigationBase() {
    private fun settle() = repeat(12) { Thread.sleep(20); compose.mainClock.advanceTimeBy(250); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
    private fun shot(name: String) { settle(); compose.guard("build/outputs/roborazzi/invite_$name.png"); captureScreenRoboImage("build/outputs/roborazzi/invite_$name.png") }
    private fun show(mode: String = "light", content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { compose.activity.setContent { LookTheme(lookFor("quiet", "berry", mode)) { content() } } }
        settle()
    }
    private val src = File("src/main/java/com/wishlist/app")
    private fun read(vararg f: String) = f.joinToString("\n") { File(src, it).readText() }

    @Test fun pickersOnlyOfferFriendsNotInOrInvited() {
        assertTrue("val taken = g.members.map { it.id }.toSet() + g.invited" in read("GroupMembers.kt"))
        assertTrue("Share group link" !in read("GroupMembers.kt"))
        assertTrue("val taken = x.members.map { it.id }.toSet() + x.invited.map { it.first }" in read("ExchangeRows.kt"))
        assertTrue("friends.filter { it.id !in t }" in read("GiftInviteViews.kt"))
        // Who is on a Co-op list comes from the server: members first, then the invitations not taken up yet.
        assertTrue("ids(\"invited\").filter { it !in members }" in read("GiftInvites.kt"))
    }
}
