package com.wishlist.app

import android.content.Intent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Test

/**
 * Every way into the app from outside (ROADMAP S1.3, Deep.kt): each kind of tapped notification, each kind of link and
 * something shared into the app opens the right screen, and Back leads Home. The checks run offline (Cloud.kt), so a
 * screen that needs the server shows its "couldn't reach" state, which is enough to see the right one opened.
 */
class EntryTest : NavigationBase() {
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Test fun notificationsBundle() {
        tap("Friends")
        send(Intent(app, MainActivity::class.java).putExtra(MainActivity.OPEN_NOTES, true))
        shows("Notifications"); noBar()
        phoneBack()
        tabOn("Friends")
    }

    @Test fun severalPriceDrops() {
        // Several price drops at once open Notifications, where they are one line.
        send(Intent(app, MainActivity::class.java).putExtra(MainActivity.OPEN_PRICES, true))
        shows("Notifications"); noBar()
        phoneBack()
        tabOn("Home")
    }


    @Test fun friendRequest() {
        tap("Shops")
        send(Intent(app, MainActivity::class.java).putExtra(MainActivity.OPEN_FRIENDS, true))
        tabOn("Friends")
        phoneBack()
        tabOn("Home")
    }

    @Test fun aFriendsNotificationOpensFriends() {
        send(open(MainActivity.OPEN_FRIEND, "someone"))
        compose.waitForIdle()
        // Friends, at that person (unknown here: Friends shows its own page); Back leads Home in one or two steps.
        compose.onAllNodes(hasText("Friends", substring = false)).onFirst().assertExists()
        phoneBack(); compose.waitForIdle()
        if (compose.onAllNodes(hasContentDescription("Home") and androidx.compose.ui.test.isSelected()).fetchSemanticsNodes().isEmpty()) phoneBack()
        tabOn("Home")
    }

    @Test fun messageOpensTheChat() {
        send(open(MainActivity.OPEN_CHAT, "someone"))
        // An open conversation: no bottom bar. Back: the conversations, then Home.
        noBar()
        phoneBack()
        tabOn("Messages")
        phoneBack()
        tabOn("Home")
    }

    @Test fun reservedGiftGoneOpensTheList() {
        compose.runOnUiThread { Repo.addFriend(app, Friend("TESTCODE2", "Robin’s wishlist")) }
        send(open(MainActivity.FRIEND_CODE, "TESTCODE2"))
        compose.onAllNodes(hasContentDescription("More options") and hasClickAction()).onFirst().assertExists() // "Remove this list" is in ⋮ (2.317)
        phoneBack()
        tabOn("Home")
    }

    @Test fun reservedGiftInTheBin() {
        tap("Messages")
        send(Intent(app, MainActivity::class.java).putExtra(MainActivity.BIN_CODE, "TESTCODE3").putExtra(MainActivity.BIN_ID, 5L))
        shows("Bin"); noBar()
        phoneBack()
        // The bin closes what was open before (as before 2.162): Home.
        tabOn("Home")
    }

    @Test fun groupAndExchangeInvitations() {
        // Not on this phone: the join sheet, which can't reach the server here, says so and has a way on.
        send(open(MainActivity.OPEN_GROUP, "unknown-group"))
        cantReach()
        send(open(MainActivity.OPEN_EXCHANGE, "unknown-exchange"))
        cantReach()
        tabOn("Home")
    }

    private fun cantReach() {
        shows("Couldn’t open the invitation"); shows("Try again")
        phoneBack()
        compose.waitForIdle()
        org.junit.Assert.assertEquals("Back closes it", 0, count("Couldn’t open the invitation"))
    }


    @Test fun friendLinkAsksForAFriendRequest() {
        // Read on its own (deepOf): "Send Robin a friend request?" opens with the keyboard, which never settles on the
        // computer's pretend phone. Opening it is one line in App.go (Friends tab + Places.addCode).
        val i = link("wishlist://friend?f=ABC234&n=Robin")
        org.junit.Assert.assertEquals(Deep.FriendLink("ABC234", "Robin"), deepOf(i))
        // Handled once: taken off the Intent, so turning the phone doesn't open it again.
        org.junit.Assert.assertNull(deepOf(i))
        org.junit.Assert.assertEquals(
            Deep.FriendLink("ABC234", "Robin"), deepOf(link("https://androidenthusiast.github.io/Wishlist/friend/?f=ABC234&n=Robin"))
        )
    }

