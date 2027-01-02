package com.wishlist.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wishlist.app.Calls
import com.wishlist.app.R
import com.wishlist.app.tr
import java.time.LocalDate

/*
 * App settings > Licences. Every icon, font and library in the app is our own or free to use under an open licence;
 * those licences ask that their text comes with the app, so here it is.
 *  - Icons: drawn in this app's own code (ui/Icons.kt); a few shapes of Google's Material Icons (Apache License 2.0).
 *  - Fonts: Nunito, and for Gen Z chaos Bungee, Bricolage Grotesque and Caveat; Google Sans on a
 *    wishlist's cover text. From Google Fonts, SIL Open Font License 1.1.
 *  - Libraries: AndroidX / Jetpack Compose, Kotlin, Coil, OkHttp, Credential Manager, Firebase Cloud Messaging and
 *    Crashlytics (Apache License 2.0); jsoup (reads product pages): MIT License.
 *  - Emoji names for choosing a reaction (assets/emoji.txt): Unicode's emoji list (Unicode License V3) through the
 *    unicode-emoji-json package (MIT License). The emoji themselves are the phone's own.
 *  - Shop logos: some are drawn from Simple Icons (CC0 1.0, simpleicons.org); every logo belongs to its shop
 *    (docs/decisions/shopping.md, Rule 7's exception).
 * The full texts are in res/raw (license_apache.txt, license_ofl.txt, license_unicode.txt).
 */

/** Who made what, and the full licence texts (each unfolds). */
@Composable
internal fun LicencesSheet(onClose: () -> Unit) = Sheet(onClose, tr("Licences")) {
    Small(tr("Wishlist uses its own drawings and these free parts."), size = 15f)
    Credit(tr("Icons"), "Material Icons, Google. Apache License 2.0")
    Credit(tr("Fonts"), "Nunito, Bungee, Bricolage Grotesque, Caveat, Google Sans. SIL Open Font License 1.1")
    Credit(tr("Building blocks"), "AndroidX, Jetpack Compose, Kotlin, Coil, OkHttp, Credential Manager, Firebase Cloud Messaging, Firebase Crashlytics. Apache License 2.0")
    Credit(tr("Reading shop pages"), "jsoup, Jonathan Hedley. MIT License")
    Credit(tr("Shop logos"), tr("Some are drawn from Simple Icons, CC0 1.0. Every logo belongs to its shop."))
    Credit(tr("Emoji names"), "Unicode emoji data, Unicode, Inc. Unicode License V3. unicode-emoji-json, Mu-An Chiou. MIT License")
    Head(tr("Full texts"))
    var open by remember { mutableStateOf(0) }
    listOf("Apache License 2.0" to R.raw.license_apache, "SIL Open Font License 1.1" to R.raw.license_ofl, "Unicode License V3, MIT License" to R.raw.license_unicode).forEachIndexed { i, (name, res) ->
        ValueLine(name, if (open == res) tr("Hide") else tr("Show")) { open = if (open == res) 0 else res }
        if (open == res) FullText(res)
    }
}

@Composable
private fun Credit(what: String, who: String) = Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
    Name(what)
    Small(who, Modifier.padding(top = 2.dp), size = 14f)
}

@Composable
private fun FullText(res: Int) {
    val ctx = LocalContext.current
    val text = remember(res) { try { ctx.resources.openRawResource(res).bufferedReader().use { it.readText() } } catch (e: java.io.IOException) { "" } }
    Text(text, Modifier.padding(top = 4.dp, bottom = 12.dp), fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 13.sp, color = ink.muted)
}

/** How often this phone asked the server, per kind of call: today and yesterday (hold the version in App settings). */
@Composable
internal fun ServerCallsSheet(onClose: () -> Unit) = Sheet(onClose, tr("Server calls")) {
    Calls.version // read, so the numbers follow
    val now = LocalDate.now()
    val today = Calls.day(now); val before = Calls.day(now.minusDays(1))
    Small(tr("How often this phone asked the server. Only counted on this phone, never sent."), size = 15f)
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 6.dp)) {
        Name(tr("All calls"), Modifier.weight(1f))
        Small(tr("%1\$d today, %2\$d yesterday", today.values.sum(), before.values.sum()), size = 15f)
    }
    (today.keys + before.keys).sortedByDescending { (today[it] ?: 0) + (before[it] ?: 0) }.forEach { kind ->
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
            Words(kind, Modifier.weight(1f).padding(end = 8.dp))
            Small("${today[kind] ?: 0} · ${before[kind] ?: 0}", size = 15f)
        }
    }
}
