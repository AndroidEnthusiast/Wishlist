package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.FlowRow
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
 * page itself is AddWish.kt), since 16 December 2026 with labels above the boxes (owner, after Giftful's form): Name,
 * Price, Save to, the size chips, Private, Edit's category and how many, the "Paste the link you copied" chip. The
 * photo row is WishPhotoRow.kt. They only draw; what they show comes from WishFormState.
 */

/** Name (owner, 16 December 2026: labels above the boxes): long names wrap onto more lines (Giftful cut them off). */
@Composable
internal fun NameField(st: WishFormState, modifier: Modifier = Modifier) {
    OutlinedTextField(
        st.title, { st.nameTyped(it) }, label = { Text(tr("Name")) }, maxLines = 3,
        placeholder = { Text(tr("What would you love?")) },
        isError = st.nameErr, supportingText = if (st.nameErr) ({ Text(tr("What are you wishing for?")) }) else null,
        keyboardOptions = Capitalised.copy(imeAction = ImeAction.Next),
        modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)
    )
}

/** Price, always in the form (owner, 16 December 2026), next to Save to. */
@Composable
internal fun PriceField(st: WishFormState, modifier: Modifier = Modifier) {
    OutlinedTextField(
        st.price, { st.price = it }, label = { Text(tr("Price")) }, singleLine = true,
        prefix = { Text(currencySymbol(st.cur)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        modifier = modifier.fillMaxWidth().semantics { contentDescription = tr("Price") }, shape = RoundedCornerShape(16.dp)
    )
}

/** "Save to" next to Price (owner, 16 December 2026): the list's name in a box like the Price box; a tap opens the picker. */
@Composable
internal fun SaveToField(name: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier) {
        OutlinedTextField(
            value = name, onValueChange = {}, readOnly = true, singleLine = true,
            label = { Text(tr("Save to")) },
            trailingIcon = { Icon(AppIcons.ArrowDropDown, null) },
            modifier = Modifier.fillMaxWidth().focusProperties { canFocus = false }, shape = RoundedCornerShape(16.dp)
        )
        // A text field would pop up the keyboard. This invisible layer opens the picker instead.
        Box(Modifier.matchParentSize().clickable(role = Role.DropdownList, onClickLabel = tr("Choose a wishlist"), onClick = onClick))
    }
}

/** The shop's sizes as chips (owner, 16 December 2026), only when it has sizes; tap the chosen one again for none. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun SizeChips(st: WishFormState, modifier: Modifier = Modifier) {
    val sizes = st.sizeChips
    if (sizes.isEmpty()) return
    Column(modifier.fillMaxWidth()) {
        // The same label as the fields above it (Quiet's labels above the fields, ThemedFields.kt).
        Text(
            tr("Size"), Modifier.padding(start = 4.dp, bottom = 2.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        FlowRow( horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            sizes.forEach { z ->
                val on = z.equals(st.sizeSel, ignoreCase = true)
                FilterChip(selected = on, onClick = { st.sizeSel = if (on) "" else z }, label = { Text(z) })
            }
        }
    }
}

/** "Private wish: only visible to you" (the owner's words, 16 December 2026), own lists only. */
@Composable
internal fun PrivateRow(st: WishFormState, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
            .toggleable(st.priv, role = Role.Switch) { st.priv = it },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // The eye shuts when it becomes private (owner, 25 November 2026; Private.kt).
        PrivacyEye(st.priv, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.size(20.dp))
        Text(tr("Private wish: only visible to you"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = st.priv, onCheckedChange = null)
    }
}

/** Edit wish only (owner, 16 December 2026: "rest in Edit"): how many and the category. */
@Composable
internal fun EditExtras(st: WishFormState, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // The same picker as before: the list's categories, New category, Edit categories (AddWish.kt opens those).
        CategoryField(st.cat, Repo.cats, onPick = { st.cat = it }, onNew = { st.newCatDlg = true }, onEdit = { st.editCats = true }, modifier = Modifier.fillMaxWidth())
        QuantityField(st.qty) { st.qty = it }
    }
}

/** The shop's name for "from yest.com": "example.com" from the link. */
internal fun shopOf(url: String): String =
    try { java.net.URI(url.trim()).host.orEmpty().removePrefix("www.") } catch (e: java.net.URISyntaxException) { "" }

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
