package com.wishlist.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/** Tells the app that wishes are being selected, so its bottom bar steps aside for the [SelectionBar]. */
@Composable
fun SelectingFlag(selecting: Boolean) {
    val places = LocalPlaces.current
    DisposableEffect(selecting) {
        places.selecting = selecting
        onDispose { places.selecting = false }
    }
}
