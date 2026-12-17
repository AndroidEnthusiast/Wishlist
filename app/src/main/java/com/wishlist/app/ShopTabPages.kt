package com.wishlist.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch

/*
 * The shopping tab's full pages (owner, 17 December 2026): a kind's "See all" (every shop of that kind as tiles) and
 * "All shops A–Z" (rows by first letter, with a letter strip on the right: dragging it shows a big letter bubble and
 * jumps there; owner, against Giftful's tiny strip without a bubble). ← or Back returns to the tab. Only draws.
 */
@Composable
internal fun ShopTabPage(m: ShopTabModel, page: String) {
    Dialog(
        onDismissRequest = { m.page = null },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnBackPress = false)
    ) {
        BackHandler { m.page = null }
        Surface(Modifier.fillMaxSize().lookPage(), color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().height(56.dp).padding(start = 4.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { m.page = null }) { Icon(AppIcons.ArrowBack, tr("Back")) }
                    ScreenTitle(if (page == "az") tr("All shops") else m.kindName(page))
                }
                if (page == "az") AzList(m) else KindGrid(m, page)
            }
        }
        // A shop opened from here opens over this page; closing it comes back here.
        m.open?.let { s -> ShopBrowser(s, onClose = { m.close() }, onFound = m.onFound, search = m.searched) }
    }
}

@Composable
private fun KindGrid(m: ShopTabModel, kind: String) {
    val v = ShopCatalog.version
    val tiles = remember(v, kind) { m.ofKind(kind) }
    LazyVerticalGrid(
        GridCells.Adaptive(TILE_SIZE + 12.dp), Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
        items(tiles, key = { it.shop.url }) { t -> Box(contentAlignment = Alignment.Center) { TapTile(t, { m.openShop(it) }) } }
    }
}

@Composable
private fun AzList(m: ShopTabModel) {
    val v = ShopCatalog.version + ShopOwnLogo.version
    val groups = remember(v) { m.az() }
    // Where each letter starts in the list (its header row).
    val starts = remember(groups) {
        var at = 0
        groups.associate { (letter, shops) -> (letter to at).also { at += 1 + shops.size } }
    }
    val letters = groups.map { it.first }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var bubble by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(state = state, modifier = Modifier.fillMaxSize().padding(end = 28.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)) {
            groups.forEach { (letter, shops) ->
                item(key = "h$letter") {
                    Text(
                        letter, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                    )
                }
                items(shops, key = { "s" + it.shop.url }) { t -> ShopRow(t, { m.openShop(it) }, if (t.own) tr("Added by you") else null) }
            }
        }
        // The letter strip: tap or drag; the big bubble shows the letter while your finger is on it.
        var h by remember { mutableStateOf(1) }
        fun jump(y: Float) {
            if (letters.isEmpty()) return
            val l = letters[((y / h) * letters.size).toInt().coerceIn(0, letters.lastIndex)]
            if (l != bubble) { bubble = l; scope.launch { state.scrollToItem(starts[l] ?: 0) } }
        }
        Column(
            Modifier.align(Alignment.CenterEnd).width(28.dp).fillMaxHeight(0.9f).onSizeChanged { h = maxOf(1, it.height) }
                .semantics { contentDescription = tr("Jump to a letter") }
                .pointerInput(letters) {
                    detectVerticalDragGestures(
                        onDragStart = { jump(it.y) }, onDragEnd = { bubble = null }, onDragCancel = { bubble = null }
                    ) { ch, _ -> jump(ch.position.y) }
                }
                .pointerInput(letters) {
                    detectTapGestures(onPress = { jump(it.y); tryAwaitRelease(); bubble = null })
                },
            verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally
        ) {
            letters.forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        bubble?.let { l ->
            Box(
                Modifier.align(Alignment.Center).size(88.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) { Text(l, style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold) }
        }
    }
}
