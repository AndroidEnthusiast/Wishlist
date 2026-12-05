package com.wishlist.app.old

// Gen Z chaos's copy, word for word as before the design reset's version (owner, 5 December 2026: chaos stays the
// 2.312 app; Chaos.kt, docs/decisions/design-reset.md). Only the screens are copied; their data stays shared.
import com.wishlist.app.*

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * The levels page (owner, 27 November 2026, from a preview), opened by tapping your Total value with its level on Home
 * or a list: your level, your total with how far to the next level, and the four levels with their start and a
 * one-liner. Iconic's prizes stay a secret until you reach it ("Something special unlocks here"); after that "See your
 * prizes" shows them again. Only draws: the numbers come from LevelsModel.kt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelsScreen(onBack: () -> Unit, onPrizes: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val mine = remember(Repo.mineVersion, Repo.myWishes, Repo.mineIds) { Repo.allMine(ctx) }
    val st = remember(mine) { LevelsState.of(mine.flatMap { it.wishes }.filter { it.bin == 0L && it.recv == 0L }.distinctBy { it.id }) }
    Iconic.load(ctx)
    Scaffold(
        containerColor = cs.background,
        topBar = {
            // The small bar: no big title here, so no empty space above the level (owner, 28 November 2026).
            TopAppBar(
                title = {},
                navigationIcon = { IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, tr("Back")) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background),
                large = false
            )
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            // Everything fits on one screen on a usual phone (owner, 28 November 2026: it scrolled).
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Your level, big.
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                st.level?.let { LevelDisc(it, 64.dp) } ?: StarterDisc(64.dp)
                // The style's own title font (Quiet: Fraunces, like your profile name).
                Text(
                    levelHeadline(st.level), style = MaterialTheme.typography.headlineMedium, fontWeight = look.titleWeight,
                    textAlign = TextAlign.Center, color = cs.onBackground
                )
                Text(
                    tr("Every wish you add moves you up a level."), style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant, textAlign = TextAlign.Center
                )
            }
            // Your total and how far to the next level.
            Column(
                Modifier.fillMaxWidth().lookCard(look, 21L, look.cardShape(21L, small = true)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Your wishes are worth"), style = MaterialTheme.typography.bodyMedium, color = look.cardMuted(21L), modifier = Modifier.weight(1f))
                    Text(st.total, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = look.cardInk(21L))
                }
                // In your own level's colours (the first level's before you reach it), as in the preview.
                val colours = (st.level ?: ValueLevel.RISING).colours()
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(look.cardMuted(21L).copy(alpha = 0.15f))) {
                    Box(Modifier.fillMaxWidth(st.progress).height(8.dp).clip(RoundedCornerShape(4.dp)).drawBehind { drawRect(Brush.horizontalGradient(colours)) })
                }
                val n = st.next
                if (n == null || st.toGo == null) Text(tr("You’ve reached the top."), style = MaterialTheme.typography.bodyMedium, color = look.cardInk(21L))
                else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // The amount in bold and the next level's icon after it (owner: as lively as the preview).
                    val amount = wholeMoney(st.toGo, st.cur)
                    val line = tr("%1\$s to go until %2\$s", amount, tr(n.label))
                    Text(
                        androidx.compose.ui.text.buildAnnotatedString {
                            val at = line.indexOf(amount)
                            append(line)
                            if (at >= 0) addStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold), at, at + amount.length)
                        },
                        style = MaterialTheme.typography.bodyMedium, color = look.cardInk(21L), modifier = Modifier.weight(1f, fill = false)
                    )
                    LevelIcon(n, 18.dp)
                }
            }
            // The four levels.
            ValueLevel.entries.forEach { l -> LevelRow(l, st, onPrizes) }
        }
    }
}
