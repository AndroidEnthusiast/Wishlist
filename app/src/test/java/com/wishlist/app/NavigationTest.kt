package com.wishlist.app

import android.Manifest
import android.content.Context
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config as Robo

/**
 * The screens that are routes (Nav.kt, ROADMAP Stage 1), in the real app on a computer (Robolectric): each opens from
 * where a person opens it, and Back (the phone's, or the ← in the top bar) returns to the screen it was opened from.
 * Runs in the GitHub build; a wrong Back stops the update.
 */
@RunWith(RobolectricTestRunner::class)
@Robo(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
abstract class NavigationBase {
    private val setup = object : TestRule {
        override fun apply(base: Statement, d: Description) = object : Statement() {
            override fun evaluate() { prepare(); base.evaluate() }
        }
    }
    protected val compose = createAndroidComposeRule<MainActivity>()
    @get:Rule val rules: RuleChain = RuleChain.outerRule(setup).around(compose)

    /** True: a phone that never had the app, so its first pages show. */
    protected open val firstStart = false

    protected open fun prepare() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        WorkManagerTestInitHelper.initializeTestWorkManager(app, Configuration.Builder().build())
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        // Animations off, as on a phone with "Remove animations": November's snow on Home (Snow.kt) never stops
        // otherwise, and on GitHub's slower computer the pretend phone then never settles (2.158's build failed so).
        android.provider.Settings.Global.putFloat(app.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        // No welcome, no background question and a name, so no pop-up covers the screens.
        app.getSharedPreferences("wishlist", Context.MODE_PRIVATE).edit()
            .putBoolean("welcomed", !firstStart).putBoolean("asked_background", true).putString("sh_me", if (firstStart) "" else "Sam").commit()
        // A new pretend phone: its own database (the app keeps both in objects between checks in one process).
        ListStore.reset(); WishlistDb.reset()
        Repo.load(app)
    }

    /** The bottom bar's tab with this name is the one on screen. */
    protected fun tabOn(name: String) {
        compose.waitForIdle()
        compose.onAllNodes(hasContentDescription(name) and isSelected()).onFirst().assertExists()
    }

    protected fun shows(text: String) {
        compose.waitForIdle()
        compose.onAllNodes(hasText(text, substring = false)).onFirst().assertExists()
    }

    /** No bottom bar: a route on top covers the whole screen. */
    protected fun noBar() {
        compose.waitForIdle()
        compose.onAllNodes(hasContentDescription("Messages") and SemanticsMatcher.keyIsDefined(
            androidx.compose.ui.semantics.SemanticsProperties.Selected
        )).assertCountEquals(0)
    }

    protected fun tap(text: String) {
        compose.waitForIdle()
        val node = compose.onAllNodes((hasText(text, substring = false) or hasContentDescription(text)) and hasClickAction()).onFirst()
        node.assertExists()
        node.performClick()
    }

    /** A tapped notification or an opened link reaches the app (MainActivity.handle, as onNewIntent does). */
    protected fun send(i: android.content.Intent) {
        compose.runOnUiThread { compose.activity.handle(i) }
        if (compose.mainClock.autoAdvance) compose.waitForIdle()
    }

    protected fun open(extra: String, value: String): android.content.Intent =
        android.content.Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java).putExtra(extra, value)

    protected fun link(url: String): android.content.Intent =
        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))

    protected fun phoneBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
    }

    /** Profile sheet → one of its screens. */
    protected fun fromSheet(item: String) {
        tap("Profile and settings")
        tap(item)
    }
}

class NavigationTest : NavigationBase() {
    @Test fun appSettingsBackToHome() {
        tabOn("Home")
        fromSheet("App settings")
        shows("App settings"); shows("Notifications"); noBar()
        phoneBack()
        tabOn("Home")
    }

    @Test fun binBackToTheTabItWasOpenedFrom() {
        // Before 2.154 Back from the Bin always went to Home; now it returns to Friends, where it was opened.
        tap("Friends")
        tabOn("Friends")
        fromSheet("Bin")
        shows("Bin"); noBar()
        phoneBack()
        tabOn("Friends")
    }

    @Test fun profileBackArrow() {
        tap("Shopping")
        tabOn("Shopping")
        fromSheet("Profile")
        noBar()
        tap("Back")
        tabOn("Shopping")
    }

