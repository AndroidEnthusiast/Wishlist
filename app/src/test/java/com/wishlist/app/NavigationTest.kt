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

    /** Your profile (your picture on Home) → one of its pages. */
    protected fun fromProfile(item: String) {
        tap("Your profile")
        tap(item)
    }

    /** One of your own wishlists, opened as from a notification. */
    protected fun openList(id: String = Repo.mineIds.first()) {
        send(open(MainActivity.OPEN_NOTE, "m:$id"))
        if (compose.mainClock.autoAdvance) compose.waitForIdle()
    }

    /** A wishlist is on screen: its ⋮ is there. */
    protected fun aListIsOpen() = compose.onAllNodes(hasContentDescription("More options") and hasClickAction()).onFirst().assertExists()

    protected fun count(text: String) = compose.onAllNodes(hasText(text)).fetchSemanticsNodes().size

    /** Moves the clock by hand, for what never settles by itself (a text field's cursor, a menu unfolding). */
    protected fun step(n: Int = 8) = repeat(n) { Thread.sleep(20); compose.mainClock.advanceTimeBy(150); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
}

class NavigationTest : NavigationBase() {
    @Test fun appSettingsBackToYourProfile() {
        tabOn("Home")
        fromProfile("App settings")
        shows("App settings"); shows("Notifications"); noBar()
        phoneBack()
        shows("Edit profile"); noBar()
        phoneBack()
        tabOn("Home")
    }

    @Test fun everythingOfYoursIsOnYourProfile() {
        for (p in listOf("Bin", "Bought and received")) {
            fromProfile(p)
            shows(p); noBar()
            tap("Back")
            phoneBack()
            tabOn("Home")
        }
    }

    @Test fun bellOpensNotificationsAndBackReturns() {
        tabOn("Home")
        tap("Notifications")
        shows("Notifications"); noBar()
        phoneBack()
        tabOn("Home")
    }

