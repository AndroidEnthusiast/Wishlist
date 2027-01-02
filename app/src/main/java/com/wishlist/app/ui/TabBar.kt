package com.wishlist.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wishlist.app.homeBounce
import com.wishlist.app.motionHome
import com.wishlist.app.tr

/** How much room a tab's page leaves at its end, so nothing stays hidden under the bar. */
val UnderBar = 118.dp

/** The floating bar: Home, Messages, +, Shops and Friends. Pages scroll away under it. */
@Composable
fun TabBar(current: String, messagesDot: Boolean, friendsDot: Boolean, modifier: Modifier = Modifier, onTab: (String) -> Unit, onAdd: () -> Unit) {
    val k = ink
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        Fade(Modifier.height(112.dp))
        Row(
            Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 16.dp).then(if (k.chaos) Modifier.rotate(-0.8f) else Modifier)
                .block(k, RoundedCornerShape(if (k.chaos) 20.dp else 30.dp), if (k.chaos) k.card else k.soft, 5.dp).height(60.dp).padding(horizontal = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Tab(Icons.home, tr("Home"), current == "home", Modifier.motionHome().homeBounce()) { onTab("home") }
            Tab(Icons.chat, tr("Messages"), current == "messages", dot = messagesDot) { onTab("messages") }
            Box(
                Modifier.size(48.dp).then(if (k.chaos) Modifier.block(k, RoundedCornerShape(14.dp), k.button, 3.dp) else Modifier.clip(CircleShape).background(k.tint))
                    .tap(onTap = onAdd).semantics { contentDescription = tr("Add") }, contentAlignment = Alignment.Center
            ) { Pic(Icons.plus, size = 24.dp, tint = if (k.chaos) k.onButton else k.accent) }
            Tab(Icons.shop, tr("Shops"), current == "shops") { onTab("shops") }
            Tab(Icons.people, tr("Friends"), current == "friends", dot = friendsDot) { onTab("friends") }
        }
    }
}

@Composable
private fun Tab(g: Glyph, label: String, on: Boolean, modifier: Modifier = Modifier, dot: Boolean = false, onTap: () -> Unit) {
    val k = ink
    Box(
        modifier.size(48.dp).clip(CircleShape).tap(role = Role.Tab, onTap = onTap).semantics { contentDescription = if (dot) "$label, " + tr("something new") else label; selected = on },
        contentAlignment = Alignment.Center
    ) {
        Pic(g, size = 23.dp, tint = if (on) k.ink else k.ink.copy(alpha = 0.72f), filled = on)
        if (dot) Box(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 9.dp).size(9.dp).clip(CircleShape).background(if (k.chaos) Loud.hot else k.accent))
    }
}

/** The page fades out under what floats at the bottom (the calm style only). */
@Composable
fun Fade(modifier: Modifier = Modifier) {
    val k = ink
    if (!k.chaos) Box(modifier.fillMaxWidth().background(Brush.verticalGradient(0f to k.page.copy(alpha = 0f), 0.62f to k.page)))
}
