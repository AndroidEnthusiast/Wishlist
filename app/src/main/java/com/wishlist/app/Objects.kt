package com.wishlist.app

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/*
 * The app's little real object (owner, 24 November 2026; docs/decisions/look.md): the golden padlock (Padlock.kt), when
 * you reserve a gift and at rest on the empty page of Gifts I reserved. The price tag (25 November), the "Got it!" stamp
 * and the pink piggy bank (both 23 December 2026) were taken out again by the owner.
 */

/** Berry, the app's own colour, as ink: lighter in dark mode so it reads on a dark card. */
@Composable
internal fun berryInk(): Color = if (LocalLook.current.dark) Color(0xFFF0739F) else Color(0xFFB0245A)

/** The padlock on an empty page, inside the 80 dp soft circle of [EmptyState]. */
@Composable
fun RestingPadlock() = Padlock(1f, Modifier.size(46.dp))
