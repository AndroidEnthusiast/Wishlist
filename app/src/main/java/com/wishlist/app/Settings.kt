package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
private fun SectionTitle(t: String) {
    if (t.isBlank()) return
    // Quiet (2.207): a small grey title above each white block, like the grouped settings of the phone itself.
    val quiet = LocalLook.current.design == "quiet"
    Text(
        t, style = if (quiet) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
        color = if (quiet) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 20.dp, start = if (quiet) 4.dp else 0.dp)
    )
}

/**
 * The settings of one section: in Quiet (2.207) together on one white block (dark: a card grey); in Gen Z chaos on a
 * solid card too (owner, 16 November 2026: the big coloured circles behind the text made settings hard to read).
 */
@Composable
internal fun SettingsGroup(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val look = LocalLook.current
    // Gen Z chaos: the title goes on the card too, so no text sits on the circles.
    if (look.design != "quiet") { ReadingCard(heading = { SectionTitle(title) }, content = content); return }
    SectionTitle(title)
    Column(
        Modifier.fillMaxWidth().lookCard(look, 3L, look.cardShape(3L, small = true)).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content
    )
}

/**
 * A solid card behind settings in Gen Z chaos (owner, 16 November 2026), so the circles and dots never sit behind
 * text; not tilted, so fields and switches stay straight. In other styles just the column. Used on every settings
 * screen (App settings, a list's settings, Profile); `ReadingCardTest` checks they all use it.
 */
@Composable
fun ReadingCard(
    heading: (@Composable () -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val look = LocalLook.current
    // Other styles: the heading above, as before. Chaos: the heading on the card too, so no text sits on the circles.
    if (look.design != "chaos") heading?.invoke()
    Column(
        if (look.design == "chaos") Modifier.padding(top = 8.dp, bottom = 6.dp).fillMaxWidth()
            .lookSurface(look, look.cardShape(3L, small = true), look.cardFill(3L), depth = 6.dp)
            .padding(start = 12.dp, end = 12.dp, top = 0.dp, bottom = 14.dp)
        else Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (look.design == "chaos") heading?.invoke()
        content()
    }
}

/**
 * App settings (owner, 18 November 2026: "insanely long and bloated with copy"; docs/decisions/screens.md, last
 * section): one short list of rows, each with its icon in a soft tile, its current value in grey and ›, each opening
 * its own small page. No explanation lines unless a label is unclear. The Theme lives in the profile sheet (its own
 * route, [Route.THEME]); what belongs to one list is in [ListSettingsScreen].
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun SettingsScreen(snack: SnackbarHostState) {
    var page by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    // Opened on a page ("Choose what's on" in the "You're Iconic" pop-up).
    val places = LocalPlaces.current
    androidx.compose.runtime.LaunchedEffect(places.settingsPage) { places.settingsPage?.let { page = it; places.settingsPage = null } }
    Moving(page, depth = { if (it.isEmpty()) 0 else 1 }, back = if (page.isNotEmpty()) Back("") { page = "" } else null) { p ->
        if (p.isEmpty()) SettingsMain(snack) { page = it }
        else SettingsPage(p, snack) { page = "" }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsMain(snack: SnackbarHostState, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    // The app's screen top with the big title (big round, owner 5 December 2026); Gen Z chaos: old/Settings.kt.
    var nameGone by remember { mutableStateOf(false) }
    var barBottom by remember { mutableStateOf(0f) }
    Scaffold(
        containerColor = cs.background,
        topBar = {
            Box(Modifier.onGloballyPositioned { barBottom = it.boundsInRoot().bottom }) {
                ScreenTop(title = tr("App settings"), titleShown = if (nameGone) 1f else 0f, back = { MenuSlot() })
            }
        },
        snackbarHost = { AppSnackbarHost(snack) }
    ) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BigTitle(tr("App settings"), "", null, null, emptyList(), barBottom) { nameGone = it }
            val blocked = remember { Alerts.blockedImportant(ctx) }
            ListVisibility.loadDefault(ctx)
            SettingsGroup("") {
                ValueRow(icon = { Icon(AppIcons.Notifications, null) }, label = tr("Notifications"), value = if (blocked.isNotEmpty()) tr("Blocked") else null, warn = blocked.isNotEmpty()) { onOpen("notes") }
                ValueRow(icon = { Icon(AppIcons.Bag, null) }, label = tr("Prices"), value = currencySymbol(CurrencyChoice.chosen.ifEmpty { countryCurrency() })) { onOpen("prices") }
                if (Config.enabled) ValueRow(icon = { Icon(AppIcons.Lock, null) }, label = tr("New wishlists"), value = whoLabel(ListVisibility.newDefault)) { onOpen("lists") }
                // Display went (design reset part 3, owner 4 December 2026): good defaults instead (Show.FIXED).
                // The Iconic prize's switches, once you're Iconic (owner, 27 November 2026).
                if (Iconic.reached) ValueRow(icon = { IconicCrown(24.dp) }, label = tr("Iconic"), value = null) { onOpen("iconic") }
                ValueRow(icon = { Icon(AppIcons.Gift, null) }, label = tr("About"), value = appVersion(ctx)) { onOpen("about") }
            }
            // One-tap delete went in the design reset (owner, 3 December 2026): deleting never asks on your own lists.
        }
    }
}


private fun whoLabel(w: Who): String = when (w) {
    Who.ME -> tr("Only you"); Who.FRIENDS -> tr("Friends"); Who.LINK -> tr("Anyone with the link")
}

internal fun appVersion(c: android.content.Context): String =
    try { c.packageManager.getPackageInfo(c.packageName, 0).versionName.orEmpty() } catch (e: Exception) { "" }

/** One page behind a row of App settings, with its own back arrow (the phone's Back does the same). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsPage(page: String, snack: SnackbarHostState, onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val model = rememberSettings()
    var nameGone by remember { mutableStateOf(false) }
    var barBottom by remember { mutableStateOf(0f) }
    // The phone's Back: Moving in SettingsScreen.
    val title = when (page) {
        "notes" -> tr("Notifications"); "prices" -> tr("Prices"); "lists" -> tr("New wishlists")
        "iconic" -> tr("Iconic"); else -> tr("About")
    }
    Scaffold(
        containerColor = cs.background,
        topBar = {
            Box(Modifier.onGloballyPositioned { barBottom = it.boundsInRoot().bottom }) {
                ScreenTop(title = title, titleShown = if (nameGone) 1f else 0f, back = {
                    IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, tr("Back")) }
                })
            }
        },
        snackbarHost = { AppSnackbarHost(snack) }
    ) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BigTitle(title, "", null, null, emptyList(), barBottom) { nameGone = it }
            when (page) {
                "notes" -> NotificationsPage()
                "prices" -> PricesPage()
                "lists" -> SettingsGroup("") { NewListVisibilitySetting() }
                "iconic" -> IconicSettingsPage()
                else -> AboutPage(snack)
            }
        }
    }
}
