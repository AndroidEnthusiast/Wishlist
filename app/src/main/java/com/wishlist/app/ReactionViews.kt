package com.wishlist.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/* Reactions on wishes (see Reactions.kt): loading them, the row under a wish and the emoji picker. What a tap changes
 * is ReactionBarState (ReactionModel.kt). */

/** Shows and loads the reactions of list [code] while it is on screen (every 30 seconds). */
@Composable
fun ReactionsLoader(code: String?) {
    val ctx = LocalContext.current
    LaunchedEffect(code) {
        if (code.isNullOrEmpty()) return@LaunchedEffect
        while (true) {
            Reactions.load(ctx, code)
            delay(30000)
        }
    }
}
