package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler

/**
 * Opens a shop link and says so when nothing can open it (owner, 6 December 2026, the experience review: "Open in
 * shop" on a phone without a browser did nothing at all). Used where a card, the photo viewer, the price page or a
 * chat's wish card opens a link.
 */
class ShopLinks(private val ui: UriHandler, private val c: Context) {
    fun openUri(url: String) {
        try {
            ui.openUri(url)
        } catch (e: Exception) {
            // Android says "no app for this" as IllegalArgumentException (ActivityNotFound inside); anything else too.
            Crash.report(e)
            toast(c, tr("Couldn’t open the shop. Is there a browser on this phone?"))
        }
    }
}

@Composable
fun rememberShopLinks(): ShopLinks {
    val ui = LocalUriHandler.current
    val c = LocalContext.current
    return remember(ui, c) { ShopLinks(ui, c) }
}
