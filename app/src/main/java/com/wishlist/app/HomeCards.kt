package com.wishlist.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.indication
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File

/*
 * The gift exchange cards on Home (split out of Hub.kt in the rebuild, owner 18 November 2026): "Secret Santa this
 * year?" in its season, and your gift exchanges as blocks.
 */

// "Secret Santa this year?" is a one-line notice under the lists since 2.316 (HomeNotices.kt).

/** "Gift exchanges ›" on Home: your exchanges (tap: open it) and "New gift exchange"; the › opens the exchanges page. */
@Composable
internal fun ExchangesSection(onNew: () -> Unit, withNew: Boolean = true) {
    val go = LocalGo.current
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val list = Exchanges.list
    Spacer(Modifier.height(8.dp))
    HubTitle(tr("Gift exchanges"), onMore = { go(Deep.ExchangePage(null)) })
    val w = ((LocalConfiguration.current.screenWidthDp - 16) / 2.3f).dp
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(list.size, key = { list[it].id }) { i -> ExchangeTile(list[i], Modifier.width(w)) }
        if (withNew) item(key = "new") { NewBlock(tr("New gift exchange"), onNew, Modifier.width(w)) }
    }
}

/** One gift exchange as a block: its cover, name and countdown (Home's row and the Exchanges tab). */
@Composable
internal fun ExchangeTile(x: Exchange, modifier: Modifier) {
    val go = LocalGo.current
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    Column(modifier.cardPress().clip(RoundedCornerShape(16.dp)).clickable { go(Deep.ExchangePage(x.id)) }) {
        Box {
            GxCover(x.theme, Exchanges.photos[x.id], Modifier.fillMaxWidth().aspectRatio(1f).clip(look.coverShape(x.id.hashCode().toLong())))
            if (x.me.unreadGiftee + x.me.unreadSanta > 0) RedDot(Modifier.align(Alignment.TopEnd).padding(8.dp))
        }
        Text(
            x.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = cs.onBackground,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
        Text(
            Exchanges.countdown(x) ?: if (!x.drawn) tr("Names not drawn yet") else tr("Names drawn"),
            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

/** Home's Exchanges tab (owner, 21 November 2026): your gift exchanges, two per row like the other tabs. */
@Composable
internal fun ExchangeGrid() {
    // The same room as the other tabs' covers (BlockGrid).
    val quiet = LocalLook.current.design == "quiet"
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(if (quiet) 22.dp else 14.dp)) {
        Exchanges.list.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(if (quiet) 14.dp else 12.dp)) {
                row.forEach { x -> ExchangeTile(x, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
