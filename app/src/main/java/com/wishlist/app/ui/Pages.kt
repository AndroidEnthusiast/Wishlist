package com.wishlist.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.wishlist.app.AppState
import com.wishlist.app.FriendScreen
import com.wishlist.app.Friends
import com.wishlist.app.FriendsScreen
import com.wishlist.app.MessagesScreen
import com.wishlist.app.Motion
import com.wishlist.app.MovingLayer
import com.wishlist.app.NotificationsScreen
import com.wishlist.app.ProfileScreen
import com.wishlist.app.RecoveryKeyDialog
import com.wishlist.app.Repo
import com.wishlist.app.ReservedScreen
import com.wishlist.app.Route
import com.wishlist.app.SettingsScreen
import com.wishlist.app.Shared
import com.wishlist.app.ShopTabScreen
import com.wishlist.app.openOnTop

/** The recovery key's page. */
internal const val RECOVERY = "recovery"

/** A page with its own background, so it can slide over the one it came from. */
@Composable
internal fun Page(content: @Composable () -> Unit) = Box(Modifier.fillMaxSize().backdrop(ink)) { content() }

/** Every page of the app (Nav.kt names them). */
internal fun NavGraphBuilder.pages(a: AppState, snack: SnackbarHostState, kind: State<Motion.Kind>) {
    fun page(route: String, content: @Composable (androidx.navigation.NavBackStackEntry) -> Unit) =
        composable(route) { e -> MovingLayer(kind.value) { Page { content(e) } } }
    val nav = a.nav
    page(Route.MAIN) { HomePage(a) }
    page(Route.LIST) { e ->
        val listKey = e.arguments?.getString("key").orEmpty()
        val here = remember(listKey) { a.openList(listKey) }
        if (!here) LaunchedEffect(listKey) { a.goHome() } else key(Shared.active, Repo.openMine) { ListPage(a, snack) }
    }
    page(Route.MESSAGES) { MessagesPage(a, snack) }
    page(Route.SHOPS) { ShopsPage(a, snack) }
    page(Route.FRIENDS) { FriendsPage(a, snack) }
    page(Route.GROUP) { e ->
        val id = e.arguments?.getString("id").orEmpty()
        key(id) { GroupPage(a, id, snack) { nav.popBackStack() } }
    }
    page(Route.EXCHANGES) { ExchangePage(a, snack) { if (!nav.popBackStack()) a.goHome() } }
    page(Route.PROFILE) { ProfilePage(a, snack) { nav.popBackStack() } }
    page(Route.SETTINGS) { SettingsPages(a, snack) { nav.popBackStack() } }
    page(RECOVERY) { KeyPage(a, snack) { nav.popBackStack() } }
    page(Route.BIN) { BinPage(a, snack) { nav.popBackStack() } }
    page(Route.NOTES) { NotesPage(a, snack) { nav.popBackStack() } }
    page(Route.RECEIVED) { BoughtPage(snack) { nav.popBackStack() } }
    page(Route.RESERVED) { GiftsPage(a, snack) { nav.popBackStack() } }
    page(Route.FRIEND) { e ->
        val code = e.arguments?.getString("code").orEmpty()
        val fr = Repo.friends.firstOrNull { it.code == code }
        if (fr == null) LaunchedEffect(code) { nav.popBackStack() }
else key(code) { LinkPage(fr, snack) { nav.popBackStack() } }
    }
}
