package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/*
 * The calmer cards of the design reset (owner, 3 December 2026; docs/decisions/look.md "The design reset" and the
 * approved prototype): Quiet only, Gen Z chaos keeps its cards. A card carries the photo, the name, the price, the
 * heart and the ⋮; share and delete are in the ⋮ sheet. "Love it" is a heart, not a label: on the grid's photo a round
 * white disc that turns gold, in Rows a plain heart at the top right that fills gold.
 */

/** The grid's heart on the photo: yours to tap ([onStar]), or a friend's gold heart when they love it. */
@Composable
fun CalmHeartDisc(w: Wish, onStar: (() -> Unit)?) {
    if (w.got) return
    if (onStar != null) { StarToggle(w.star, onStar, size = 36.dp); return }
    if (!w.star) return
    Box(
        Modifier.size(36.dp).padding(2.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(StarGold)
            .semantics { contentDescription = tr("Loved") },
        contentAlignment = Alignment.Center
    ) { LoveIcon(true, StarInk, 19.dp) }
}

/** Rows' heart at the top right of the words: an outline to tap, gold when loved; a friend's only when loved. */
@Composable
fun CalmHeartPlain(w: Wish, onStar: (() -> Unit)?) {
    if (w.got) return
    if (onStar == null && !w.star) return
    val look = LocalLook.current
    val fx = rememberStarFx()
    Box(
        Modifier.size(44.dp).starSparkles(fx).clip(CircleShape)
            .semantics { contentDescription = if (onStar == null) tr("Loved") else if (w.star) tr("Remove from wishes you love") else tr("Love this wish") }
            .then(if (onStar != null) Modifier.clickable(role = Role.Button) { if (!w.star) fx.play(); onStar() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        LoveIcon(w.star, if (w.star) StarGold else look.cardMuted(w.id), 20.dp, Modifier.starPulse(fx))
    }
}
