package com.wishlist.app.old

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wishlist.app.*

/*
 * Chaos keeps 2.312 (owner): the round spinners the calm style replaced with words and grey shapes
 * (owner, 5 December 2026: "Words change, button dims").
 */

/** A small round spinner while a move runs (it can take a moment online). */
@Composable
fun MoveBusy(modifier: Modifier = Modifier) {
    if (MoveFlow.busy) CircularProgressIndicator(modifier.size(20.dp), strokeWidth = 2.dp)
}

/** A page waiting: one spinner in the middle. */
@Composable
fun BigSpinner() {
    Box(Modifier.fillMaxWidth().padding(48.dp), Alignment.Center) { CircularProgressIndicator() }
}
