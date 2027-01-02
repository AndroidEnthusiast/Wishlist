package com.wishlist.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.wishlist.app.ui.Ink
import com.wishlist.app.ui.inkFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The look of the overhaul (docs/STYLE.md, January 2027): colours that read, one set of parts, one word per thing.
 * These read the code or the colours, so they take no time; the pictures are in NewAppScreenshotTest.
 */
class NewLookTest {
    private val ui = File("src/main/java/com/wishlist/app/ui").listFiles()!!.filter { it.name.endsWith(".kt") }

    private fun ratio(a: Color, b: Color): Float { val x = a.luminance() + 0.05f; val y = b.luminance() + 0.05f; return maxOf(x, y) / minOf(x, y) }

    private fun every(check: (String, Ink, (String, Color, Color, Float) -> Unit) -> Unit) {
        val bad = mutableListOf<String>()
        for (st in listOf("quiet", "chaos")) for (ac in ACCENTS) for (m in listOf("light", "dark", "black")) {
            val name = "$st ${ac.key} $m"
            check(name, inkFor(st, ac.key, m)) { what, fg, bg, min -> if (ratio(fg, bg) < min) bad += "$name $what: ${"%.2f".format(ratio(fg, bg))}" }
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    /** Words are at least 4.5 : 1 on whatever they lie on. */
    @Test fun wordsReadEverywhere() = every { _, k, need ->
        for ((where, bg) in listOf("page" to k.page, "card" to k.card, "menu" to k.raised, "soft shape" to k.soft)) {
            need("words on a $where", k.ink, bg, 4.5f)
            need("grey words on a $where", k.muted, bg, 4.5f)
            need("red on a $where", k.danger, bg, 4.5f)
        }
        need("green on the page", k.good, k.page, 4.5f)
        need("a button's words", k.onButton, k.button, 4.5f)
        need("a red button's words", k.onDanger, k.danger, 4.5f)
        need("what is chosen", k.onTint, k.tint, 4.5f)
        if (!k.chaos) need("your colour as words", k.accent, k.page, 4.5f)
    }

    /** Icons and the line around a box need 3 : 1; a soft shape only has to be told apart by what is on it. */
    @Test fun iconsShow() = every { _, k, need ->
        if (!k.chaos) { need("the + in the bar", k.accent, k.tint, 3f); need("a tick", k.accent, k.page, 3f) }
        else need("the + in the bar", k.onButton, k.button, 3f)
    }

    @Test fun calmIsGreyWithYourColourOnTheParts() {
        fun chroma(c: Color) = maxOf(c.red, c.green, c.blue) - minOf(c.red, c.green, c.blue)
        for (ac in ACCENTS) for (m in listOf("light", "dark", "black")) {
            val k = inkFor("quiet", ac.key, m)
            for (bg in listOf(k.page, k.card, k.raised, k.soft)) assertTrue("${ac.key} $m: grey, not coloured", chroma(bg) <= 0.025f)
            assertTrue("${ac.key} $m: your colour is a colour", chroma(k.accent) >= 0.25f)
        }
        for (st in listOf("quiet", "chaos")) assertEquals("Black is pure black", Color.Black, inkFor(st, "blue", "black").page)
    }

    /** Every screen is made of the app's own parts: none of Material's bars, menus, buttons, dialogs or spinners. */
    @Test fun onlyOurOwnParts() {
        val old = listOf(
            "TopAppBar", "CenterAlignedTopAppBar", "NavigationBar", "DropdownMenu", "DropdownMenuItem", "AlertDialog", "ModalBottomSheet", "FloatingActionButton",
            "FilledIconButton", "OutlinedButton", "OutlinedTextField", "TextField", "FilterChip", "AssistChip", "TabRow", "CircularProgressIndicator", "LinearProgressIndicator", "Checkbox", "RadioButton", "Switch"
        )
        // The one spinner is the app's own part (Spinner in Buttons.kt).
        val hits = ui.filter { it.name != "Buttons.kt" }.flatMap { f -> old.filter { Regex("(?<![.\\w])$it\\(").containsMatchIn(f.readText()) || "material3.$it(" in f.readText() }.map { "${f.name}: $it" } }
        assertTrue("use the parts in ui/ (docs/STYLE.md): $hits", hits.isEmpty())
    }

    /** One word per thing (owner: "UX writing is imperative"): these words are never on a screen. */
    @Test fun oneWordPerThing() {
        val never = listOf(
            "No thanks", "co-op", "collab", "Most wanted", "Gifts I reserved", "Owned", "Gift list", "in the app’s browser", "No problem",
            "Shopping list", "Secret Santa", "birthdays", "occasion", "Iconic"
        )
        val all = (ui + File("src/main/java/com/wishlist/app").listFiles()!!.filter { it.name.endsWith(".kt") })
        val said = Regex("""tr\("((?:[^"\\]|\\.)*)"""")
        val hits = all.flatMap { f -> said.findAll(f.readText()).map { it.groupValues[1] }.filter { t -> never.any { t.contains(it, ignoreCase = true) } }.map { "${f.name}: $it" }.toList() }
        assertTrue(hits.joinToString("\n"), hits.isEmpty())
    }

    /** What removes, deletes or leaves is red, everywhere. */
    @Test fun whatRemovesIsRed() {
        val row = Regex("""(?:Choice|ValueLine|PlainButton)\(tr\("(?:Delete|Leave|Remove|Empty|Block)(?: [^"]*)?"\)[^\n]*""")
        val bad = ui.flatMap { f -> row.findAll(f.readText()).map { it.value }.filter { "danger = true" !in it && "Remove the date" !in it }.map { "${f.name}: ${it.take(90)}" }.toList() }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    /** A round edge around a row of words cuts letters off (the "6" of "6 wishes", 3.0): clip only what has a colour or a picture. */
    @Test fun nothingCutsWords() {
        val bad = ui.flatMap { f -> Regex("""fillMaxWidth\(\)[^\n]*?\.clip\([^\n]*?\)\)\.tap\(label""").findAll(f.readText()).map { "${f.name}: ${it.value.take(80)}" }.toList() }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    /** Chaos's circles behind a page: the side ones stay out of the words' way, the pink one is read over. */
    @Test fun wordsReadOnTheCircles() {
        assertTrue(com.wishlist.app.ui.PEEK < 20)
        for (m in listOf("light", "dark", "black")) {
            val k = inkFor("chaos", "blue", m)
            val pink = com.wishlist.app.ui.Loud.hot.copy(alpha = if (k.dark) com.wishlist.app.ui.PINK_DARK else .85f).compositeOver(k.page)
            assertTrue("$m: ${ratio(k.ink, pink)}", ratio(k.ink, pink) >= 4.5f)
        }
    }
}
