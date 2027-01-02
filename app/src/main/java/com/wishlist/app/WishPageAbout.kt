package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** What the wish page shows under "About this product": the shop's description, or null for none. */
fun aboutText(w: Wish): String? = w.about.trim().takeIf { it.isNotEmpty() }
