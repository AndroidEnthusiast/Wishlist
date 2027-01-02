package com.wishlist.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.wishlist.app.LocalLook
import com.wishlist.app.Look
import com.wishlist.app.R
import com.wishlist.app.accentFor
import com.wishlist.app.scheme

/*
 * The colours and letters of the overhaul (owner, 1 January 2027; docs/decisions/overhaul.md, docs/designs/book):
 * one set for the calm style, one for Gen Z chaos. Screens only use [ink] and the parts in this package.
 */

/** Everything a screen paints with. */
class Ink(
    val chaos: Boolean, val dark: Boolean,
    val page: Color, val card: Color, val ink: Color, val muted: Color, val line: Color, val soft: Color,
    /** Your colour as words and ticks, and its pale wash behind something chosen. */
    val accent: Color, val tint: Color, val onTint: Color,
    val danger: Color, val onDanger: Color, val good: Color,
    /** The line around a field. */
    val edge: Color,
    /** What floats (menus, dialogs) and the soft shapes on it. */
    val raised: Color, val softRaised: Color,
    /** The one filled button. */
    val button: Color, val onButton: Color,
    /** Chaos: its hard shadow. */
    val shadow: Color
)

/** The accents of the calm style: a shade that reads as words, light and dark, and its wash. */
private class Shade(val light: Long, val lightWash: Long, val dark: Long, val darkWash: Long)
private val SHADES = mapOf(
    "blue" to Shade(0xFF0957D0, 0xFFDFE9FB, 0xFF79ADFF, 0xFF22324D),
    "indigo" to Shade(0xFF6A35C0, 0xFFECE3FB, 0xFFB79CFF, 0xFF30264A),
    "teal" to Shade(0xFF0B6D68, 0xFFD6EFEC, 0xFF4FD6CA, 0xFF163835),
    "berry" to Shade(0xFFA82058, 0xFFFBE1EA, 0xFFF58AB0, 0xFF452030),
    "green" to Shade(0xFF18743D, 0xFFD9F0E1, 0xFF6ED79C, 0xFF1A3A28)
)

/** Chaos's four loud colours. */
object Loud {
    val hot = Color(0xFFFF2BD6); val sun = Color(0xFFFFE600); val lime = Color(0xFFC6FF00)
    val mix = Color(0xFFFF8AE7); val sky = Color(0xFF90BCFF); val ink = Color(0xFF0D0D0D)
    val all = listOf(lime, sun, mix, sky)
}

/** The colour for [style] ("quiet" or "chaos"), the accent [key] and [mode] (light, dark or black). */
fun inkFor(style: String, key: String, mode: String): Ink {
    val dark = mode != "light"
    val black = mode == "black" || mode == "amoled"
    fun c(v: Long) = Color(v)
    val ac = accentFor(key)
    if (style == "chaos") {
        val ink = if (dark) Color.White else Loud.ink
        val page = if (black) Color.Black else if (dark) Loud.ink else c(0xFFFFF7E8)
        val card = if (dark) c(0xFF1B1B1B) else Color.White
        val btn = if (dark) c(ac.dark) else when (ac.key) { "teal" -> c(0xFF0F7A74); "green" -> c(0xFF1A7A41); else -> c(ac.light) }
        return Ink(
            true, dark, page, card, ink, if (dark) c(0xFFE6E6E6) else c(0xFF333333), ink, card, ink, Loud.lime, Loud.ink,
            if (dark) c(0xFFFF8B8B) else c(0xFFC0142B), if (dark) Loud.ink else Color.White, if (dark) c(0xFFA5F26B) else c(0xFF0D6B2E),
            ink, card, card, btn, if (dark) Loud.ink else Color.White, if (dark) Loud.hot else Loud.ink
        )
    }
    val s = SHADES[ac.key] ?: SHADES.getValue("blue")
    val accent = c(if (dark) s.dark else s.light)
    return if (dark) Ink(
        false, true, if (black) Color.Black else c(0xFF131313), c(0xFF1F1F1F), c(0xFFF6F5F3), c(0xFFAAA8A4), c(0xFF2F2E2E), c(0xFF272626),
        accent, c(s.darkWash), accent, c(0xFFFF8478), c(0xFF131313), c(0xFF7FD39B), c(0xFF66635F),
        c(0xFF262626), c(0xFF363636), c(0xFFF6F5F3), c(0xFF131313), Color.Black
    ) else Ink(
        false, false, c(0xFFF8F7F6), Color.White, c(0xFF191918), c(0xFF62605C), c(0xFFE2E0DC), c(0xFFECEBE8),
        accent, c(s.lightWash), accent, c(0xFFC62828), Color.White, c(0xFF1D6B3A), c(0xFFA5A29C),
        Color.White, c(0xFFECEBE8), c(0xFF191918), c(0xFFF8F7F6), Color.Black
    )
}

/** The colours of the screen you are in. */
val ink: Ink @Composable get() = LocalLook.current.ink

val nunito = FontFamily(
    Font(R.font.nunito_400, FontWeight.Normal), Font(R.font.nunito_600, FontWeight.SemiBold),
    Font(R.font.nunito_700, FontWeight.Bold), Font(R.font.nunito_800, FontWeight.ExtraBold)
)
/** Handwriting, for the small stamps of Gen Z chaos (the day in a chat, the version). */
val caveatFont = FontFamily(Font(R.font.caveat_700, FontWeight.Bold))
val bungeeFont = FontFamily(Font(R.font.bungee_400, FontWeight.Normal))
val bricolageFont = FontFamily(
    Font(R.font.bricolage_400, FontWeight.Normal), Font(R.font.bricolage_600, FontWeight.SemiBold), Font(R.font.bricolage_700, FontWeight.Bold)
)
/** The app's Look (Design.kt) in the overhaul's colours, so shared parts outside this package match. */
fun newLook(style: String, key: String, mode: String): Look {
    val k = inkFor(style, key, mode)
    val sc = scheme(
        k.dark, k.accent, if (k.dark) Loud.ink else Color.White, k.tint, k.onTint, k.page, k.card, k.ink, k.muted, k.edge, k.line, error = k.danger
    )
    val fills = listOf(k.card)
    return if (k.chaos) Look(
        "chaos", k.dark, sc, fills, Loud.all, k.ink, listOf(k.shadow),
        listOf(Loud.hot, Loud.sun, Loud.lime, k.ink.copy(alpha = if (k.dark) 0.12f else 0.15f)),
        bungeeFont, k.good, k.muted, accent = k.button, onAccent = k.onButton, page = k.page, card = k.card, raised = k.raised, ink = k
    ) else Look(
        "quiet", k.dark, sc, fills, listOf(photoMat(k)), k.line, listOf(Color.Black.copy(alpha = if (k.dark) 0.5f else 0.06f)), emptyList(),
        nunito, k.good, k.muted, accent = k.accent, onAccent = if (k.dark) Loud.ink else Color.White, page = k.page, card = k.card, raised = k.raised, ink = k
    )
}

/** What a shop photo lies on: one soft light grey, so white photo backgrounds melt into it. */
fun photoMat(k: Ink): Color = if (k.dark) Color(0xFFE5E5E4) else lerp(k.soft, Color.White, 0.25f)

/** The colour a choice in App settings stands for. */
internal fun shadeOf(key: String, dark: Boolean): Color = SHADES.getValue(key).let { Color(if (dark) it.dark else it.light) }