    @Test fun aNotificationOverAnotherPageGoesBackHome() {
        // A page opened from a notification takes the place of the page that was on top.
        fromProfile("App settings")
        shows("App settings")
        send(android.content.Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java).putExtra(MainActivity.OPEN_NOTES, true))
        shows("Notifications")
        phoneBack()
        tabOn("Home")
    }

    @Test fun backOnATabGoesHome() {
        // Owner, 8 November 2026: Back on a tab's first page goes Home, also when a list was open before.
        openList(); aListIsOpen()
        phoneBack()
        tap("Messages")
        tabOn("Messages")
        tap("Shops")
        tabOn("Shops")
        phoneBack()
        tabOn("Home")
    }

    @Test fun aWishlistCoversTheWholeScreen() {
        // The overhaul (1 January 2027): the floating bar shows on the four tabs only; Back goes Home.
        openList(); aListIsOpen(); noBar()
        phoneBack()
        tabOn("Home")
    }

    @Test fun plusOffersEveryNewThing() {
        tap("Add")
        for (t in listOf("New wishlist", "New wishlist group", "New gift exchange")) shows(t)
        phoneBack()
        compose.waitForIdle()
        tabOn("Home")
    }

    @Test fun plusInsideAWishlistAddsToThatWishlist() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        var second = ""
        compose.runOnUiThread { second = Repo.createMine(app, "Second list", "") }
        openList(second)
        org.junit.Assert.assertEquals(second, Repo.openMine)
        compose.mainClock.autoAdvance = false
        compose.onAllNodes(hasText("Add a wish") and hasClickAction()).onFirst().performClick()
        step()
        compose.onAllNodes(androidx.compose.ui.test.hasSetTextAction()).onFirst().performTextReplacement("Mug"); step()
        compose.onAllNodes(hasText("Next") and hasClickAction()).onFirst().performClick(); step()
        org.junit.Assert.assertTrue("the wish goes to the wishlist you are on", compose.onAllNodes(hasText("Second list", substring = true) and hasText("Wishlist", substring = true)).fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun friendsListFromALinkBackHome() {
        // A list saved from a link (a notification about it opens it): its own screen, Back returns Home.
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread { Repo.addFriend(app, Friend("TESTCODE1", "Robin’s wishlist")) }
        send(open(MainActivity.OPEN_NOTE, "c:TESTCODE1"))
        compose.waitForIdle()
        aListIsOpen(); noBar()
        phoneBack()
        tabOn("Home")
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

/** Its own class, so its own fresh process (build.gradle.kts, forkEvery). A wishlist's settings are a sheet over it. */
class ListNavigationTest : NavigationBase() {
    @Test fun wishlistSettingsBackToTheWishlist() {
        openList()
        compose.mainClock.autoAdvance = false
        compose.onAllNodes(hasContentDescription("More options") and hasClickAction()).onFirst().performClick(); step()
        compose.onAllNodes(hasText("Wishlist settings") and hasClickAction()).onFirst().performClick(); step()
        org.junit.Assert.assertTrue(count("Who can see this wishlist") > 0)
        phoneBack(); step()
        org.junit.Assert.assertEquals(0, count("Who can see this wishlist"))
        aListIsOpen()
        phoneBack(); step()
        compose.onAllNodes(hasContentDescription("Home") and isSelected()).onFirst().assertExists()
    }
}

/** Home scrolls (2.211, owner 15 November 2026: "nothing happens when I scroll on home"). */
class ScrollTest : NavigationBase() {
    private fun topOf(text: String) =
        compose.onAllNodes(hasText(text, substring = true), useUnmergedTree = true).onFirst().fetchSemanticsNode().boundsInRoot.top

    @Test fun homeScrolls() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread { repeat(9) { i -> Repo.createMine(app, "List $i", "") } }
        compose.waitForIdle()
        val before = topOf("List 0")
        compose.onAllNodes(androidx.compose.ui.test.isRoot()).onLast().performTouchInput { swipeUp(startY = bottom * 0.75f, endY = bottom * 0.25f) }
        compose.waitForIdle()
        val left = compose.onAllNodes(hasText("List 0", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
        org.junit.Assert.assertTrue("the page didn't scroll", left.isEmpty() || topOf("List 0") < before - 20f)
    }
}

/** Holding a wish, its menu, and selecting (the overhaul, 1 January 2027). */
class WishPressTest : NavigationBase() {
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val got get() = Repo.myBin.any { it.id == 201L && it.recv > 0L }

    private fun start() {
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread {
            listOf(Wish(201, "https://example.com/a", "Ceramic teapot", "", "", 39.95, 104.95, "EUR", ""), Wish(202, "https://example.com/b", "Rain jacket", "", "", 80.0, null, "EUR", ""))
                .forEach { w -> Repo.dropFromBin(app, setOf(w.id)); if (Repo.myWishes.any { it.id == w.id }) Repo.replaceMine(app, w) else Repo.addMine(app, w) }
        }
        openList(); step()
    }
    private fun press(text: String, hold: Boolean = false) {
        val n = compose.onAllNodes((hasText(text, substring = true) or hasContentDescription(text)) and hasClickAction()).onFirst()
        if (hold) n.performTouchInput { longClick(durationMillis = 700) } else n.performClick()
        step()
    }

    @Test fun holdingAWishUnfoldsItsMenuAndATapOutsideClosesIt() {
        start()
        press("Ceramic teapot", hold = true)
        for (t in listOf("Edit", "Share", "Move or copy", "Delete")) org.junit.Assert.assertTrue(t, count(t) > 0)
        phoneBack(); step()
        org.junit.Assert.assertEquals(0, count("Move or copy"))
        org.junit.Assert.assertEquals("nothing happened to it", 2, Repo.myWishes.count { it.id in setOf(201L, 202L) })
    }

    @Test fun deletingIsAtOnceWithUndo() {
        start()
        press("Ceramic teapot", hold = true); press("Delete")
        org.junit.Assert.assertTrue(Repo.myWishes.none { it.id == 201L })
        press("Undo")
        org.junit.Assert.assertTrue(Repo.myWishes.any { it.id == 201L })
    }

    @Test fun selectingSeveral() {
        start()
        press("More options"); press("Select wishes")
        org.junit.Assert.assertTrue(count("Tap the wishes you want") > 0)
        press("Ceramic teapot"); org.junit.Assert.assertTrue(count("1 selected") > 0)
        press("Rain jacket"); org.junit.Assert.assertTrue(count("2 selected") > 0)
        for (t in listOf("Bought or received", "Move", "Copy", "Delete")) org.junit.Assert.assertTrue(t, count(t) > 0)
        phoneBack(); step()
        org.junit.Assert.assertEquals("Back stops selecting", 0, count("2 selected"))
        aListIsOpen()
    }

    /** Copying keeps the wish on both wishlists; what it was about stays as it is. */
    @Test fun copyingKeepsTheWishOnBoth() {
        start()
        val name = "Household ${System.nanoTime()}"
        compose.runOnUiThread { val was = Repo.openMine; Repo.createMine(app, name, ""); Repo.openMine(app, was) }
        step()
        press("Ceramic teapot", hold = true); press("Move or copy"); press("Copy"); press(name)
        val there = Repo.mineIds.first { Repo.mineName(it) == name }
        org.junit.Assert.assertTrue("copied there", Repo.mine(app, there).wishes.any { it.label == "Ceramic teapot" })
        org.junit.Assert.assertTrue("still here", Repo.myWishes.any { it.id == 201L })
    }

    /** "Change the order": tap a wish to send it to the top; saved with Done, and then it is your own order. */
    @Test fun yourOwnOrder() {
        start()
        press("Newest first"); press("Change the order")
        compose.onAllNodes(hasContentDescription("Ceramic teapot, number", substring = true) and hasClickAction()).onFirst().performClick(); step()
        press("Move to the top"); press("Done")
        val order = ListOrder.order(app, ListOrder.openKey())
        org.junit.Assert.assertEquals(ListOrder.MINE, ListOrder.sortFor(app, ListOrder.openKey()))
        org.junit.Assert.assertEquals(201L, order.first())
    }

    /** One choice, then how you got it (owner, 1 January 2027: "I got it" was poor copy). */
    @Test fun aGiftGoesToBoughtAndReceived() {
        start()
        press("Ceramic teapot", hold = true); press("Mark as bought or received"); press("It was a gift")
        org.junit.Assert.assertTrue(got)
        org.junit.Assert.assertNull("nothing was paid", Repo.myBin.single { it.id == 201L }.paid)
        press("Undo")
        org.junit.Assert.assertTrue("back on its wishlist", Repo.myWishes.any { it.id == 201L } && !got)
    }

    @Test fun whatYouPaidAndSaved() {
        start()
        press("Ceramic teapot", hold = true); press("Mark as bought or received"); press("I bought it")
        org.junit.Assert.assertTrue("today’s price is filled in", count("39.95") > 0)
        press("Save")
        org.junit.Assert.assertEquals(39.95, Repo.myBin.single { it.id == 201L }.paid!!, 0.0)
        org.junit.Assert.assertTrue("what you saved", compose.onAllNodes(hasText("65.00", substring = true)).fetchSemanticsNodes().isNotEmpty())
    }
}
