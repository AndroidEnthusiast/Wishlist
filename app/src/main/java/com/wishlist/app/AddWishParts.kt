package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/*
 * The parts of Add a wish (design reset part 7, owner 4 December 2026; docs/decisions/design-reset.md "Part 7"; the
 * page itself is AddWish.kt): the photo box, the preview next to it (tap it to change the name or price), the "Paste the
 * link you copied" chip, More details and "Save to". They only draw; what they show comes from WishFormState.
 */

private fun boxShape(look: Look): Shape = if (look.design == "quiet") Squircle(18.dp) else RoundedCornerShape(18.dp)

/** The 112 dp photo box: dashed "Add a photo", a grey shimmer while the page is read, then the photo with "Change". */
@Composable
fun AddPhotoBox(image: String, reading: Boolean, onPick: () -> Unit) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    val line = cs.outline
    val shape = boxShape(look)
    Box(
        Modifier.size(112.dp).clip(shape)
            .background(if (image.isEmpty()) look.groupFill() else Color.White)
            .then(if (image.isEmpty() && !reading) Modifier.drawBehind {
                drawRoundRect(
                    color = line, cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f)))
                )
            } else Modifier)
            .semantics { contentDescription = if (image.isEmpty()) tr("Add a photo") else tr("Change photo") }
            .clickable(onClick = onPick),
        contentAlignment = Alignment.Center
    ) {
        if (image.isNotEmpty()) {
            var failed by remember(image) { mutableStateOf(false) }
            AsyncImage(
                model = secureImage(image), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize(),
                onError = { failed = true; BrokenPhotos.mark(image) }, onSuccess = { failed = false; BrokenPhotos.clear(image) }
            )
            // A picture that can't be loaded says so, and a tap adds your own (owner, 16 November 2026: it stayed white).
            if (failed) Column(
                Modifier.fillMaxSize().background(look.photoSurface(0)).padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
            ) {
                PlaceholderIcon("gift", 28.dp, look.photoInk)
                Text(
                    tr("The shop’s picture couldn’t load"), fontSize = 11.sp, lineHeight = 13.sp, color = look.photoInk,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                tr("Change"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1B1B1F),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.92f)).padding(horizontal = 8.dp, vertical = 3.dp)
            )
        } else if (!reading) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PhotoIcon(cs.onSurfaceVariant, 26.dp)
            Text(tr("Add a photo"), fontSize = 13.sp, color = cs.onSurfaceVariant)
        }
        if (reading && image.isEmpty()) Box(Modifier.fillMaxSize().shimmer())
    }
}