    @Test fun bellOpensNotificationsAndBackReturns() {
        tabOn("Home")
        tap("Notifications")
        shows("Notifications"); noBar()
        phoneBack()
        tabOn("Home")
    }

    @Test fun onlyOneScreenOnTop() {
        // App settings, then the bell's Notifications from a notification: Back goes straight to Home, not to App
        // settings (one route on top at a time, as before).
        fromSheet("App settings")
        shows("App settings")
        send(android.content.Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java).putExtra(MainActivity.OPEN_NOTES, true))
        shows("Notifications")
        phoneBack()
        tabOn("Home")
    }

    @Test fun receivedAndReservedFromTheSheet() {
        // Full-screen pop-ups until 2.156, routes now: Back returns to the tab they were opened on.
        tap("Friends")
        fromSheet("Bought & received")
        shows("Bought & received"); noBar()
        phoneBack()
        tabOn("Friends")
        fromSheet("Gifts I reserved")
        shows("Gifts I reserved"); noBar()
        tap("Back")
        tabOn("Friends")
    }

    @Test fun backOnATabGoesHome() {
        // Owner, 8 November 2026: Back on a tab's first page goes Home, also when a list was open before.
        val id = Repo.mineIds.first()
        send(open(MainActivity.OPEN_NOTE, "m:$id"))
        compose.waitForIdle()
        compose.onAllNodes(hasContentDescription("More options") and hasClickAction()).onFirst().assertExists()
        tap("Messages")
        tabOn("Messages")
        tap("Shopping")
        tabOn("Shopping")
        phoneBack()
        tabOn("Home")
    }

    @Test fun messagesHasNoTabs() {
        // Owner, 15 November 2026: only the conversations; friends are in the bottom bar, a chat starts with the round
        // button (StartChatButton).
        tap("Messages")
        tabOn("Messages")
        compose.onAllNodes(hasText("Chats", substring = false)).assertCountEquals(0)
    }

    @Test fun screensOnTopOfATabReturnToIt() {
        // Profile from the Friends tab, then the bell: Back returns to Friends each time (the tab stays underneath).
        tap("Friends")
        fromSheet("Profile")
        phoneBack()
        tabOn("Friends")
        tap("Notifications")
        shows("Notifications")
        phoneBack()
        tabOn("Friends")
        phoneBack()
        tabOn("Home")
    }

    @Test fun giftExchangesKeepTheBarAndGoBackHome() {
        // Gift exchanges (Home, a link, a notification): its own screen with the bottom bar, Home lit; ← returns Home.
        tap("Friends")
        send(open(MainActivity.OPEN_EXCHANGE, ""))
        shows("Gift exchange")
        tabOn("Home")
        tap("Back")
        tabOn("Home")
        compose.onAllNodes(hasText("Gift exchange", substring = false)).assertCountEquals(0)
    }

    @Test fun aListHasTheBarAndGoesHome() {
        // The open list is its own screen (2.160): the bottom bar shows with no tab lit, Back goes Home.
        val id = Repo.mineIds.first()
        send(open(MainActivity.OPEN_NOTE, "m:$id"))
        compose.waitForIdle()
        compose.onAllNodes(hasContentDescription("More options") and hasClickAction()).onFirst().assertExists()
        compose.onAllNodes(hasContentDescription("Messages") and hasClickAction()).onFirst().assertExists()
        compose.onAllNodes(hasContentDescription("Home") and isSelected()).assertCountEquals(0)
        phoneBack()
        tabOn("Home")
    }

    @Test fun createListFromHome() {
        // The bottom bar's + on Home opens its menu (owner, 16 November 2026: no "Create list" tiles any more): Add a
        // wish first, then the new lists. (Their forms aren't opened here: a blinking cursor never lets this pretend
        // phone settle.) Back closes the menu, Home stays.
        compose.onAllNodes(hasText("Create list", substring = false)).assertCountEquals(0)
        tap("Add wish")
        for (t in listOf("Add a wish", "Save wishes from any shop")) shows(t)
        phoneBack()
        compose.waitForIdle()
        tabOn("Home")
    }

    @Test fun plusInsideAListAddsAWish() {
        // Inside a list, + goes straight to Add a wish for that list; elsewhere it opens the menu (owner, 16 November
        // 2026). Read from the code (the wish form's cursor never lets this pretend phone settle).
        val src = java.io.File("src/main/java/com/wishlist/app/AppScreen.kt").readText()
        val at = src.indexOf("val onAList = route == Route.LIST")
        val block = src.substring(at, src.indexOf("} else a.plusMenu = true", at))
        org.junit.Assert.assertTrue(block.contains("if (onAList) {") && block.contains("a.addWish(Shared.active"))
        // addWish opens the form (AppModel.kt).
        val model = java.io.File("src/main/java/com/wishlist/app/AppModel.kt").readText()
        org.junit.Assert.assertTrue(model.contains("addFromMenu = fromMenu; adding = true }"))
        // Opened straight from a list: Add a wish without ← (only ✕); from the menu: ← back to it (2.319, PlusSheet.kt).
        val sheet = java.io.File("src/main/java/com/wishlist/app/PlusSheet.kt").readText()
        org.junit.Assert.assertTrue(sheet.contains("onBack = if (a.addFromMenu)") && sheet.contains("a.addWish(Repo.lastSaveTo, fromMenu = true)"))
    }

    @Test fun friendsListFromALinkBackHome() {
        // A list saved from a link (a notification about it opens it): its own screen, Back returns Home.
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread { Repo.addFriend(app, Friend("TESTCODE1", "Robin’s wishlist")) }
        send(open(MainActivity.OPEN_NOTE, "c:TESTCODE1"))
        compose.waitForIdle()
        compose.onAllNodes(hasContentDescription("More options") and hasClickAction()).onFirst().assertExists() // "Remove this list" is in ⋮ (2.317)
        noBar()
        phoneBack()
        tabOn("Home")
    }

    @Test fun priceChangesBackToWhereItWasOpened() {
        // "All price changes" (a wish's price page, or a notification) from the Messages tab.
        tap("Messages")
        tabOn("Messages")
        send(android.content.Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java).putExtra(MainActivity.OPEN_PRICES, true))
        shows("Price changes"); noBar()
        phoneBack()
        tabOn("Messages")
    }

    @Test fun aTabTappedTwiceOpensOnce() {
        // Tapping a tab again (also while it is still moving in, Motion.kt) must not stack it twice: one Back is Home.
        tap("Messages")
        tap("Messages")
        tabOn("Messages")
        phoneBack()
        tabOn("Home")
    }
}

