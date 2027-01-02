package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/*
 * Home's list blocks (split out of Hub.kt in the rebuild, owner 18 November 2026): a list as a block with its
 * photo collage, name and count, the grid two per row, section titles, and the order lists were opened in.
 */

/** "1 wish" / "3 wishes", the line under a list's name on its block. */
fun wishesLabel(n: Int): String = if (n == 1) tr("1 wish") else tr("%d wishes", n)
