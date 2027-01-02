package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/*
 * App settings' state holder (the rebuild, owner 19 November 2026; MAP "How a screen is built"): everything a switch
 * or a choice in App settings changes. The pages (ui/SettingsPage.kt) only draw; the settings themselves
 * are kept by Show (which notifications come), Repo (price alerts) and CurrencyChoice.
 */
@Stable
internal class SettingsModel(private val ctx: Context) {
    /** A switch kept by Show: "nt_req", "nt_msg", "nt_react", "nt_stock", "nt_giver". */
    fun setShown(key: String, on: Boolean) = Show.set(ctx, key, on)
    fun setPriceDrops(on: Boolean) = Repo.setNotifyDrops(ctx, on)
    /** The currency for new wishes ("" = automatic). */
    fun setCurrency(cur: String) = CurrencyChoice.set(ctx, cur)
}

/** App settings' state holder, one per page. */
@Composable
internal fun rememberSettings(): SettingsModel {
    val ctx = LocalContext.current
    return remember { SettingsModel(ctx) }
}