/**
 * Its own class, so its own fresh process (build.gradle.kts, forkEvery): after the list's settings screen (its cover
 * photo part), Robolectric's pretend phone keeps Compose busy for the next check in the same process. Only seen on the
 * computer; each check class starts clean.
 */
class ListNavigationTest : NavigationBase() {
    @Test fun listSettingsBackToTheList() {
        // A notification about a wish on your own list opens that list; its ⚙ opens the list's settings.
        val id = Repo.mineIds.first()
        send(open(MainActivity.OPEN_NOTE, "m:$id"))
        tap("More options"); tap("List settings")
        // A sheet over the list since 17 November 2026 (owner); its X closes it (on a phone Back does too: the sheet's
        // own window gets it, which this pretend phone can't send). The calm form since 2.327.
        shows("Who can see it")
        compose.onAllNodes(hasContentDescription("Close") and hasClickAction()).onFirst().performClick()
        // The list again: its ⋮ is back, and Back from there goes Home.
        compose.waitForIdle()
        compose.onAllNodes(hasContentDescription("More options") and hasClickAction()).onFirst().assertExists()
        phoneBack()
        tabOn("Home")
    }
}

/**
 * Screens with a one-line top bar scroll (2.211, owner 15 November 2026: "nothing happens when I scroll on home",
 * Wishlist settings "can't scroll down anymore"): the collapsing title of other screens used up every swipe.
 */
class ScrollTest : NavigationBase() {
    private fun topOf(text: String) =
        compose.onAllNodes(hasText(text, substring = true), useUnmergedTree = true).onFirst().fetchSemanticsNode().boundsInRoot.top

