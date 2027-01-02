package com.wishlist.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wishlist.app.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import com.wishlist.app.MyLists
import com.wishlist.app.ShotStep
import com.wishlist.app.ShotsState
import com.wishlist.app.createOwnWishlist
import com.wishlist.app.routeOfSaveKey
import com.wishlist.app.saveTargets

/* Screenshots shared into the app become wishes one by one: choose which, move the photo, name it. What happens is ShotsState. */

@Composable
internal fun Shots(d: Deep.Shots, snack: SnackbarHostState, onDone: (String?, String?) -> Unit) {
    val ctx = LocalContext.current
    val s = remember { ShotsState(ctx, d.pictures, d.link, d.more) }
    LaunchedEffect(Unit) { s.load() }
    LaunchedEffect(s.step) {
        if (s.step != ShotStep.DONE) return@LaunchedEffect
        val bad = if (s.shots.all { it.failed }) (if (s.several) tr("These pictures couldn’t be opened. Save them on your phone first, then share them again.") else tr("This picture couldn’t be opened. Save it on your phone first, then share it again.")) else null
        onDone(s.doneMessage() ?: bad, s.lists.singleOrNull()?.first?.let { routeOfSaveKey(it) })
    }
    val step = if (s.several) (s.index + 1) to s.queue.size else null
    when (s.step) {
        ShotStep.LOADING, ShotStep.PICK -> if (s.several) PickShots(s)
        ShotStep.PHOTO -> s.current?.file?.let { f -> key(s.index) { PhotoEditor(f, PhotoFor.WISH, onCancel = { s.cancel() }) { out -> s.photoDone(out) } } }
        ShotStep.FORM -> key(s.index) {
            WishForm(null, s.formLink, s.target, null, false, s.cut.orEmpty(), step, if (s.several) ({ s.skip() }) else null, if (s.several) ({ s.askStop = true }) else null, { name -> s.savedHere(name) }, snack) { if (s.step == ShotStep.FORM) s.stop() }
        }
        ShotStep.DONE -> {}
    }
    if (s.askStop) Ask(
        tr("Stop adding wishes?"), (if (s.added == 1) tr("You added 1 wish.") else tr("You added %d wishes.", s.added)) + " " + (if (s.left == 1) tr("1 screenshot isn’t added yet.") else tr("%d screenshots aren’t added yet.", s.left)),
        tr("Stop"), no = tr("Continue"), onNo = { s.askStop = false }
    ) { s.stop() }
}

@Composable
private fun PickShots(s: ShotsState) {
    val ctx = LocalContext.current
    val loading = s.step == ShotStep.LOADING
    var where by remember { mutableStateOf(false) }
    val to = saveTargets(Repo.mineIds.map { it to (Repo.mineNames[it] ?: "My wishlist") }, Shared.lists)
    PageOver({ s.stop() }) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
            Column(Modifier.fillMaxSize()) {
                Bar({ s.stop() }, close = true)
                LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp), horizontalArrangement = Arrangement.spacedBy(11.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    item(key = "top", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                        Column {
                            Title(if (loading) tr("Opening your screenshots…") else if (s.shots.size == 1) tr("1 screenshot") else tr("%d screenshots", s.shots.size), size = 30f)
                            Small(tr("Each one becomes a wish. You choose its photo and name next."), Modifier.padding(top = 6.dp), size = 16f)
                            ValueLine(tr("Wishlist"), to.firstOrNull { it.key == s.target }?.name.orEmpty(), Modifier.padding(top = 8.dp)) { where = true }
                            Small(if (s.more) tr("Only the first %d are shown. Share the others after this.", Deep.Shots.MAX) else tr("Tap a screenshot you don’t want to add."), Modifier.padding(top = 8.dp, bottom = 4.dp), size = 15f)
                        }
                    }
                    if (loading) items(6) { Box(Modifier.aspectRatio(.75f).waiting(it)) }
                    else itemsIndexed(s.shots) { i, x ->
                        val f = x.file
                        if (f == null) Box(Modifier.aspectRatio(.75f).clip(round(18.dp)).background(ink.soft).padding(8.dp), contentAlignment = Alignment.Center) { Small(tr("This picture couldn’t be opened"), size = 13f, align = TextAlign.Center) }
                        else Box(Modifier.aspectRatio(.75f).tap(role = androidx.compose.ui.semantics.Role.Checkbox) { s.toggle(x) }.semanticsSelected(x.picked)) {
                            Photo(f, Modifier.matchParentSize(), 18.dp, i = i, cut = true, faded = !x.picked)
                            TickMark(x.picked, Modifier.align(Alignment.TopEnd).padding(7.dp))
                        }
                    }
                }
            }
            Box(Modifier.align(Alignment.BottomCenter)) {
                Fade(Modifier.height(110.dp).align(Alignment.BottomCenter))
                BigButton(when (val n = s.pickedCount) { 0 -> tr("Choose a screenshot"); 1 -> tr("Add 1 wish"); else -> tr("Add %d wishes", n) }, Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp), enabled = !loading && s.pickedCount > 0) { s.begin() }
            }
        }
    }
    if (where) Sheet({ where = false }, tr("Which wishlist?")) { st ->
        Answers(to.map { it.name }, to.indexOfFirst { it.key == s.target }) { s.target = to[it].key; st.close() }
        RowItem(tr("New wishlist"), Modifier.padding(top = 6.dp), minHeight = 60.dp, lead = { RoundIcon(Icons.plus, 44.dp) }) {
            s.target = MyLists.saveKey(createOwnWishlist(ctx, tr("New wishlist"), "", null, emptyList()), false); st.close()
        }
    }
}
