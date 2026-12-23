package com.wishlist.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/*
 * Home's top (design reset, part 4; owner 4 December 2026, docs/decisions/design-reset.md): under the wordmark one grey
 * line "8 wishes · €388.39" with the level's small tag at its right end, under your photo (a tap opens the levels page;
 * since 7 December 2026 the level counts what you saved, home-and-kinds.md last section), then the tabs as
 * plain words with an underline that glides to the chosen one; the row scrolls sideways when they don't fit.
 */

/** The wishes Home counts: on your own lists, not in the bin, not received; a wish on two lists counts once. */
internal fun homeWishes(lists: List<MineData>): List<Wish> =
    lists.flatMap { it.wishes }.filter { it.bin == 0L && it.recv == 0L }.distinctBy { it.id }