    private fun swipeUpMoves(text: String) {
        compose.waitForIdle()
        val before = topOf(text)
        // The top window: a sheet (Wishlist settings, 17 November 2026) or the screen.
        compose.onAllNodes(androidx.compose.ui.test.isRoot()).onLast().performTouchInput { swipeUp(startY = bottom * 0.75f, endY = bottom * 0.25f) }
        compose.waitForIdle()
        org.junit.Assert.assertTrue("$text did not move: the page didn't scroll", topOf(text) < before - 20f)
    }

    @Test fun listSettingsScrolls() {
        val id = Repo.mineIds.first()
        // The calm form (2.327) fits a phone with little in it; a second list ("Delete this wishlist") and a long
        // description make it longer than the screen, as on a real phone.
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread { Repo.createMine(app, "Second list", "") }
        send(open(MainActivity.OPEN_NOTE, "m:$id"))
        tap("More options"); tap("List settings")
        shows("Wishlist settings")
        // A description of five lines (the most the field shows) adds the rest.
        compose.onAllNodes(androidx.compose.ui.test.hasSetTextAction())[1].performTextReplacement("Line one\nLine two\nLine three\nLine four\nLine five")
        swipeUpMoves("Description")
    }

    @Test fun homeScrolls() {
        // Enough on Home to scroll: a few lists.
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread { repeat(4) { i -> Repo.createMine(app, "List $i", "") } }
        swipeUpMoves("List 0")
    }
}

/** A long press on a wish starts selecting; ⋮ opens the wish's sheet (owner, 12 November 2026). */
class WishPressTest : NavigationBase() {
    /**
     * Owner, 27 November 2026: "a wish only gets selected when I lift my finger". The hold ticks it at once, while the
     * finger is still down; moving the finger afterwards drags it and takes the tick away.
     */
    @Test fun theHoldTicksAtOnceAndMovingDrags() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread {
            Repo.addMine(app, Wish(101, "https://example.com/a", "Glass teapot", "", "", 20.0, null, "EUR", "Home"))
            Repo.addMine(app, Wish(102, "https://example.com/b", "Wool jacket", "", "", 80.0, null, "EUR", "Home"))
        }
        send(open(MainActivity.OPEN_NOTE, "m:" + Repo.mineIds.first()))
        compose.waitForIdle()
        val card = compose.onAllNodes(hasText("Glass teapot", substring = true)).onFirst()
        card.performTouchInput { down(center) }
        // The finger stays down past the long-press time.
        compose.mainClock.advanceTimeBy(1200)
        compose.waitForIdle()
        shows("1 selected")
        card.performTouchInput { moveBy(androidx.compose.ui.geometry.Offset(0f, 200f)); moveBy(androidx.compose.ui.geometry.Offset(0f, 200f)) }
        compose.waitForIdle()
        compose.onAllNodes(hasText("1 selected")).assertCountEquals(0)
        card.performTouchInput { up() }
        compose.waitForIdle()
        compose.onAllNodes(hasText("1 selected")).assertCountEquals(0)
        // The other checks here start with their own wishes only.
        compose.runOnUiThread { listOf(101L, 102L).forEach { Repo.trash(app, it) } }
    }

    @Test fun longPressSelectsAndMoreOpensTheSheet() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread {
            Repo.addMine(app, Wish(1, "https://example.com/a", "Ceramic teapot", "", "", 20.0, null, "EUR", "Home"))
            Repo.addMine(app, Wish(2, "https://example.com/b", "Rain jacket", "", "", 80.0, null, "EUR", "Home"))
        }
        send(open(MainActivity.OPEN_NOTE, "m:" + Repo.mineIds.first()))
        compose.waitForIdle()
        compose.onAllNodes(hasText("Ceramic teapot", substring = true)).onFirst()
            .performTouchInput { longClick() }
        shows("1 selected")
        // The action bar takes the bottom bar's place (2.209): Move to… and Delete, no Home or + while selecting.
        compose.onAllNodes(hasText("Move or copy…") and hasClickAction()).onFirst().assertExists()
        compose.onAllNodes(hasText("Delete") and hasClickAction()).assertCountEquals(1)
        compose.onAllNodes(hasContentDescription("Add wish")).assertCountEquals(0)
        // The cards' own ⋮, share and bin are gone while selecting.
        compose.onAllNodes(hasContentDescription("More")).assertCountEquals(0)
        // A tap ticks another one.
        compose.onAllNodes(hasText("Rain jacket", substring = true)).onFirst().performClick()
        shows("2 selected")
        // Everything ticked: "Select all" goes.
        compose.onAllNodes(hasText("Select all")).assertCountEquals(0)
        // Back stops selecting.
        phoneBack()
        compose.waitForIdle()
        compose.onAllNodes(hasText("2 selected")).assertCountEquals(0)
        // ⋮ opens the sheet: the wish's name at the top, then its actions.
        compose.onAllNodes(hasContentDescription("More") and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        for (t in listOf("Mark as bought", "Mark as received", "Edit", "Share", "Move or copy…", "Private", "Price history")) shows(t)
    }
}

