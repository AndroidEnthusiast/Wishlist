package com.wishlist.app

import androidx.compose.ui.platform.UriHandler
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast
import java.io.File

/**
 * The experience review of 6 December 2026 (docs/decisions/experience-review.md), the parts of 2.337: no dead ends
 * (a deleted list's notification, a friend's list that isn't shared any more, a Co-op list that's gone, Messages'
 * Try again, a shop link nothing can open) and Bought & received ("Bought myself" first, the tabs always, savings
 * always at the top). The theme staying open is ThemeStaysTest; Category in the form AddWishSheetTest.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExperienceReviewTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val dir = File("src/main/java/com/wishlist/app")
    private fun src(f: String) = File(dir, f).readText()

    @Test fun aShopLinkNothingCanOpenSaysSo() {
        val noBrowser = object : UriHandler { override fun openUri(uri: String) = throw IllegalArgumentException("Can't open $uri.") }
        ShopLinks(noBrowser, c).openUri("https://bol.com/p/1")
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertEquals("Couldn’t open the shop. Is there a browser on this phone?", ShadowToast.getTextOfLatestToast())
        // Every place that opens a shop link uses it; none swallows the failure any more.
        for (f in listOf("RowCard.kt", "CompactCard.kt", "ImageViewer.kt", "PriceHistory.kt", "ChatBubbles.kt")) {
            assertTrue(f, src(f).contains("rememberShopLinks()"))
            assertTrue(f, !src(f).contains("openUri(w.url) } catch"))
        }
        // The wish page caught the wrong error (Android says IllegalArgumentException): it would have crashed.
        assertTrue(src("WishPageBody.kt").contains("ui.openUri(shop) } catch (e: IllegalArgumentException)"))
    }

    @Test fun theOwnerOfAListThatIsGone() {
        val sam = Person("p1", "Sam", 0, lists = listOf(FriendList("CODE1", "Birthday", 3)))
        val alex = Person("p2", "Alex", 0)
        Friends.state = FriendsState("me", listOf(sam, alex), emptyList(), emptyList())
        try {
            assertEquals("p1", listOwner("CODE1", null)?.id)
            // The list left their lists: found by the name the page knew.
            assertEquals("p2", listOwner("OLD", "Alex")?.id)
            assertNull(listOwner("OLD", "Nobody"))
            assertNull(listOwner("OLD", null))
        } finally {
            Friends.state = null
        }
        val page = src("Friend.kt")
        assertTrue(page.contains("Ask %s for the new link.") && page.contains("tr(\"Message %s\", p.name), { go(Deep.Chat(p.id)) }"))
    }

    @Test fun noDeadEnds() {
        // A notification about one of your lists that was deleted since.
        assertTrue(src("AppModel.kt").contains("snack.showToast(tr(\"That wishlist was deleted.\"))"))
        // A Co-op list that's gone: the calm empty state with the way out, in place of its wishes.
        val gone = src("SharedManage.kt")
        assertTrue(gone.contains("tr(\"Remove from my menu\"), { Shared.current?.let { model.leave(it.code) } }"))
        assertTrue(src("ListScreen.kt").contains("if (inShared && Shared.gone) { SharedGoneNotice(); return@Column }"))
        // Messages that couldn't reach the server: Try again.
        assertTrue(src("MessagesList.kt").contains("EmptyAction(tr(\"Try again\")) {"))
    }

    @Test fun boughtAndReceivedAlwaysShowsBothKinds() {
        val page = src("Reminders.kt")
        // "Bought myself" first, then "Received as a gift"; the tabs always; savings always, also at €0.
        assertTrue(page.indexOf("tr(\"Bought myself\")) }") in 0 until page.indexOf("tr(\"Received as a gift\")) }"))
        assertTrue(page.contains("listOf(tr(\"All\"), tr(\"Bought myself\"), tr(\"Received as a gift\"))"))
        assertTrue(!page.contains("if (Repo.myBin.any { it.bought }) {"))
        assertTrue(page.contains("tr(\"Mark wishes as bought to see what you saved.\")"))
        assertTrue(page.contains("BoughtMyselfSheet(id)"))
        // Bought myself saves as the Shopping list does (ShoppingListTest proves the saving).
        assertTrue(src("BoughtMyself.kt").contains("MarkSheet(st) { ReceivedFlow.tell(st.saveMarks(), st.saved) }"))
    }

    @Test fun boughtMyselfShowsOnlyWhatIsLeftToBuy() {
        Repo.addMine(c, Wish(611, "https://bol.com/a", "Lamp", "", "", 30.0, null, "EUR", ""))
        Repo.addMine(c, Wish(612, "https://bol.com/b", "Mug", "", "", 8.0, null, "EUR", "", got = true))
        try {
            val st = ShoppingState(c, Repo.openMine); st.load()
            val open = ShoppingList.open(st.wishes).map { it.id }
            assertTrue(611L in open); assertTrue(612L !in open)
        } finally {
            Repo.updateMine(c, Repo.openMine) { ws -> ws.filter { it.id !in 611L..612L } }
        }
    }
}
