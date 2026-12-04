package com.wishlist.app

import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * What every people screen uses (split out of FriendsUi.kt in the rebuild, owner 19 November 2026; MAP "How a screen is built"): new wishes on a
 * friend's row, a person's round picture, your picture button, a person at the top of a page, small fact chips, a
 * birthday as words, and a section title.
 */

/**
 * A round picture of a person: their photo, or their first letter on the theme's colour. [ring]: the holo ring of
 * the Iconic prize (Iconic.ringFor), drawn inside the same size so nothing around it moves.
 */
@Composable
fun Avatar(photo: String?, name: String, size: Dp, ring: Boolean = false) {
    val look = LocalLook.current
    val inner = if (ring) size - ringGap(size) * 2 else size
    Box(Modifier.size(size).holoRing(ring, size), contentAlignment = Alignment.Center) {
        if (!photo.isNullOrEmpty()) {
            AsyncImage(
                model = photo, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(inner).clip(CircleShape)
            )
        } else {
            Box(Modifier.size(inner).clip(CircleShape).background(look.accent), contentAlignment = Alignment.Center) {
                Text(
                    name.trim().take(1).uppercase().ifEmpty { "🙂" }, color = look.onAccent,
                    fontSize = (inner.value * 0.42f).sp, fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * The top right of Home, Messages, Price watch and Friends: a bell for Notifications, with a red dot when something is
 * new (owner, 2.122: before, news only showed in the side menu), and your profile picture, which opens your profile. The
 * bell is the style's own icon (filled, outlined, rounded or sharp), like the other icons.
 */
@Composable
fun ProfileButton(onProfile: () -> Unit) {
    val go = LocalGo.current
    val ctx = LocalContext.current
    Friends.load(ctx)
    IconButton(onClick = { go(Deep.Notes) }) {
        Box {
            Icon(AppIcons.Notifications, tr("Notifications"))
            if (Notifications.unread) RedDot(Modifier.align(Alignment.TopEnd).offset(2.dp, (-2).dp))
        }
    }
    // Your picture opens the profile sheet (owner, 7 November 2026: no side menu): Profile, Gifts I reserved,
    // Received gifts, Bin, App settings.
    // Your picture fills the whole round button (owner, 15 November 2026: no ring around it), as big as the other
    // round buttons next to it.
    IconButton(onClick = { go(Deep.Account) }, round = false) {
        Box(Modifier.semantics { contentDescription = tr("Profile and settings") }) { Avatar(Friends.myPhoto, Shared.lastName, 40.dp, ring = Iconic.myRing) }
    }
}

/**
 * A friend at the top of their page (design reset part 5, owner 4 December 2026; the prototype): the photo and name
 * centred, then "Birthday · 24 December · in 3 weeks" whenever they shared it, then their "About me". [below] under it
 * (the Message pill, the private note). Your own Home no longer shows you this way (2.316).
 */
@Composable
internal fun PersonHero(
    photo: String?, name: String, birthday: String, bio: String,
    onPhoto: (() -> Unit)? = null, ring: Boolean = false, below: @Composable () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.clip(CircleShape).then(if (onPhoto != null) Modifier.clickable(onClickLabel = tr("Profile"), onClick = onPhoto) else Modifier)) {
            Avatar(photo, name, 96.dp, ring = ring)
        }
        // A person's big name in the title font, like a wishlist's name (owner, 21 November 2026).
        Text(
            name, style = MaterialTheme.typography.headlineSmall, fontWeight = look.titleWeight,
            color = cs.onBackground, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp).clip(RoundedCornerShape(8.dp))
                .then(if (onPhoto != null) Modifier.clickable(onClick = onPhoto) else Modifier).padding(horizontal = 4.dp)
        )
        birthdayLine(birthday, Friends.daysUntil(birthday))?.let { line ->
            Text(
                line, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (bio.isNotBlank()) Text(
            bio.trim(), style = MaterialTheme.typography.bodyLarge, color = cs.onSurface, textAlign = TextAlign.Center,
            maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp).widthIn(max = 340.dp)
        )
        below()
    }
}

/**
 * "Birthday · 24 December", with "· today", "· tomorrow", "· in 5 days" or "· in 3 weeks" when it is within about two
 * months (owner, 4 December 2026: always when they shared it); null without a birthday.
 */
fun birthdayLine(b: String, days: Int?): String? {
    val date = birthdayText(b).ifBlank { return null }
    val whenText = when {
        days == null || days > 60 -> null
        days == 0 -> tr("today")
        days == 1 -> tr("tomorrow")
        days < 14 -> tr("in %d days", days)
        else -> tr("in %d weeks", Math.round(days / 7.0).toInt())
    }
    return listOfNotNull(tr("Birthday"), date, whenText).joinToString(" · ")
}

/** "14 July" from "07-14", in the app's language. */
fun birthdayText(b: String): String {
    val m = Regex("^(\\d{2})-(\\d{2})$").find(b) ?: return ""
    val month = java.time.Month.of(m.groupValues[1].toInt())
    val locale = if (Lang.code == "nl") java.util.Locale("nl") else java.util.Locale.UK
    return m.groupValues[2].toInt().toString() + " " + month.getDisplayName(java.time.format.TextStyle.FULL, locale)
}

@Composable
internal fun ProfileTitle(t: String) {
    Text(
        t, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 20.dp)
    )
}
