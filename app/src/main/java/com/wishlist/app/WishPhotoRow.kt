package com.wishlist.app

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The photo row of Add a wish and Edit wish (owner, 16 December 2026, from a recording of Giftful; docs/decisions/
 * shopping.md "Add a wish, the new form"): the product's own photos side by side, the chosen one big with a thin ring
 * in your colour and a small tick, the others smaller; tap one to choose it. Last, a dashed block with a camera and
 * a + for your own photo ("Take a photo" or "Choose from your photos"). Grey shapes while the shop is read. Only draws:
 * the choosing is WishFormState.choosePhoto / photoChoices (WishFormModel.kt).
 */

private val BIG = 168.dp
private val SMALL = 112.dp

@Composable
internal fun WishPhotoRow(
    photos: List<String>, chosen: String, reading: Boolean,
    onChoose: (String) -> Unit, onOwnPhoto: () -> Unit, modifier: Modifier = Modifier
) {
    val look = LocalLook.current
    // A shop photo that can't load is left out (the chosen one stays: the gift shows on it, BrokenPhotos).
    val shown = photos.filter { it == chosen || !BrokenPhotos.isBroken(it) }
    Row(
        modifier.fillMaxWidth().height(BIG + 8.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        shown.forEachIndexed { i, u -> PhotoChoice(u, u == chosen, i + 1, shown.size) { onChoose(u) } }
        // While the shop is read: grey shapes where its photos will come.
        if (reading && shown.isEmpty()) repeat(2) { k ->
            Box(Modifier.size(if (k == 0) BIG else SMALL).lookSurface(look, Squircle(18.dp), look.groupFill(), raised = false).shimmer())
        }
        OwnPhotoBlock(if (shown.isEmpty() && !reading) BIG else SMALL, onOwnPhoto)
    }
}

@Composable
private fun PhotoChoice(url: String, chosen: Boolean, n: Int, of: Int, onClick: () -> Unit) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    val side by animateDpAsState(if (chosen) BIG else SMALL, label = "photo size")
    val shape = Squircle(18.dp)
    Box(
        Modifier.size(side)
            .then(if (chosen) Modifier.border(2.dp, cs.primary, shape) else Modifier)
            .padding(if (chosen) 4.dp else 0.dp)
            .lookSurface(look, Squircle(if (chosen) 14.dp else 18.dp), look.photoSurface(0), raised = false)
            .semantics { contentDescription = tr("Photo %d of %d", n, of); selected = chosen }
            .clickable(role = Role.RadioButton, onClickLabel = tr("Use this photo"), onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        PhotoStage(url, "", small = !chosen)
        // A chosen picture that can't load says so (owner, 16 November 2026: it stayed white); the camera block is next.
        if (chosen && BrokenPhotos.isBroken(url)) androidx.compose.material3.Text(
            tr("The shop’s picture couldn’t load"), Modifier.align(Alignment.BottomCenter).padding(start = 10.dp, end = 34.dp, bottom = 10.dp),
            style = MaterialTheme.typography.labelSmall, color = look.photoInk, maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (chosen) Box(
            Modifier.align(Alignment.BottomEnd).padding(6.dp).size(24.dp)
                .lookSurface(look, androidx.compose.foundation.shape.CircleShape, cs.primary, raised = false),
            contentAlignment = Alignment.Center
        ) { Icon(AppIcons.Check, null, tint = cs.onPrimary, modifier = Modifier.size(16.dp)) }
    }
}

/** The dashed block with a camera and +: your own photo. */
@Composable
private fun OwnPhotoBlock(side: Dp, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val line = cs.outline
    Box(
        Modifier.size(side)
            .drawBehind {
                drawRoundRect(
                    color = line, cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f)))
                )
            }
            .semantics { contentDescription = tr("Add your own photo") }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(AppIcons.Camera, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(30.dp))
            Icon(
                AppIcons.Add, null, tint = cs.onSurfaceVariant,
                modifier = Modifier.align(Alignment.TopEnd).padding(start = 30.dp).size(16.dp)
            )
        }
    }
}