    @Test fun aSharedWishlistsLinkShowsTheInvitation() {
        send(link("https://androidenthusiast.github.io/Wishlist/?j=ABCDEFGHJKLMNPQRSTUV"))
        cantReach()
    }


    @Test fun aGroupsLinkShowsTheInvitation() {
        send(link("https://androidenthusiast.github.io/Wishlist/group/?g=ABCDEFGHJKLMNPQRSTUV"))
        cantReach()
    }


    @Test fun anExchangesLinkShowsTheInvitation() {
        send(link("https://androidenthusiast.github.io/Wishlist/exchange/?x=ABCDEFGHJKLMNPQRSTUV"))
        cantReach()
    }


    @Test fun aListComesBackAfterAndroidClosedTheApp() {
        // The list on screen is named in its route. Another list became "open" in the app's memory (as when Android
        // closes the app in the background and only the screen is restored); rebuilding the screen opens the right one.
        val first = Repo.mineIds.first()
        send(open(MainActivity.OPEN_NOTE, "m:$first"))
        compose.runOnUiThread {
            val other = Repo.createMine(app, "Second list", "")
            Repo.openMine(app, other)
        }
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        org.junit.Assert.assertEquals(first, Repo.openMine)
        compose.onAllNodes(hasContentDescription("More options") and hasClickAction()).onFirst().assertExists()
        // A list that is no longer on this phone isn't opened.
        org.junit.Assert.assertFalse(openListOf(app, "s:NOTHERE1"))
        org.junit.Assert.assertFalse(openListOf(app, "m:not-here"))
    }

    /**
     * Android closing the app in the background (ROADMAP R9): the screen is rebuilt from what Android kept, but the
     * app's memory starts empty. Here the memory is emptied while the old screen goes away, then the screen is rebuilt.
     */
    private fun androidClosesTheApp(forget: () -> Unit) {
        val cb = object : android.app.Application.ActivityLifecycleCallbacks {
            override fun onActivityDestroyed(a: android.app.Activity) { forget() }
            override fun onActivityCreated(a: android.app.Activity, b: android.os.Bundle?) {}
            override fun onActivityStarted(a: android.app.Activity) {}
            override fun onActivityResumed(a: android.app.Activity) {}
            override fun onActivityPaused(a: android.app.Activity) {}
            override fun onActivityStopped(a: android.app.Activity) {}
            override fun onActivitySaveInstanceState(a: android.app.Activity, b: android.os.Bundle) {}
        }
        app.registerActivityLifecycleCallbacks(cb)
        try { compose.activityRule.scenario.recreate() } finally { app.unregisterActivityLifecycleCallbacks(cb) }
        compose.waitForIdle()
    }

