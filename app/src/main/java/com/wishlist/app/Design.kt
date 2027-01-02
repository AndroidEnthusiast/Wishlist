package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily

/*
 * The look of the app (since 2.97, owner): one signature look, **Quiet** (calm and precise, like Apple Wallet and
 * Photos: one clean typeface, bold tight headings, grouped white cards on a soft grey page, true black in dark), and
 * **Gen Z chaos** (chaos maximalism: clashing hot pink, lime and yellow, tilted cards, thick lines, Bungee headings,
 * handwritten Caveat labels, polka dots; saved as it was in 2.198 in themes/gen-z-chaos). Both have light and dark
 * ([Repo.theme]) and the accent colour you pick ([ACCENTS], [Repo.palette]).
 * History: Neobrutalism, Neumorphism and Cyberpunk went on 13 November 2026; twelve more styles (2.199–2.205) were
 * removed on 14 November 2026 (owner: not to a professional standard). A new design style is made the way
 * docs/DESIGN-STYLES.md describes, one at a time.
 * Split in the rebuild (owner, 19 November 2026): the type scale is DesignType.kt, the shapes, card colours, shadows
 * and surfaces DesignShapes.kt; this file keeps the styles, the accent colours and [Look].
 */

/** A style: its key ([Repo.design]), its name and one line about it (the Themer). */
class StyleInfo(val key: String, val name: String, val about: String)

val STYLES: List<StyleInfo> = listOf(
    StyleInfo("quiet", "Quiet", "Calm and precise: clean cards on a soft grey page, bold headings, true black in dark."),
    StyleInfo("chaos", "Gen Z chaos", "Full chaos: clashing colours, tilted cards, stickers and handwriting.")
)

/** The style with this key, or Quiet (also for the styles that were removed). */
fun styleFor(key: String): StyleInfo = STYLES.firstOrNull { it.key == key } ?: STYLES[0]

/** An accent colour: the tone for light and the (lighter) tone for dark. */
class Accent(val key: String, val name: String, val light: Long, val dark: Long)

/**
 * The five themes (owner, 17 November 2026, plan step 5): each tints the whole app gently (page, cards, panels, the
 * wordmark) in light and dark; Gen Z chaos is the sixth. The keys stay the old accents' so nobody's choice is lost.
 * Berry, the app's own colour, is first and the default for new people.
 */
val ACCENTS: List<Accent> = listOf(
    Accent("berry", "Berry", 0xFFB0245A, 0xFFF0679A),
    Accent("blue", "Ocean", 0xFF0A6CFF, 0xFF4D94FF),
    Accent("green", "Forest", 0xFF1F9D55, 0xFF4CC08A),
    // Teal replaced Amber (owner, 18 November 2026: no brownish colours); an Amber choice becomes Teal.
    Accent("teal", "Teal", 0xFF0F8A84, 0xFF3FD3C6),
    Accent("indigo", "Lilac", 0xFF7A3FD1, 0xFFB79CFF)
)

/**
 * The theme for any colour stored before 17 November 2026 (Pink, the colour wheel's "#RRGGBB"): the closest of the
 * five by hue, once (Repo.load). A key of the five stays itself.
 */
fun closestTheme(key: String): String {
    if (ACCENTS.any { it.key == key }) return key
    if (key == "pink") return "berry"
    if (key == "orange") return "teal"
    val own = customAccent(key) ?: return ACCENTS[0].key
    fun hue(c: Color): Float {
        val r = c.red; val g = c.green; val b = c.blue
        val max = maxOf(r, g, b); val min = minOf(r, g, b); val d = max - min
        if (d < 0.0001f) return 0f
        val h = when (max) { r -> ((g - b) / d) % 6f; g -> (b - r) / d + 2f; else -> (r - g) / d + 4f } * 60f
        return if (h < 0) h + 360f else h
    }
    val h = hue(Color(own.light))
    return ACCENTS.minBy { val d = kotlin.math.abs(hue(Color(it.light)) - h); minOf(d, 360f - d) }.key
}

fun accentFor(key: String): Accent = ACCENTS.firstOrNull { it.key == key } ?: accentForTheme(closestTheme(key))
private fun accentForTheme(key: String): Accent = ACCENTS.first { it.key == key }

/**
 * Any colour (owner, 2.101): picked on the colour ball in the Themer and stored as "#RRGGBB". The same colour in light
 * and in dark (owner, 2.102: what you pick is what you get).
 */
fun customAccent(key: String): Accent? {
    if (!Regex("#[0-9A-Fa-f]{6}").matches(key)) return null
    val argb = 0xFF000000L or key.substring(1).toLong(16)
    return Accent(key.uppercase(), "Your colour", argb, argb)
}

