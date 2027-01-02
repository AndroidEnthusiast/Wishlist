package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The overhaul's switch (owner, 2 January 2027: "Build it", in one go): off until every screen of the new app (the
 * package `ui`) works, so unfinished work never reaches a phone. docs/decisions/build.md says how far it is.
 */
object NewApp {
    var on by mutableStateOf(false)
}
