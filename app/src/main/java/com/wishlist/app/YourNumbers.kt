package com.wishlist.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/*
 * Your numbers behind your photo (owner, 23 December 2026, docs/decisions/design-reset.md "A softer app"): how many
 * wishes, what they cost together, what you saved, and your level's tag. Until 2.365 a grey line on top of Home.
 */

/**
 * The numbers with the small word under each: "4 wishes", "€762.00 total" (not when nothing has a price), "€30.00
 * saved" (once above 0; [savedTotal]).
 */
internal fun yourNumbers(all: List<Wish>, saved: String?): List<Pair<String, String>> = listOfNotNull(
    all.size.toString() to if (all.size == 1) tr("wish") else tr("wishes"),
    if (homeSums(all).isEmpty()) null else homeTotal(all) to tr("total"),
    saved?.let { it to tr("saved") }
)

/** The row under your name; a tap opens the levels page ([onLevels]), as the line on Home did. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun YourNumbers(onLevels: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val all = remember(Repo.mineVersion, Repo.myWishes, Repo.mineIds) { homeWishes(Repo.allMine(ctx)) }
    // The level counts what you saved (owner, 7 December 2026; ValueLevels.ofSaved), the same number as "saved".
    val level = remember(Repo.myBin) { ValueLevels.ofSaved(Repo.myBin) }
    val saved = remember(Repo.myBin) { savedTotal(Repo.myBin) }
    // They wrap to a second line when they don't fit (large text, several currencies): never cut off.
    FlowRow(
        modifier.fillMaxWidth().clickable(onClickLabel = tr("Levels"), role = Role.Button, onClick = onLevels)
            .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        for ((n, word) in yourNumbers(all, saved)) Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(n, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            Text(word, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        if (level != null) ValueLevelTag(level, small = true, modifier = Modifier.align(Alignment.CenterVertically))
    }
}

/** Reaching Iconic unlocks its prize (Iconic.kt): watched from Home, so it shows as soon as you get there. */
@Composable
internal fun WatchIconic() {
    val ctx = LocalContext.current
    val level = remember(Repo.myBin) { ValueLevels.ofSaved(Repo.myBin) }
    LaunchedEffect(level) { Iconic.seen(ctx, level, savedSums(Repo.myBin).firstOrNull()?.first.orEmpty()) }
}
