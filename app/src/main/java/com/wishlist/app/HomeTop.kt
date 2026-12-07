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

/**
 * "8 wishes · €388.39"; only the count when nothing has a price; "No wishes yet" when there are none. [saved]: what you
 * saved on wishes you bought (savedTotal), at the end once above 0 ("· saved €65", owner 6 December 2026).
 */
internal fun homeLine(all: List<Wish>, saved: String? = null): String {
    val tail = saved?.let { " · " + tr("saved %s", it) }.orEmpty()
    if (all.isEmpty()) return tr("No wishes yet") + tail
    val count = if (all.size == 1) tr("1 wish") else tr("%d wishes", all.size)
    if (homeSums(all).isEmpty()) return count + tail
    return "$count · ${homeTotal(all)}$tail"
}

/** The grey line and the level's tag; the whole line opens the levels page (owner, 27 November 2026: serendipity). */
@Composable
internal fun HomeLine(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val go = LocalGo.current
    val cs = MaterialTheme.colorScheme
    val mine = remember(Repo.mineVersion, Repo.myWishes, Repo.mineIds) { Repo.allMine(ctx) }
    val all = remember(mine) { homeWishes(mine) }
    // The level counts what you saved (owner, 7 December 2026; ValueLevels.ofSaved), the same number as "saved €…".
    val level = remember(Repo.myBin) { ValueLevels.ofSaved(Repo.myBin) }
    // Reaching Iconic unlocks its prize (Iconic.kt).
    LaunchedEffect(level) { Iconic.seen(ctx, level, savedSums(Repo.myBin).firstOrNull()?.first.orEmpty()) }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .clickable(onClickLabel = tr("Levels"), role = Role.Button) { go(Deep.Levels) }
            .heightIn(min = 40.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val saved = remember(Repo.myBin) { savedTotal(Repo.myBin) }
        // The words on the left, the badge at the right end, under your photo (owner, 7 December 2026).
        Text(homeLine(all, saved), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
        if (level != null) ValueLevelTag(level, small = true, modifier = Modifier.padding(bottom = 4.dp))
    }
}