/**
 * A wishlist's ⋮ is a bottom sheet with Visibility as its own sheet; a long press on a wishlist does nothing (owner,
 * 15 November 2026). The wish form starts with the photo, then Top wish and Private, then the link.
 */
class WishlistSheetTest : NavigationBase() {
    @Test fun dotsOpenTheSheetAndVisibility() {
        compose.waitForIdle()
        // A long press opens nothing.
        compose.onAllNodes(hasText("My wishlist", substring = false)).onFirst().performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onAllNodes(hasText("Edit name")).assertCountEquals(0)
        // The ⋮: the sheet with its rows and the current Visibility under its name.
        compose.onAllNodes(hasContentDescription("More for", substring = true) and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        for (t in listOf("Share", "Edit name", "Privacy", "Delete wishlist")) shows(t)
        compose.onAllNodes(hasText("Visible to")).assertCountEquals(0)
        tap("Privacy")
        compose.waitForIdle()
        for (t in listOf("Only you", "Friends", "Anyone with the link")) shows(t)
    }

    /**
     * The form's order (design reset part 7, owner 4 December 2026; before, 16 November 2026: link, photo, chips, name and
     * price): the photo box with name, price and shop next to it, the one "Link or name" field, the paste chip, More
     * details, Save to and the button. No Love it (only the heart), no Category (the wish's ⋮), no Exactly this.
     */
}

/**
 * The Add a wish form's order (moved out of WishlistSheetTest on 7 December 2026: it only reads a file, and starting the
 * whole app for it let the app's start-up work race with it, which failed now and then on GitHub).
 */
class AddWishOrderTest {
    @Test fun formOrderLinkFirstWhenAdding() {
        val src = java.io.File("src/main/java/com/wishlist/app/AddWish.kt").readText()
        // Since 16 December 2026 (owner, after Giftful's form; docs/decisions/shopping.md): Link or name (when the link
        // isn't known), the photo row, Name, Price | Save to, size chips, Private, Edit's extras, the button.
        val order = listOf("tr(\"Link or name\")", "PasteButton {", "WishPhotoRow(", "NameField(", "PriceField(st, Modifier.weight(1f))", "SaveToField(", "SizeChips(", "PrivateRow(", "EditExtras(", "onClick = { saveNow() }")
        val at = order.map { src.indexOf(it) }
        org.junit.Assert.assertTrue("in the prototype's order: $at", at.all { it >= 0 } && at == at.sorted())
        for (gone in listOf("Love it", "CategoryField(", "Exactly this", "FormHeading(", "Product link", "AddMoreDetails(", "WishPreview("))
            org.junit.Assert.assertFalse(gone, src.contains(gone))
    }
}

// TopWishTest and AllWishesTest were retired on 17 November 2026: the owner dropped Home's "All your wishes" and
// "Loved" pages together with the chips that opened them (docs/decisions/screens.md).

/**
 * "I have it" (owner, 12 November 2026: it replaces Owned and Received), since 1 December 2026 "Mark as received". It
 * goes straight to Bought & received with no question: at once off
 * the list, the total down, "Moved to Bought & received" + Undo. "Mark as bought" asks what you paid first.
 */
class HaveItTest : NavigationBase() {
    @Test fun movesToReceivedGifts() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread {
            Repo.addMine(app, Wish(41, "https://example.com/v", "Vase", "", "", 25.0, null, "EUR", "Home"))
            Repo.addMine(app, Wish(42, "https://example.com/m", "Mug", "", "", 10.0, null, "EUR", "Home"))
        }
        org.junit.Assert.assertEquals("€35.00", totalValue(Repo.myWishes))
        send(open(MainActivity.OPEN_NOTE, "m:" + Repo.mineIds.first()))
        compose.waitForIdle()
        compose.onAllNodes(hasContentDescription("More") and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        tap("Mark as received")
        compose.waitForIdle()
        org.junit.Assert.assertTrue("no question", compose.onAllNodes(hasText("You have it!")).fetchSemanticsNodes().isEmpty())
        org.junit.Assert.assertEquals(1, Repo.myWishes.size)
        org.junit.Assert.assertTrue(Repo.myBin.any { it.recv > 0L })
        org.junit.Assert.assertEquals("the total went down", 1, Repo.myWishes.count { it.price != null })
        shows("Moved to Bought & received")
    }

