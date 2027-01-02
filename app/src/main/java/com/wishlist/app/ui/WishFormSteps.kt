package com.wishlist.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wishlist.app.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.KeyboardType

/* The steps inside the sheet of a wish: a photo of your own, its wishlist, its link, its category. */

@Composable
internal fun FormSteps(f: WishFormState, at: FormStep, edit: Wish?, pick: PhotoPick, go: (FormStep) -> Unit) {
    val ctx = LocalContext.current
    val back = { go(FormStep.WISH) }
    when (at) {
        FormStep.PHOTO -> {
            Step(tr("Your own photo"), tr("Back to the wish"), back)
            PhotoButtons(pick, Modifier.padding(top = 4.dp))
            if (f.image.isNotBlank()) PlainButton(tr("Remove the photo"), Modifier.padding(top = 8.dp), danger = true) { f.removePhoto(); back() }
        }
        FormStep.WISHLIST -> {
            Step(tr("Which wishlist?"), tr("Back to the wish"), back)
            val all = saveTargets(Repo.mineIds.map { it to (Repo.mineNames[it] ?: "My wishlist") }, Shared.lists)
            val now = Shared.active ?: MyLists.saveKey(Repo.openMine, false)
            Answers(all.map { it.name }, all.indexOfFirst { it.key == now }) { f.pickTarget(all[it].key); back() }
            RowItem(tr("New wishlist"), Modifier.padding(top = 6.dp), minHeight = 60.dp, lead = { RoundIcon(Icons.plus, 44.dp) }) { go(FormStep.NEWLIST) }
        }
        FormStep.NEWLIST -> OneField(tr("New wishlist"), tr("Name"), "", tr("Birthday, Our home…"), 60, tr("Create"), onBack = { go(FormStep.WISHLIST) }) { name ->
            if (name.isBlank()) tr("What is this wishlist called?") else { f.pickTarget(MyLists.saveKey(createOwnWishlist(ctx, name, "", null, emptyList(), null), false)); back(); null }
        }
        FormStep.LINK -> OneField(tr("Link"), tr("Link"), f.url, tr("Paste a link"), 2000, tr("Done"), paste = true, onBack = back) { t ->
            val u = cleanUrl(t)
            if (t.isNotBlank() && u == null) tr("This isn’t a whole link. Copy it from the shop’s page.") else {
                f.url = u.orEmpty(); f.field = f.url
                if (u != null && u != edit?.url) f.photosFrom(u)
                back(); null
            }
        }
        FormStep.CATEGORY -> {
            Step(tr("Category"), tr("Back to the wish"), back)
            val cats = Repo.cats
            Answers(listOf(tr("None")) + cats.map { catLabel(it) }, if (f.cat.isBlank()) 0 else cats.indexOf(f.cat) + 1) { n -> f.cat = if (n == 0) "" else cats[n - 1]; back() }
            Two(Modifier.padding(top = 14.dp), a = { BigButton(tr("New category"), it, Icons.plus, soft = true) { go(FormStep.NEWCAT) } },
                b = { if (cats.isNotEmpty()) BigButton(tr("Edit"), it, Icons.edit, soft = true) { go(FormStep.EDITCATS) } })
        }
        FormStep.NEWCAT -> OneField(tr("New category"), tr("Name"), "", tr("Books, Garden…"), 30, tr("Add"), onBack = { go(FormStep.CATEGORY) }) { t ->
            val n = if (t.isBlank()) null else Repo.addCat(ctx, t)
            if (t.isBlank()) tr("What is this category called?") else if (n == null) tr("“%s” can’t be a category. Try another name.", t.trim()) else { f.cat = n; back(); null }
        }
        FormStep.EDITCATS -> EditCats(f) { go(FormStep.CATEGORY) }
        else -> {}
    }
}

/** A step with one thing to type. [onDone] gives what is wrong, or null when it's done. */
@Composable
internal fun OneField(title: String, name: String, start: String, hint: String, max: Int, button: String, paste: Boolean = false, onBack: () -> Unit, onDone: (String) -> String?) {
    val ctx = LocalContext.current
    var t by remember { mutableStateOf(start) }
    var wrong by remember { mutableStateOf<String?>(null) }
    val fr = remember { FocusRequester() }
    val done = { wrong = onDone(t) }
    Step(title, onBack = onBack)
    Field(name, t, { t = it.take(max); wrong = null }, hint = hint, error = wrong, focus = fr, type = if (paste) KeyboardType.Uri else KeyboardType.Text, onDone = done, end = if (!paste) null else ({
        Pill(tr("Paste")) { pasteInto(copiedText(ctx))?.let { t = it; wrong = null } }
    }))
    FocusSoon(fr)
    BigButton(button, Modifier.padding(top = 14.dp), onTap = done)
}

/** Renaming and deleting categories. Deleting one never deletes wishes. */
@Composable
private fun EditCats(f: WishFormState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val names = remember { mutableStateMapOf<String, String>().apply { Repo.cats.forEach { put(it, it) } } }
    var gone by remember { mutableStateOf<String?>(null) }
    fun keep() { Repo.cats.toList().forEach { c -> val n = names[c]?.trim().orEmpty(); if (n.isNotEmpty() && n != c && Repo.renameCat(ctx, c, n) && f.cat == c) f.cat = n } }
    Step(tr("Edit categories")) { keep(); onBack() }
    Small(if (Shared.active == null) tr("You have the same categories on all your own wishlists.") else tr("Everyone on this wishlist sees these categories."), Modifier.padding(bottom = 10.dp))
    Repo.cats.forEach { c ->
        Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box1(names[c] ?: c, { names[c] = it.take(30) }, c, Modifier.weight(1f), label = tr("Name of %s", c), minHeight = 50.dp)
            IconTap(Icons.bin, tr("Delete %s", c), tint = ink.danger) { gone = c }
        }
    }
    BigButton(tr("Done"), Modifier.padding(top = 6.dp)) { keep(); onBack() }
    gone?.let { c -> Ask(tr("Delete “%s”?", c), tr("The wishes in it stay, without a category."), tr("Delete"), onNo = { gone = null }) { gone = null; Repo.removeCat(ctx, c); if (f.cat == c) f.cat = "" } }
}
