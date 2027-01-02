package com.wishlist.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wishlist.app.AppState
import com.wishlist.app.Chat
import com.wishlist.app.Deep
import com.wishlist.app.DeleteFlow
import com.wishlist.app.FlightLayer
import com.wishlist.app.Friends
import com.wishlist.app.LocalAppSnack
import com.wishlist.app.LocalBarSpace
import com.wishlist.app.LocalCardMotion
import com.wishlist.app.LocalGo
import com.wishlist.app.LocalPlaces
import com.wishlist.app.LocalWishPage
import com.wishlist.app.Motion
import com.wishlist.app.Places
import com.wishlist.app.Repo
import com.wishlist.app.Route
import com.wishlist.app.Shared
import com.wishlist.app.WishPageHost
import com.wishlist.app.WishPageModel
import com.wishlist.app.openTab
import com.wishlist.app.rememberAppSaved
import com.wishlist.app.rememberCardMotion

/**
 * The app's frame: the pages (Nav.kt's routes), the floating bar over the four tabs, what lies over a page (Layers.kt)
 * and messages. Which page or sheet is open is in [AppState]; where you are inside a tab is in [Places].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun App(deep: Deep?, onDeepUsed: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val nav = rememberNavController()
    val places = rememberSaveable(saver = Places.Saver) { Places() }
    val entry = nav.currentBackStackEntryAsState().value
    val route = entry?.destination?.route
    val saved = rememberAppSaved()
    val a = remember { AppState(ctx, nav, places, snack, scope, saved) }
    val goNow = rememberUpdatedState<(Deep) -> Unit> { a.go(it) }
    val go = remember { { d: Deep -> goNow.value(d) } }
    LaunchedEffect(deep) { deep?.let { a.go(it); onDeepUsed() } }
    LaunchedEffect(Unit) { a.startUp() }

    val motion = rememberCardMotion()
    DisposableEffect(motion) {
        DeleteFlow.leave = { ids, then -> motion.leave(ids, then) }
        onDispose { DeleteFlow.leave = { _, then -> then() } }
    }
    val wishPage = remember { WishPageModel { id -> motion.bounds[id] } }
    val here = "${entry?.id}|${Shared.active}|${Repo.openMine}"
    wishPage.route = here
    LaunchedEffect(here) { if (wishPage.open.let { it != null && it.route != here }) wishPage.dismiss() }

    // The bar shows on the four tabs themselves; anything opened from them covers the whole screen.
    val tab = if (route == null || route == Route.MAIN) "home" else route.takeIf { it in Route.tabs }
    val deeper = (tab == Route.MESSAGES && places.chat != null) || (tab == Route.FRIENDS && (places.person != null || places.friendList != null))
    val bar = tab != null && !deeper && !WindowInsets.isImeVisible && wishPage.open == null
    val navKind = remember { mutableStateOf(Motion.Kind.THROUGH) }
    fun kind(from: String?, to: String?) = Motion.routeKind(from, to).also { if (navKind.value != it) navKind.value = it }
    val layers = remember { Layers() }
    val online = rememberOnline()
    CompositionLocalProvider(
        LocalGo provides go, LocalPlaces provides places, LocalCardMotion provides motion, LocalWishPage provides wishPage,
        LocalAppSnack provides snack, LocalBarSpace provides 0.dp, LocalOnline provides online, LocalApp provides a
    ) {
        Box(Modifier.fillMaxSize().backdrop(ink)) {
            LayerHost(layers) {
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
                    if (!online) OfflineLine()
                    Box(Modifier.weight(1f)) {
                        NavHost(
                            nav, Route.MAIN, Modifier.fillMaxSize().imePadding(),
                            enterTransition = { Motion.enter(kind(initialState.destination.route, targetState.destination.route)) },
                            exitTransition = { Motion.exit(kind(initialState.destination.route, targetState.destination.route)) },
                            popEnterTransition = { Motion.enter(kind(initialState.destination.route, targetState.destination.route)) },
                            popExitTransition = { Motion.exit(kind(initialState.destination.route, targetState.destination.route)) }
                        ) { pages(a, snack, navKind) }
                        WishPageHost(wishPage, snack)
                        androidx.compose.animation.AnimatedVisibility(
                            bar, Modifier.align(Alignment.BottomCenter), fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 3 }, fadeOut(tween(110)) + slideOutVertically(tween(160)) { it / 3 }
                        ) {
                            TabBar(tab ?: "", Chat.unreadTotal > 0, Friends.waiting > 0, onTab = { t ->
                                when (t) {
                                    "home" -> a.goHome()
                                    "messages" -> { places.chat = null; nav.openTab(Route.MESSAGES) }
                                    "shops" -> nav.openTab(Route.SHOPS)
                                    else -> { places.resetFriends(); nav.openTab(Route.FRIENDS) }
                                }
                            }) { a.plusMenu = true }
                        }
                    }
                }
                Popups(a, snack, go)
            }
            Toasts(snack, Modifier.align(Alignment.BottomCenter).imePadding().windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 76.dp))
            FlightLayer(motion)
        }
    }
}

/** What is open in the app, for the pages and sheets of this package. */
internal val LocalApp = androidx.compose.runtime.staticCompositionLocalOf<AppState> { error("no app") }