    @Test fun aListsSettingsComeBackForThatList() {
        val second = Repo.createMine(app, "Second list", "")
        send(open(MainActivity.OPEN_NOTE, "m:$second"))
        compose.onAllNodes(hasContentDescription("More options") and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        compose.onAllNodes(hasText("Wishlist settings") and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        // In the app's memory another list is open again (as after Android closed it); only the settings are rebuilt.
        androidClosesTheApp { Repo.openMine(app, Repo.mineIds.first()) }
        org.junit.Assert.assertEquals("the settings belong to the list they were opened from", second, Repo.openMine)
    }

    @Test fun anOpenChatComesBack() {
        send(open(MainActivity.OPEN_CHAT, "someone"))
        noBar()
        // The open chat lives in the screen's Places now (2.193): only what Android kept brings it back.
        androidClosesTheApp { ChatOnScreen.peer = null }
        org.junit.Assert.assertEquals("someone", ChatOnScreen.peer)
        noBar()
        phoneBack()
        tabOn("Messages")
    }

    @Test fun keptPlacesComeBackWhole() {
        // What Android keeps of Places (a friend's page, the chat it came from, an exchange, Home's page, a friend
        // link) comes back as it was; an odd id (a tab, a line break) is kept as it is.
        val p = Places().apply {
            chat = "a\tb"; person = "friend-1"; friendPage = "wishes"; fromChat = "friend-1"
            addCode = "CODE1234"; addName = "Sam"; exchange = "gx-1"; homePage = "top"
        }
        val kept = with(Places.Saver) { androidx.compose.runtime.saveable.SaverScope { true }.save(p) }!!
        val back = Places.Saver.restore(kept)!!
        org.junit.Assert.assertEquals(
            listOf("a\tb", "friend-1", "wishes", "friend-1", "CODE1234", "Sam", "gx-1", "top"),
            listOf(back.chat, back.person, back.friendPage, back.fromChat, back.addCode, back.addName, back.exchange, back.homePage)
        )
        // A friend's page without the friend is not kept on its own.
        val lone = Places.Saver.restore(listOf(null, null, "wishes", null, null, "", null, null, null))!!
        org.junit.Assert.assertNull(lone.friendPage)
    }

    @Test fun rotatingKeepsTheScreen() {
        fromProfile("App settings")
        shows("App settings")
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        shows("App settings")
        phoneBack(); compose.waitForIdle(); phoneBack()
        tabOn("Home")
        compose.onAllNodes(hasText("App settings", substring = false)).assertCountEquals(0)
    }
}

/** Something shared into the app, read on its own (deepOf); the forms open with the keyboard (see above). */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class ShareEntryTest {
    @Test fun sharedTextBecomesTheRightPlace() {
        fun send(t: String) = deepOf(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t))
        org.junit.Assert.assertEquals(Deep.AddLink("https://www.example.com/p/teapot-123"), send("Look https://www.example.com/p/teapot-123"))
        org.junit.Assert.assertEquals(Deep.Invite("ABCDEFGHJKLMNPQRSTUV"), send("Join us https://androidenthusiast.github.io/Wishlist/?j=ABCDEFGHJKLMNPQRSTUV"))
        org.junit.Assert.assertEquals(Deep.GroupLink("ABCDEFGHJKLMNPQRSTUV"), send("https://androidenthusiast.github.io/Wishlist/group/?g=ABCDEFGHJKLMNPQRSTUV"))
        org.junit.Assert.assertNull(send("just some words"))
    }

    // Screenshot to wish (owner, 20 November 2026): one picture with its link, or several (at most 10, no link).
    @Test fun sharedPicturesBecomeShots() {
        val one = Intent(Intent.ACTION_SEND).setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, android.net.Uri.parse("content://media/1"))
            .putExtra(Intent.EXTRA_TEXT, "Look at this https://www.example.com/p/teapot-123")
        org.junit.Assert.assertEquals(Deep.Shots(listOf("content://media/1"), "https://www.example.com/p/teapot-123"), deepOf(one))
        org.junit.Assert.assertNull("handled once", deepOf(one))
        val plain = Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, android.net.Uri.parse("content://media/2"))
        org.junit.Assert.assertEquals(Deep.Shots(listOf("content://media/2")), deepOf(plain))
        val uris = ArrayList((1..12).map { android.net.Uri.parse("content://media/s$it") })
        val many = Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            .putExtra(Intent.EXTRA_TEXT, "https://www.example.com/p/x")
        val d = deepOf(many) as Deep.Shots
        org.junit.Assert.assertEquals(10, d.pictures.size)
        org.junit.Assert.assertTrue(d.more)
        // Owner, 30 November 2026: the link comes along with several pictures too (it goes on the first wish).
        org.junit.Assert.assertEquals("the link comes along", "https://www.example.com/p/x", d.link)
        org.junit.Assert.assertNull("no picture: not a screenshot", deepOf(Intent(Intent.ACTION_SEND).setType("image/png")))
    }
}