/** The Price field under "Link or name" when the price couldn't be filled in or needs checking (owner, 10 December 2026). */
@Composable
internal fun PriceField(st: WishFormState, modifier: Modifier = Modifier) {
    OutlinedTextField(
        st.price, { st.price = it }, label = { Text(tr("Price")) }, singleLine = true,
        prefix = { Text(currencySymbol(st.cur)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        modifier = modifier.fillMaxWidth().semantics { contentDescription = tr("Price") }, shape = RoundedCornerShape(16.dp)
    )
}

/** What the preview says on its first line when there is no name yet. */
internal fun previewHint(reading: Boolean, cantRead: Boolean): String = when {
    reading -> tr("Reading the shop page…")
    // The screenshot hint (owner, 4 December 2026, after the competitor reviews): Screenshot to wish gives the photo.
    cantRead -> tr("Couldn’t read this page. Tap to add the name and price, or share a screenshot.")
    else -> tr("Paste a link and the name, photo and price fill in by themselves.")
}

/** The shop's name for the preview's last line: "example.com" from the link. */
internal fun shopOf(url: String): String =
    try { java.net.URI(url.trim()).host.orEmpty().removePrefix("www.") } catch (e: java.net.URISyntaxException) { "" }

/**
 * Name, price and shop next to the photo. Tap it (owner: "Tap the preview to change") and the name and price become
 * fields right there; the keyboard's Done folds them back.
 */
@Composable
internal fun WishPreview(st: WishFormState, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    if (st.editingPreview) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { try { focus.requestFocus() } catch (e: IllegalStateException) { } }
        Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                st.title, { st.nameTyped(it) }, placeholder = { Text(tr("Name")) }, singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = tr("Name") },
                keyboardOptions = Capitalised.copy(imeAction = ImeAction.Next), shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                st.price, { st.price = it }, placeholder = { Text(tr("Price")) }, singleLine = true,
                prefix = { Text(currencySymbol(st.cur)) },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = tr("Price") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { st.editingPreview = false }), shape = RoundedCornerShape(14.dp)
            )
        }
        return
    }
    val named = st.title.isNotBlank()
    val p = st.price.replace(',', '.').toDoubleOrNull()
    val shop = shopOf(st.url)
    Column(
        modifier.heightIn(min = 112.dp).clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = tr("Change the name or price")) { st.editingPreview = true }
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
    ) {
        Text(
            if (named) st.title else previewHint(st.busy, st.cantRead),
            fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp,
            color = if (named) cs.onSurface else cs.onSurfaceVariant, maxLines = if (named) 2 else 4, overflow = TextOverflow.Ellipsis
        )
        when {
            p != null -> Text(money(p, st.cur), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
            named && !st.busy -> Text(tr("No price yet"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
        }
        when {
            shop.isNotEmpty() -> Text(shop, fontSize = 13.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            named -> Text(tr("You can add a link later"), fontSize = 13.sp, color = cs.onSurfaceVariant)
        }
    }
}

/** The blue chip under the field: a link copied in another app, pasted with one tap (never by itself). */
@Composable
fun PasteLinkChip(link: String, onPaste: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.padding(top = 10.dp).fillMaxWidth().pressScale().clip(RoundedCornerShape(16.dp))
            .background(cs.primary.copy(alpha = 0.10f)).clickable(onClick = onPaste).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(AppIcons.Copy, null, tint = cs.primary, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(tr("Paste the link you copied"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = cs.primary)
            Text(
                link.removePrefix("https://").removePrefix("http://").removePrefix("www."), fontSize = 13.sp,
                color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

/** What is set under More details, in one short line ("Books · Size M · 2× · Private"), or "". */
fun moreDetailsSummary(size: String, qty: Int, priv: Boolean, cat: String = ""): String = listOfNotNull(
    cat.takeIf { it.isNotBlank() }?.let { catLabel(it) },
    size.takeIf { it.isNotBlank() }?.let { tr("Size %s", it) },
    if (qty > 1) "${qty}×" else null,
    if (priv) tr("Private") else null
).joinToString(" · ")

/**
 * More details (the prototype's: size, how many, private (no note since 6 December 2026, owner); a category first since 6 December 2026, owner: "how
 * is someone supposed to add a category to their wish now?"), folded in a grey row; open on Edit when one of them
 * is filled in. [private]: own lists only (a shared list is for the givers).
 */
@Composable
internal fun AddMoreDetails(st: WishFormState, private: Boolean, startOpen: Boolean) {
    var open by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(startOpen) }
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    val summary = moreDetailsSummary(st.sizeSel, st.qty, st.priv && private, st.cat)
    Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(look.groupFill())) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .clickable(onClickLabel = if (open) tr("Hide details") else tr("Show details")) { open = !open }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(AppIcons.Edit, null, tint = cs.primary, modifier = Modifier.size(18.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("More details"), fontSize = 15.sp, color = cs.onSurface)
                Text(
                    summary.ifEmpty { if (private) tr("Category, size, how many, private") else tr("Category, size, how many") },
                    fontSize = 13.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Icon(AppIcons.Chevron, null, tint = cs.outline, modifier = Modifier.size(18.dp).rotate(if (open) 90f else 0f))
        }
        if (open) Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MoreDetailsFields(st, private)
        }
    }
}

@Composable
private fun ColumnScope.MoreDetailsFields(st: WishFormState, private: Boolean) {
    // The same picker as before 2.319: the list's categories, New category, Edit categories (AddWish.kt opens those).
    CategoryField(st.cat, Repo.cats, onPick = { st.cat = it }, onNew = { st.newCatDlg = true }, onEdit = { st.editCats = true }, modifier = Modifier.fillMaxWidth())
    SizeField(st.sizeSel, { st.sizeSel = it }, Modifier.fillMaxWidth())
    QuantityField(st.qty) { st.qty = it }
    if (private) Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable { st.priv = !st.priv }
            .semantics { stateDescription = if (st.priv) tr("Only you see it") else "" },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // The eye shuts when it becomes private (owner, 25 November 2026; Private.kt).
        PrivacyEye(st.priv, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(tr("Private"), style = MaterialTheme.typography.bodyLarge)
            Text(tr("Only you see it, friends never do"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = st.priv, onCheckedChange = null)
    }
}

/** "Save to: My wishlist ▾", a small outlined pill (40 dp to see, 48 dp to tap) that opens the list picker. */
@Composable
fun SaveToChip(name: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.padding(top = 10.dp).heightIn(min = 48.dp).clickable(onClickLabel = tr("Choose a wishlist"), onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(cs.surface)
                .drawBehind { drawRoundRect(cs.outlineVariant, cornerRadius = CornerRadius(20.dp.toPx()), style = Stroke(1.dp.toPx())) }
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                buildAnnotatedString {
                    append(tr("Save to:") + " ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(name) }
                    append(" ▾")
                },
                fontSize = 14.sp, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}