/** Everything the screens need to draw the chosen look. Get it with LocalLook.current. */
class Look(
    /** "quiet" or "chaos". */
    val design: String,
    val dark: Boolean,
    val scheme: ColorScheme,
    /** Card colours, used in turn. */
    val fills: List<Color>,
    /** Soft colours behind pictures, used in turn. */
    val tints: List<Color>,
    /** Lines: hairlines (Quiet), thick ink (chaos). */
    val line: Color,
    /** Shadow colours: the hard shadow (chaos), the soft shadow (Quiet). */
    val shadows: List<Color>,
    /** Colours of what is drawn behind the screens (chaos's circles and dots). */
    val blobs: List<Color>,
    /** The font of names, headings and prices. */
    val display: FontFamily?,
    /** A cheaper price (red, a sale) and a dearer one (grey). */
    val drop: Color,
    val rise: Color,
    /** The colour of filled blocks (buttons, the chosen chip, Add wish, the + buttons) and what goes on them. */
    val accent: Color = scheme.primary,
    val onAccent: Color = scheme.onPrimary,
    /** Quiet's page, cards and what floats (bars, panels), tinted by the theme (17 November 2026). */
    val page: Color = scheme.background,
    val card: Color = scheme.surface,
    val raised: Color = scheme.surface,
    /** The overhaul's colours (ui/Ink.kt, owner 1 January 2027). */
    val ink: com.wishlist.app.ui.Ink = com.wishlist.app.ui.inkFor(design, "blue", if (dark) "dark" else "light")
) {
    /** The signature look. (Kept under the old name: "classic" meant the plain standard look.) */
    val classic: Boolean get() = design == "quiet"
}

val LocalLook = staticCompositionLocalOf { lookFor("quiet", "blue", "light") }

private fun mix(a: Color, b: Color, t: Float) = lerp(a, b, t)
internal fun pick(id: Long, n: Int) = Math.floorMod(id, n.toLong()).toInt()
/** All the colours of a scheme from a few, plus the surface steps that menus and dialogs use. */
internal fun scheme(
    dark: Boolean, primary: Color, onPrimary: Color, container: Color, onContainer: Color,
    bg: Color, surface: Color, text: Color, muted: Color, outline: Color, outlineVariant: Color,
    error: Color? = null
): ColorScheme {
    val step = { t: Float -> mix(bg, text, t) }
    val s = if (!dark) lightColorScheme(
        primary = primary, onPrimary = onPrimary, primaryContainer = container, onPrimaryContainer = onContainer,
        secondary = primary, onSecondary = onPrimary, secondaryContainer = container, onSecondaryContainer = onContainer,
        tertiary = primary, onTertiary = onPrimary, tertiaryContainer = container, onTertiaryContainer = onContainer,
        background = bg, onBackground = text, surface = bg, onSurface = text,
        surfaceVariant = surface, onSurfaceVariant = muted, outline = outline, outlineVariant = outlineVariant,
        surfaceTint = Color.Transparent, inverseSurface = text, inverseOnSurface = bg, inversePrimary = container,
        surfaceBright = surface, surfaceDim = step(0.06f),
        surfaceContainerLowest = surface, surfaceContainerLow = surface, surfaceContainer = surface,
        surfaceContainerHigh = surface, surfaceContainerHighest = step(0.06f)
    ) else darkColorScheme(
        primary = primary, onPrimary = onPrimary, primaryContainer = container, onPrimaryContainer = onContainer,
        secondary = primary, onSecondary = onPrimary, secondaryContainer = container, onSecondaryContainer = onContainer,
        tertiary = primary, onTertiary = onPrimary, tertiaryContainer = container, onTertiaryContainer = onContainer,
        background = bg, onBackground = text, surface = bg, onSurface = text,
        surfaceVariant = surface, onSurfaceVariant = muted, outline = outline, outlineVariant = outlineVariant,
        surfaceTint = Color.Transparent, inverseSurface = text, inverseOnSurface = bg, inversePrimary = container,
        surfaceBright = step(0.12f), surfaceDim = bg,
        surfaceContainerLowest = bg, surfaceContainerLow = surface, surfaceContainer = surface,
        surfaceContainerHigh = surface, surfaceContainerHighest = step(0.14f)
    )
    return if (error == null) s else s.copy(error = error)
}

/**
 * The look for a style ([style], one of [STYLES]), an accent ([accentKey], one of [ACCENTS] or "#RRGGBB") and a mode
 * ("light" or "dark"; anything else counts as dark).
 */
fun lookFor(style: String, accentKey: String, mode: String): Look =
    com.wishlist.app.ui.newLook(styleFor(style).key, accentKey, mode)
