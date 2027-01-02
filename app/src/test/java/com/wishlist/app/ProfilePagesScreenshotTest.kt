package com.wishlist.app

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.activity.compose.setContent
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Gifts I reserved and Received gifts (owner, 22 November 2026: they had their own small header and Android's own back
 * button; now the app's frame with the big title like every screen), in both styles, light, dark and large text,
 * checked by the layout inspector. Pictures in app/build/outputs/roborazzi/pages_*.png; only with -Pwl.screens.
 */
class ProfilePagesScreenshotTest : NavigationBase() {
    private fun each(name: String, styles: List<String> = listOf("quiet", "chaos"), content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        for (st in styles) for (m in listOf("light", "dark", "big")) {
            compose.runOnUiThread { compose.activity.setContent {} }
            repeat(4) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
            compose.runOnUiThread { compose.activity.setContent {
                val look = lookFor(st, "blue", if (m == "big") "light" else m)
                val d = androidx.compose.ui.platform.LocalDensity.current
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, if (m == "big") 1.3f else d.fontScale)
                ) { LookTheme(look) { content() } }
            } }
            repeat(8) { compose.mainClock.advanceTimeBy(200); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
            val path = "build/outputs/roborazzi/pages_${name}_${st}_$m.png"
            compose.guard(path); captureScreenRoboImage(path)
        }
    }

    @Test fun reserved() = each("reserved") { ReservedForStyle() }

    // Reservations run out (2.335): the app's own question with its three answers above the gifts, and a "Bought" gift.
    @Test fun reservedAutoAsk() {
        compose.activity.getSharedPreferences("wishlist", 0).edit()
            .putString("fres_GDT2", """{"1":"Wireless headphones","2":"Wool blanket"}""").putString("fresn_GDT2", "Sam’s wishlist")
            .putString("resb_GDT2", "2").commit()
        Cloud.pretendServer = { fn, _ ->
            when (fn) {
                "wl_ask_mine" -> """[{"ask":5,"code":"GDT2","item":1,"title":"Wireless headphones","list":"Birthday","owner":"Sam","gift":false,"auto":true,"until":"${java.time.Instant.now().plusSeconds(6L * 24 * 3600 + 3600)}"}]"""
                "wl_get_reservations" -> """[{"id":1,"mine":true},{"id":2,"mine":true}]"""
                else -> "[]"
            }
        }
        each("reserved_auto") { ReservedForStyle() }
        Cloud.pretendServer = null
        compose.activity.getSharedPreferences("wishlist", 0).edit().remove("fres_GDT2").remove("fresn_GDT2").remove("resb_GDT2").commit()
    }

    // Sold out (2.333) and Price drop for givers (2.334): a grey "Sold out" and a red "Now €X, was €Y" line.
    @Test fun reservedNews() {
        compose.activity.getSharedPreferences("wishlist", 0).edit()
            .putString("fres_GDT1", """{"1":"Wireless headphones with a very long name indeed","2":"Wool blanket","3":"Socks"}""")
            .putString("fresn_GDT1", "Sam’s wishlist").putString("fress_GDT1", "2")
            .putString("fresp_GDT1", """{"1":[74.99,89.99,"EUR"],"3":[12.5,12.5,"EUR"]}""").commit()
        each("reserved_news") { ReservedForStyle() }
        compose.activity.getSharedPreferences("wishlist", 0).edit().remove("fres_GDT1").remove("fresn_GDT1").remove("fress_GDT1").remove("fresp_GDT1").commit()
    }

    @Test fun received() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread {
            Repo.addMine(app, Wish(81, "https://example.com/j", "Mackinaw Wool G9", "", "", 470.0, null, "EUR", ""))
            Repo.addMine(app, Wish(82, "https://example.com/s", "Barbour ICELOCH TAILORED TARTAN shirt", "", "", 99.0, null, "EUR", ""))
            Repo.receive(app, Repo.openMine, setOf(81L))
            Repo.receive(app, Repo.openMine, setOf(82L), paid = 79.0)
        }
        each("received") {
            if (LocalLook.current.design == "quiet") ReceivedScreen(onClose = {}) else com.wishlist.app.old.ReceivedScreen(onClose = {})
        }
    }

    // The Shopping list (owner, 6 December 2026): Quiet only. Three shops, two wishes ticked at Amazon; then ordering.
    @Test fun shopping() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread {
            Repo.addMine(app, Wish(91, "https://www.amazon.nl/dp/B01", "Wireless headphones with a very long name that wraps", "", "", 89.0, 99.0, "EUR", ""))
            Repo.addMine(app, Wish(92, "https://amzn.to/abc", "Book light", "", "", 12.5, null, "EUR", "", qty = 2))
            Repo.addMine(app, Wish(93, "https://www.amazon.nl/dp/B02", "Phone case", "", "", null, null, "EUR", ""))
            Repo.addMine(app, Wish(94, "https://www.bol.com/nl/p/1", "Board game", "", "", 34.99, null, "EUR", ""))
            Repo.addMine(app, Wish(95, "", "Concert tickets", "", "", 60.0, null, "GBP", ""))
        }
        val st = ShoppingState(app, null)
        compose.runOnUiThread { st.load(); st.toggle(91); st.toggle(92) }
        each("shopping", listOf("quiet")) { ShoppingPage(st, androidx.compose.material3.SnackbarHostState()) {} }
        ShoppingList.writeOrder(app, ShoppingList.Order("amazon.nl", listOf(91, 92), 1, listOf(91, 92)))
        compose.runOnUiThread { st.load() }
        each("shopping_order", listOf("quiet")) { ShoppingPage(st, androidx.compose.material3.SnackbarHostState()) {} }
        ShoppingList.writeOrder(app, ShoppingList.Order("amazon.nl", listOf(91, 92), 2, listOf(91, 92)))
        compose.runOnUiThread { st.load() }
        each("shopping_done", listOf("quiet")) { ShoppingPage(st, androidx.compose.material3.SnackbarHostState()) {} }
        ShoppingList.writeOrder(app, null)
        compose.runOnUiThread { Repo.updateMine(app, Repo.openMine) { ws -> ws.filter { it.id !in 91L..95L } } }
    }

    // The profile, what opens from your picture, and the recovery key page: pictures of today for the design book.
    @Test fun profile() {
        compose.runOnUiThread { Shared.lastName = "Sam" }
        each("profile", listOf("quiet")) { ProfileMain(androidx.compose.material3.SnackbarHostState()) {} }
        each("safe", listOf("quiet")) { KeepSafePage(androidx.compose.material3.SnackbarHostState()) {} }
        each("account", listOf("quiet")) { AccountSheet({}, {}, {}, {}, {}, {}) }
    }

    // App settings, its notification switches and the theme: pictures of today for the design book.
    @Test fun settings() {
        each("settings", listOf("quiet")) { SettingsScreen(androidx.compose.material3.SnackbarHostState()) }
        each("setnotes", listOf("quiet")) {
            androidx.compose.material3.Surface(androidx.compose.ui.Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(16.dp)) { NotificationsPage() }
            }
        }
        each("theme", listOf("quiet")) { ThemerScreen {} }
    }

    // The Bin (D3 big round, owner 5 December 2026: "Restore on the row, tap for more"); Gen Z chaos keeps its page.
    @Test fun bin() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread {
            Repo.addMine(app, Wish(83, "https://example.com/t", "Ceramic teapot with a long name", "", "", 34.95, null, "EUR", ""))
            Repo.addMine(app, Wish(84, "https://example.com/u", "Socks", "", "", 12.5, null, "EUR", ""))
            Repo.trash(app, 83L); Repo.trash(app, 84L)
        }
        each("bin") {
            if (LocalLook.current.design == "quiet") BinScreen(androidx.compose.material3.SnackbarHostState())
            else com.wishlist.app.old.BinScreen(androidx.compose.material3.SnackbarHostState())
        }
    }

    // Notifications (D3 big round, owner 5 December 2026): one white group in Quiet; Gen Z chaos keeps its page.
    @Test fun notifications() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread {
            Notifications.add(app, "gift_gone", "f:FRIENDC1", "Mugler Fragrances ALIEN", wishId = 92)
            Notifications.add(app, "target", "m:mine", "Board game", wishId = 5, amount = 39.95, extra = "EUR")
            Notifications.add(app, "birthday", "", "Sam", amount = 3.0)
            Notifications.add(app, "friend_req", "", "Alex")
        }
        each("notifications") {
            if (LocalLook.current.design == "quiet") NotificationsScreen(androidx.compose.material3.SnackbarHostState()) {}
            else com.wishlist.app.old.NotificationsScreen(androidx.compose.material3.SnackbarHostState()) {}
        }
    }

    /** The Friends tab (big round): requests, sent requests, friends and lists from links, each in a white group. */
    @Test fun friends() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread {
            app.getSharedPreferences("wishlist", android.content.Context.MODE_PRIVATE).edit()
                .putString("pf_id", "me1").putString("pf_token", "tok").commit()
            Shared.lastName = "Sam"
            Cloud.pretendServer = { _, _ -> "null" }
            val lists = listOf(FriendList("L1", "Birthday", 3), FriendList("L2", "Mexico", 2))
            Friends.pretend(FriendsState(
                "ABCD2345",
                listOf(Person("p1", "Magdalena", 0, lists = lists, birthday = "07-12"), Person("p2", "Jorai with a very long name indeed", 0, lists = lists.take(1)), Person("p3", "Noor", 0)),
                listOf(Person("p4", "Alex", 0)), listOf(Person("p5", "Kim", 0))
            ))
        }
        each("friends") {
            if (LocalLook.current.design == "quiet") FriendsHome(androidx.compose.material3.SnackbarHostState(), {}, {})
            else com.wishlist.app.old.FriendsHome(androidx.compose.material3.SnackbarHostState(), {}, {})
        }
        Cloud.pretendServer = null
    }

    // They keep the app's own top bar and buttons (docs/STYLE.md "Screen titles", "Use the app's own parts"). Gifts I
    // reserved has the shared screen top since 2.328 (Quiet; ReservedLookTest); Gen Z chaos keeps its copy.
    @Test fun theyUseTheAppsOwnTopBar() {
        val dir = File("src/main/java/com/wishlist/app")
        for (f in listOf("old/Reserved.kt", "old/Reminders.kt")) {
            val t = File(dir, f).readText()
            assertTrue("$f: the app's TopAppBar", "TopAppBar(" in t && "ScreenTitle(" in t)
            assertTrue("$f: Android's own IconButton", "androidx.compose.material3.IconButton" !in t)
        }
        for (f in listOf("Reserved.kt", "Reminders.kt")) assertTrue("androidx.compose.material3.IconButton" !in File(dir, f).readText())
    }
}

/** Gifts I reserved as the app draws it in the style shown: Quiet's page, or Gen Z chaos's 2.312 copy (old/). */
@androidx.compose.runtime.Composable
fun ReservedForStyle() {
    if (LocalLook.current.design == "quiet") ReservedScreen(onClose = {}, onOpen = {})
    else com.wishlist.app.old.ReservedScreen(onClose = {}, onOpen = {})
}