    /**
     * "Mark as bought" (owner, 1 December 2026): "What did you pay?" with today's price filled in; cheaper than when
     * added, "Saved €65.00. Moved to Bought & received" with Undo (23 December 2026: no piggy bank any more).
     */
    @Test fun markAsBoughtSaysWhatYouSaved() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread { Repo.addMine(app, Wish(44, "https://example.com/p", "Perfume", "", "", 39.95, 104.95, "EUR", "")) }
        send(open(MainActivity.OPEN_NOTE, "m:" + Repo.mineIds.first()))
        compose.waitForIdle()
        compose.onAllNodes(hasContentDescription("More") and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        tap("Mark as bought")
        // A pop-up with a text field never "settles" here (its cursor keeps blinking), so the clock is moved by hand.
        compose.mainClock.autoAdvance = false
        fun step() { repeat(5) { compose.mainClock.advanceTimeBy(100); org.robolectric.shadows.ShadowLooper.idleMainLooper() } }
        fun there(t: String) = org.junit.Assert.assertTrue(t, compose.onAllNodes(hasText(t)).fetchSemanticsNodes().isNotEmpty())
        step(); there("What did you pay?")
        // Today's price is filled in.
        there("39.95")
        compose.onAllNodes(hasText("Save") and hasClickAction()).onFirst().performClick()
        step(); there("Saved €65.00. Moved to Bought & received"); there("Undo")
        org.junit.Assert.assertEquals(39.95, Repo.myBin.single { it.id == 44L }.paid!!, 0.0)
        org.junit.Assert.assertEquals(money(65.0, "EUR"), savedTotal(Repo.myBin))
        compose.onAllNodes(hasText("Undo") and hasClickAction()).onFirst().performClick()
        step()
        org.junit.Assert.assertTrue("back on its list", Repo.myWishes.any { it.id == 44L && it.paid == null })
        // Off the list again: these checks share the test phone's lists.
        compose.runOnUiThread { Repo.receive(app, Repo.openMine, setOf(44L)) }
    }

    /** With animations on too the wish leaves at once: no "Got it!" stamp any more (owner, 23 December 2026). */
    @Test fun leavesAtOnceWithoutAStamp() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        android.provider.Settings.Global.putFloat(app.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val lamp = Wish(43, "https://example.com/l", "Lamp", "", "", 30.0, null, "EUR", "Home")
        compose.runOnUiThread { Repo.addMine(app, lamp); ReceivedFlow.receive(app, lamp) }
        org.junit.Assert.assertTrue(Repo.myWishes.none { it.id == 43L })
        org.junit.Assert.assertEquals(listOf(43L), ReceivedFlow.moved!!.ids)
        compose.runOnUiThread { ReceivedFlow.undo(app) }
        org.junit.Assert.assertTrue(Repo.myWishes.any { it.id == 43L })
        compose.runOnUiThread { Repo.receive(app, Repo.openMine, setOf(43L)) }
        val main = java.io.File("src/main/java/com/wishlist/app").walk().filter { it.extension == "kt" }.joinToString { it.readText() }
        for (gone in listOf("StampOverlay(", "PiggyIcon(", "PiggyDialog(")) org.junit.Assert.assertFalse(gone, main.contains(gone))
        org.junit.Assert.assertTrue("the golden padlock stays", main.contains("fun RestingPadlock("))
    }
}

