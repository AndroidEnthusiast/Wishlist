package com.wishlist.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

/* Words on screen (the overhaul): Nunito, or Gen Z chaos's Bungee, Bricolage Grotesque and Caveat. */

val W4 = FontWeight.Normal
val W6 = FontWeight.SemiBold
val W7 = FontWeight.Bold

/** The style of ordinary words: [size] in sp, a calm line height, figures of equal width. */
fun Ink.words(size: Float = 15f, weight: FontWeight = W4, color: Color = ink, line: Float = 1.42f) = TextStyle(
    color = color, fontSize = size.sp, lineHeight = (size * line).sp, fontWeight = weight,
    fontFamily = if (chaos) bricolageFont else nunito, fontFeatureSettings = "tnum"
)

/** The style of a title. Bungee is wide, so chaos draws it smaller. */
fun Ink.title(size: Float = 20f, color: Color = ink) = TextStyle(
    color = color, fontSize = (if (chaos) size * 0.84f else size).sp, lineHeight = (size * (if (chaos) 1.04f else 1.18f)).sp,
    fontWeight = if (chaos) W4 else W7, letterSpacing = if (chaos) 0.sp else (size * -0.01f).sp,
    fontFamily = if (chaos) bungeeFont else nunito
)

/** Ordinary words. */
@Composable
fun Words(
    text: String, modifier: Modifier = Modifier, size: Float = 15f, weight: FontWeight = W4, color: Color = Color.Unspecified,
    max: Int = Int.MAX_VALUE, align: TextAlign? = null, line: Float = 1.42f, strike: Boolean = false
) {
    val k = ink
    androidx.compose.material3.Text(
        text, modifier, style = k.words(size, weight, if (color == Color.Unspecified) k.ink else color, line), maxLines = max,
        overflow = TextOverflow.Ellipsis, textAlign = align, textDecoration = if (strike) TextDecoration.LineThrough else null
    )
}

@Composable
fun Words(text: AnnotatedString, modifier: Modifier = Modifier, size: Float = 15f, color: Color = Color.Unspecified, max: Int = Int.MAX_VALUE, align: TextAlign? = null) {
    val k = ink
    androidx.compose.material3.Text(
        text, modifier, style = k.words(size, W4, if (color == Color.Unspecified) k.ink else color), maxLines = max,
        overflow = TextOverflow.Ellipsis, textAlign = align
    )
}

/** A name: the same letters, a little heavier. */
@Composable
fun Name(text: String, modifier: Modifier = Modifier, size: Float = 16f, color: Color = Color.Unspecified, max: Int = 2, align: TextAlign? = null) =
    Words(text, modifier, size, W6, color, max, align, line = 1.3f)

/** The quieter second line. */
@Composable
fun Small(text: String, modifier: Modifier = Modifier, size: Float = 14f, color: Color = Color.Unspecified, max: Int = Int.MAX_VALUE, align: TextAlign? = null, weight: FontWeight = W4) =
    Words(text, modifier, size, weight, if (color == Color.Unspecified) ink.muted else color, max, align, line = 1.38f)

/** A small stamp: the day in a chat, the app's version. Gen Z chaos writes it by hand. */
@Composable
fun Stamp(text: String, modifier: Modifier = Modifier, size: Float = 13f, align: TextAlign? = null) {
    val k = ink
    if (!k.chaos) Small(text, modifier, size, align = align)
    else androidx.compose.material3.Text(text, modifier, style = TextStyle(color = k.ink, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = W7, fontFamily = caveatFont), textAlign = align)
}

/** A screen's title (30) or a section's (20): a heading for TalkBack. */
@Composable
fun Title(text: String, modifier: Modifier = Modifier, size: Float = 20f, color: Color = Color.Unspecified, max: Int = 3, align: TextAlign? = null) {
    val k = ink
    androidx.compose.material3.Text(
        text, modifier.semantics { heading() }, style = k.title(size, if (color == Color.Unspecified) k.ink else color),
        maxLines = max, overflow = TextOverflow.Ellipsis, textAlign = align
    )
}

/** Material's type scale in the overhaul's letters, for the shared parts outside this package. */
fun materialType(design: String): androidx.compose.material3.Typography {
    val k = inkFor(design, "blue", "light")
    fun t(s: Float) = k.title(s).copy(color = Color.Unspecified)
    fun w(s: Float, f: FontWeight = W4) = k.words(s, f).copy(color = Color.Unspecified)
    return androidx.compose.material3.Typography(
        displayLarge = t(48f), displayMedium = t(40f), displaySmall = t(34f), headlineLarge = t(30f), headlineMedium = t(28f), headlineSmall = t(26f),
        titleLarge = t(20f), titleMedium = w(17f, W6), titleSmall = w(16f, W6), bodyLarge = w(16f), bodyMedium = w(15f), bodySmall = w(13.5f),
        labelLarge = w(15f, W6), labelMedium = w(13.5f, W6), labelSmall = w(12.5f, W6)
    )
}
