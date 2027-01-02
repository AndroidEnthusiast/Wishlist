package com.wishlist.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.wishlist.app.ShopCatalog
import com.wishlist.app.ShopIcons
import com.wishlist.app.Wish
import com.wishlist.app.host
import com.wishlist.app.label
import com.wishlist.app.tr

/** The shop's name as people know it ("IKEA"), or its address ("yest.com"). */
internal fun shopName(c: Context, url: String): String { val h = host(url); return ShopCatalog.byHost(c, h)?.name ?: h }

/** The shop's logo on a white tile; its first letter when there is none. */
@Composable
internal fun ShopMark(url: String, size: Dp = 24.dp, corner: Dp = 7.dp) {
    val ctx = LocalContext.current
    val k = ink
    val h = host(url)
    val shop = remember(h, ShopCatalog.version) { ShopCatalog.byHost(ctx, h) }
    val file = remember(shop?.id, ShopCatalog.version) { shop?.let { ShopCatalog.logoFile(ctx, it.id) } }
    var broken by remember(h) { mutableStateOf(h.isBlank()) }
    Box(Modifier.size(size).clip(RoundedCornerShape(corner)).background(Color.White).then(if (k.chaos) Modifier.edge(k, corner) else Modifier), contentAlignment = Alignment.Center) {
        if (broken) Words(shopName(ctx, url).take(1).uppercase(), size = size.value * 0.5f, weight = W7, color = Color(0xFF191918), line = 1f)
        else AsyncImage(file ?: ShopIcons.google(h), null, Modifier.fillMaxSize().padding(if (file != null) 0.dp else size * 0.1f), contentScale = if (file != null) ContentScale.Crop else ContentScale.Fit, onError = { broken = true })
    }
}

private fun Modifier.edge(k: Ink, corner: Dp) = this.then(Modifier.block(k, RoundedCornerShape(corner), Color.White, 0.dp, 2.dp))

/** A wish in one line: its photo, name and price, on top of a sheet about it. */
@Composable
internal fun WishLine(w: Wish, modifier: Modifier = Modifier) =
    Row(modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Thumb(w, 58.dp, 62.dp, 16.dp)
        Column(Modifier.weight(1f)) { Name(w.label, size = 16.5f); PriceWords(w) }
    }

/**
 * Opens a shop's page over the app, with a ✕ that brings you back to the wish. It is the phone's own browser, so you are
 * signed in where you always are and every shop works. False when the phone can't open it.
 */
internal fun openShop(c: Context, url: String, page: Color): Boolean = try {
    c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).putExtras(Bundle().apply {
        putBinder("android.support.customtabs.extra.SESSION", null)
        putInt("android.support.customtabs.extra.TOOLBAR_COLOR", page.toArgb())
        putInt("android.support.customtabs.extra.TITLE_VISIBILITY", 1)
    }))
    true
} catch (e: android.content.ActivityNotFoundException) { false }
