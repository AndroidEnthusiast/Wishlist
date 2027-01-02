package com.wishlist.app.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wishlist.app.SwipeAway
import com.wishlist.app.isOnline
import com.wishlist.app.tr
import com.wishlist.app.undoBarStays
import kotlinx.coroutines.delay

/* Messages at the bottom ("3 wishes moved to the bin · Undo") and the line that says you're offline. */

/** One message at a time, above everything; a swipe takes it away. */
@Composable
fun Toasts(state: SnackbarHostState, modifier: Modifier = Modifier) = SnackbarHost(state, modifier) { data ->
    val k = ink
    val button = data.visuals.actionLabel
    LaunchedEffect(data) { delay(undoBarStays(button != null)); data.dismiss() }
    val up = remember(data) { Animatable(0f) }
    LaunchedEffect(data) { up.animateTo(1f, tween(320, easing = rise)) }
    Box(Modifier.fillMaxWidth().graphicsLayer { translationY = 20.dp.toPx() * (1f - up.value); alpha = up.value }, contentAlignment = Alignment.Center) {
        SwipeAway(data, onGone = { data.dismiss() }) {
            val shape = RoundedCornerShape(if (k.chaos) 14.dp else 22.dp)
            val on = if (k.chaos) k.ink else k.page
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 8.dp).widthIn(max = 480.dp).then(if (k.chaos) Modifier.rotate(-1.2f) else Modifier)
                    .block(k, shape, if (k.chaos) k.card else k.ink, 5.dp).semantics { liveRegion = LiveRegionMode.Polite }
                    .heightIn(min = 48.dp).padding(start = 18.dp, end = if (button == null) 18.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Words(data.visuals.message, Modifier.weight(1f, fill = false).padding(vertical = 10.dp), size = 14.5f, weight = W6, color = on, line = 1.3f)
                if (button != null) Box(Modifier.clip(RoundedCornerShape(18.dp)).tap { data.performAction() }.heightIn(min = 48.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Words(button, size = 14.5f, weight = W7, color = if (k.chaos) k.ink else if (k.dark) Color(0xFF0957D0) else Color(0xFF8DB8FF))
                }
            }
        }
    }
}

/** Whether the phone has internet right now; changes by itself. */
val LocalOnline = compositionLocalOf { true }

@Composable
fun rememberOnline(): Boolean {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(isOnline(ctx)) }
    DisposableEffect(Unit) {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { on = true }
            override fun onLost(network: Network) { on = isOnline(ctx) }
        }
        try { cm?.registerDefaultNetworkCallback(cb) } catch (_: RuntimeException) { }
        onDispose { try { cm?.unregisterNetworkCallback(cb) } catch (_: RuntimeException) { } }
    }
    return on
}

/** "You're offline" at the top of every page (owner, 2 January 2027); a tap says what still works. */
@Composable
fun OfflineLine() {
    val k = ink
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().background(if (k.chaos) Loud.sun else k.soft).tap(label = tr("What still works"), sink = false) { open = true }.heightIn(min = 48.dp).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        val c = if (k.chaos) Loud.ink else k.ink
        Pic(Icons.offline, size = 18.dp, tint = c)
        Words(tr("You’re offline"), size = 14.5f, weight = W6, color = c)
    }
    if (open) Sheet({ open = false }, tr("You’re offline")) { st ->
        Name(tr("You can still"), Modifier.padding(top = 4.dp, bottom = 4.dp))
        listOf(tr("See your wishlists"), tr("Add and change your own wishes"), tr("Write messages")).forEach {
            Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pic(Icons.check, size = 20.dp, tint = k.good); Words(it)
            }
        }
        Small(tr("Everything is sent when you’re connected again."), Modifier.padding(top = 4.dp), size = 15f)
        Name(tr("You need internet to"), Modifier.padding(top = 18.dp, bottom = 4.dp))
        Small(tr("Reserve a gift, change a shared wishlist, open a shop or see new prices."), size = 15f)
        var still by remember { mutableStateOf(false) }
        val ctx = LocalContext.current
        if (still) Small(tr("You’re still offline."), Modifier.padding(top = 14.dp).semantics { liveRegion = LiveRegionMode.Polite }, size = 15f, color = k.danger)
        BigButton(tr("Try again"), Modifier.padding(top = 20.dp)) { if (isOnline(ctx)) st.close() else still = true }
    }
}
