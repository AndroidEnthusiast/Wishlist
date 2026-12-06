package com.wishlist.app.old

// Gen Z chaos's "Gifts I reserved", word for word as before the design reset's version (owner, 5 December 2026: chaos
// stays the 2.312 app; Chaos.kt). The parts below are named explicitly so chaos keeps drawing exactly what it showed.
import com.wishlist.app.*
import com.wishlist.app.AskBlock
import com.wishlist.app.ReservedGifts
import com.wishlist.app.ReservedGroup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** The "Gifts I reserved" page (profile sheet): a route (Nav.kt, 2.156), ← or Back returns to where it was opened. */
@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
fun ReservedScreen(onClose: () -> Unit, onOpen: (ReservedGroup) -> Unit) {
    val go = LocalGo.current
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var groups by remember { mutableStateOf(ReservedGifts.remembered(ctx)) }
    var loading by remember { mutableStateOf(true) }
    // "Still buying …?" questions about your reservations wait at the top (owner, 7 November 2026; Asks.kt).
    var asks by remember { mutableStateOf(Asks.waiting) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(tick) {
        asks = try { Asks.refresh() } catch (e: Exception) { Asks.waiting }
        groups = ReservedGifts.load(ctx)
        loading = false
    }
    // The app's own frame and top bar (owner, 22 November 2026): the big title that shrinks as you scroll, like every
    // screen; it had its own small header before.
    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                title = { ScreenTitle(tr("Gifts I reserved")) },
                navigationIcon = { IconButton(onClick = onClose) { Icon(AppIcons.ArrowBack, tr("Back")) } },
                actions = { if (loading) CircularProgressIndicator(Modifier.padding(end = 16.dp).size(20.dp), strokeWidth = 2.dp) },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = cs.background)
            )
        }
    ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
                asks.forEach { a ->
                    androidx.compose.runtime.key(a.ask) {
                        AskBlock(a) { msg ->
                            android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_LONG).show()
                            asks = asks.filter { it.ask != a.ask }
                            tick++
                        }
                    }
                }
                // Every empty page says what to do next (owner, 7 November 2026).
                if (groups.isEmpty() && asks.isEmpty() && !loading) {
                    EmptyState(
                        AppIcons.Gift,
                        tr("Nothing reserved yet. Open a friend’s wishlist, tap Reserve on a gift you’ll buy, and it shows here. They never see who reserved it."),
                        tr("Go to Friends"), { onClose(); go(Deep.FriendsAsLeft) },
                        // An open padlock: nothing locked yet (owner, 24 November 2026; Objects.kt).
                        art = { RestingPadlock() }
                    )
                }
                groups.forEach { g ->
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(RoundedCornerShape(16.dp))
                            .clickable { onOpen(g) }.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (g.gift) AppIcons.Gift else AppIcons.Favorite, null, tint = cs.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                g.name.ifBlank { tr("A friend’s wishlist") }, style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        // Each gift with its photo (owner, 25 November 2026: "people don't remember or read text").
                        g.items.forEach { it ->
                            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                WishThumb(Wish(it.id, "", it.title, "", it.image, null, null, "", ""), 56.dp)
                                Column(Modifier.padding(start = 12.dp)) {
                                    Text(it.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    // Sold out (6 December 2026; owner: Gen Z chaos too).
                                    // "I bought it" (2.335): only you see it.
                                    if (it.bought) Text(tr("Bought"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    else if (it.sold) Text(tr("Sold out"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    // Price drop for givers (2.334; owner: both styles).
                                    else it.drop?.let { d -> Text(d, style = MaterialTheme.typography.bodySmall.number(LocalLook.current), color = LocalLook.current.drop) }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
    }
}

