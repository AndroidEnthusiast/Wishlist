package com.wishlist.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * The Shopping list by shop (owner, 6 December 2026; ShoppingList.kt has the rules, ShoppingModel.kt the state): one
 * white group per shop with its wishes, a tap ticks one; under a shop with ticks the total of their prices, "Order at
 * …" and "Mark as bought". While ordering, a bar at the bottom: "Next (2 of 3)", then "Mark these 3 as bought?".
 * Quiet only (Gen Z chaos stays as 2.312: the side menu and the ⋮ rows are Quiet's).
 */
@Composable
fun ShoppingScreen(snack: SnackbarHostState, listId: String?, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val st = remember(listId) { ShoppingState(ctx, listId) }
    LaunchedEffect(listId, Repo.mineVersion, Repo.myWishes, Repo.myBin) { st.load() }
    ShoppingPage(st, snack, onClose)
}

/** The page for [st] (the checks' screenshots start it with ticks or an order). */
@Composable
internal fun ShoppingPage(st: ShoppingState, snack: SnackbarHostState, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val say: (String?) -> Unit = { m -> if (m != null) scope.launch { snack.currentSnackbarData?.dismiss(); snack.showToast(m) } }
    var nameGone by remember { mutableStateOf(false) }
    var barBottom by remember { mutableStateOf(0f) }
    Scaffold(
        containerColor = cs.background,
        topBar = {
            Box(Modifier.onGloballyPositioned { barBottom = it.boundsInRoot().bottom }) {
                ScreenTop(
                    title = tr("Shopping list"), titleShown = if (nameGone) 1f else 0f,
                    back = { IconButton(onClick = onClose) { Icon(AppIcons.ArrowBack, tr("Back")) } }
                )
            }
        },
        bottomBar = { st.order?.let { OrderBar(it, st, say) } },
        snackbarHost = { AppSnackbarHost(snack) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
            val shops = st.shops
            Box(Modifier.padding(horizontal = 16.dp)) {
                BigTitle(
                    tr("Shopping list"), st.name?.let { tr("Only “%s”", it) } ?: tr("Your open wishes, by shop."), null, null,
                    if (shops.isEmpty()) emptyList() else listOf(tr("Tick what you’d like to order now.")), barBottom
                ) { nameGone = it }
            }
            if (shops.isEmpty()) EmptyState(AppIcons.Cart, tr("Nothing to buy right now. Your open wishes show up here, by shop."), tr("Back"), onClose)
            shops.forEach { shop -> ShopGroup(shop, st) { say(st.startOrder(shop)) } }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (st.marking != null) MarkSheet(st) {
        val ids = st.saveMarks()
        if (ids.isNotEmpty()) scope.launch {
            snack.currentSnackbarData?.dismiss()
            val msg = if (ids.size == 1) tr("Moved to Bought & received") else tr("Moved %d to Bought & received", ids.size)
            if (snack.showToast(msg, tr("Undo")) == SnackbarResult.ActionPerformed) st.undo(ids)
        }
    }
    st.piggy?.let { PiggyDialog(it) { st.piggyDone() } }
}

/** One shop: its name, its wishes (a tap ticks), and with ticks the total and the two buttons. */
@Composable
private fun ShopGroup(shop: ShoppingList.Shop, st: ShoppingState, onOrder: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ticked = st.tickedIn(shop)
    Text(
        if (shop.other) tr("Other") else shop.host, style = MaterialTheme.typography.titleMedium,
        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 16.dp)
    )
    SheetGroup(shop.wishes.map { w ->
        { SheetRow({ PickWishPhoto(w) }, w.label, { st.toggle(w.id) }, detail = wishPriceLine(w), chosen = w.id in st.ticked, tile = false) }
    }, onPage = true)
    if (ticked.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Only the prices (owner): one total per currency; ticked wishes without a price are left out.
        Text(
            ShoppingList.total(ticked)?.let { tr("Ticked: %s", it) } ?: (if (ticked.size == 1) tr("1 ticked") else tr("%d ticked", ticked.size)),
            style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp)
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            val links = ShoppingList.links(ticked).isNotEmpty()
            if (links) Button(onClick = onOrder) {
                Text(if (shop.other) tr("Open them") else tr("Order at %s", shop.host), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (links) TextButton(onClick = { st.askMark(ticked) }) { Text(tr("Mark as bought")) }
            else Button(onClick = { st.askMark(ticked) }) { Text(tr("Mark as bought")) }
        }
    }
}

/** Under a wish: its price, and "2×" when you'd like two. */
private fun wishPriceLine(w: Wish): String? =
    listOfNotNull(w.price?.let { money(it, w.currency) }, if (w.qty > 1) tr("%d×", w.qty) else null).joinToString(" · ").ifEmpty { null }

/** While ordering: "Next (2 of 3)" and Stop; after the last product "Mark these 3 as bought?". */
@Composable
private fun OrderBar(o: ShoppingList.Order, st: ShoppingState, say: (String?) -> Unit) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().lookSurface(look, Squircle(18.dp), look.groupFill(), raised = false).navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val n = o.ticked.size
        Text(
            if (!o.done) tr("Opened %1\$d of %2\$d at %3\$s", o.opened, o.ids.size, o.host.ifEmpty { tr("their shops") })
            else if (n == 1) tr("Did you buy it? Mark it as bought?") else tr("Mark these %d as bought?", n),
            style = MaterialTheme.typography.bodyLarge, color = cs.onSurface
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            if (!o.done) {
                Button(onClick = { say(st.next()) }) { Text(tr("Next (%1\$d of %2\$d)", o.next, o.ids.size)) }
                TextButton(onClick = { st.stopOrder() }) { Text(tr("Stop")) }
            } else {
                Button(onClick = { st.markOrdered() }) { Text(tr("Mark as bought")) }
                TextButton(onClick = { st.stopOrder() }) { Text(tr("Not now")) }
            }
        }
    }
}

/**
 * "Mark as bought" for several (owner, 6 December 2026: one sheet with today's prices filled in): each wish with what
 * you paid; on a list friends can see, first the warning "A friend may be buying this for you."
 */
@Composable
internal fun MarkSheet(st: ShoppingState, onSave: () -> Unit) {
    val ws = st.marking ?: return
    PickSheet(
        tr("What did you pay?"), onClose = { st.cancelMark() },
        note = if (st.warn) tr("A friend may be buying this for you. Marking it as bought tells them it’s already yours.")
        else tr("Today’s prices are filled in. Change any that were different."),
        action = if (ws.size == 1) tr("Mark as bought") else tr("Mark %d as bought", ws.size),
        actionEnabled = st.typedOk, onAction = onSave
    ) {
        ws.forEach { w ->
            val t = st.typed[w.id].orEmpty()
            val bad = t.isNotBlank() && parsePaid(t) == null
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PickWishPhoto(w)
                Text(
                    w.label, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                )
                OutlinedTextField(
                    t, { st.typed[w.id] = it }, singleLine = true, isError = bad,
                    prefix = { Text(currencySymbol(w.currency)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.8f)
                )
            }
        }
    }
}
