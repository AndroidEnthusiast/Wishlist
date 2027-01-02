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
import com.wishlist.app.BinScreen
import com.wishlist.app.ExchangesScreen
import com.wishlist.app.FriendScreen
import com.wishlist.app.Friends
import com.wishlist.app.FriendsScreen
import com.wishlist.app.GroupScreen
import com.wishlist.app.MessagesScreen
import com.wishlist.app.Motion
import com.wishlist.app.MovingLayer
import com.wishlist.app.NotificationsScreen
import com.wishlist.app.ProfileScreen
import com.wishlist.app.ReceivedScreen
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
    page(Route.MESSAGES) { BackHandler { a.goHome() }; MessagesScreen(snack, onProfile = { nav.openOnTop(Route.PROFILE) }) }
    page(Route.SHOPS) {
        BackHandler { a.goHome() }
        ShopTabScreen(snack, onProfile = { nav.openOnTop(Route.PROFILE) }, onFound = { u, m -> a.addTarget = null; a.prefillMeta = m; a.fromShop = true; a.prefill = u; a.adding = true })
    }
    page(Route.FRIENDS) { BackHandler { a.goHome() }; FriendsScreen(snack, onProfile = { nav.openOnTop(Route.PROFILE) }, onOpenLink = { nav.openOnTop(Route.friend(it)) }) }
    page(Route.GROUP) { e ->
        val id = e.arguments?.getString("id").orEmpty()
        key(id) { GroupScreen(id, snack, onBack = { nav.popBackStack() }, onOpenMine = { a.openMine(it) }) }
    }
    page(Route.EXCHANGES) { ExchangesScreen(snack, onOpenMine = { a.openMine(it) }, onNew = { a.newExchange = true }) }
    page(Route.PROFILE) { ProfileScreen(snack) }
    page(Route.SETTINGS) { SettingsScreen(snack) }
    page(RECOVERY) { RecoveryKeyDialog { nav.popBackStack() } }
    page(Route.BIN) { BinScreen(snack) }
    page(Route.NOTES) { NotificationsScreen(snack) { key -> a.openNote(key) } }
    page(Route.RECEIVED) { ReceivedScreen { nav.popBackStack() } }
    page(Route.RESERVED) {
        ReservedScreen(onClose = { nav.popBackStack() }) { g ->
            nav.popBackStack(Route.MAIN, false)
            if (!g.gift) a.openListByCode(g.code) else if (Shared.lists.any { it.code == g.code }) a.openGroup(g.code)
        }
    }
    page(Route.FRIEND) { e ->
        val code = e.arguments?.getString("code").orEmpty()
        val fr = Repo.friends.firstOrNull { it.code == code }
        if (fr == null) LaunchedEffect(code) { nav.popBackStack() }
        else key(code) { FriendScreen(fr, snack, onRemoved = { nav.popBackStack() }, chatWith = Friends.state?.friends?.firstOrNull { p -> p.lists.any { it.code == code } }?.id) }
    }
}
