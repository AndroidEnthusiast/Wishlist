package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue

/*
 * Screenshot to wish (owner, 20 November 2026; docs/decisions/screenshots.md): the screens. What they show and do is
 * ShotsState (ShotsModel.kt). The photo editor and Add a wish are the app's own, with "2 of 5" and Skip added.
 */

/** "m:…" for one of your own lists, "s:…" for a shared one, from a "Save to" key. */
internal fun routeOfSaveKey(key: String): String = MyLists.idOfSaveKey(key)?.let { "m:$it" } ?: "s:$key"
