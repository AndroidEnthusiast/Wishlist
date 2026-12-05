package com.wishlist.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/*
 * Waiting (design reset part 6; docs/designs/reset/SPEC.md "Waiting"): grey shapes in the shape of what is coming,
 * with a light band sweeping across ([shimmer], WishPage.kt), never a spinner or a blank. TalkBack says "Loading".
 * A busy button shows words instead ("Saving…", owner, 5 December 2026): no spinner anywhere.
 */

/** Wishes on their way: two rows of two grey cards (a photo, a name, a price). */
@Composable
fun WaitingCards(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(16.dp).semantics { contentDescription = tr("Loading") },
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp)).shimmer())
                        Box(Modifier.fillMaxWidth(0.8f).height(14.dp).clip(RoundedCornerShape(7.dp)).shimmer())
                        Box(Modifier.fillMaxWidth(0.4f).height(14.dp).clip(RoundedCornerShape(7.dp)).shimmer())
                    }
                }
            }
        }
    }
}

/** People or messages on their way: three grey rows (a round photo and two lines). */
@Composable
fun WaitingRows(modifier: Modifier = Modifier, edge: androidx.compose.ui.unit.Dp = 16.dp) {
    // [edge]: 0 inside a form, whose text already keeps its distance from the sides.
    Column(
        modifier.fillMaxWidth().padding(horizontal = edge, vertical = 16.dp).semantics { contentDescription = tr("Loading") },
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        repeat(3) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(48.dp).clip(CircleShape).shimmer())
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth(0.6f).height(14.dp).clip(RoundedCornerShape(7.dp)).shimmer())
                    Box(Modifier.fillMaxWidth(0.9f).height(12.dp).clip(RoundedCornerShape(6.dp)).shimmer())
                }
            }
        }
    }
}

/** Something small on its way inside a dialog: two grey lines of text. */
@Composable
fun WaitingLines(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 8.dp).semantics { contentDescription = tr("Loading") },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.fillMaxWidth(0.9f).height(14.dp).clip(RoundedCornerShape(7.dp)).shimmer())
        Box(Modifier.fillMaxWidth(0.6f).height(14.dp).clip(RoundedCornerShape(7.dp)).shimmer())
    }
}
