package com.wishlist.app

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.ui.graphics.toArgb
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config as Robo

/**
 * The design styles: Quiet and Gen Z chaos (owner, 14 November 2026: every other style was removed; a new one is
 * made to the standard in docs/DESIGN-STYLES.md), each in light and dark and readable, and nobody stuck on a style
 * that was removed.
 */
@RunWith(RobolectricTestRunner::class)
@Robo(sdk = [34])
class LookTest {
    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05; val lb = b.luminance() + 0.05
        return if (la > lb) la / lb else lb / la
    }

    private val modes = listOf("light", "dark")

    /** Every removed style: Cyberpunk, Neobrutalism, Neumorphism (13 November 2026) and the twelve of 2.199–2.205. */
    private val removed = listOf(
        "neo", "neu", "cyber", "y2k", "retro", "pop", "grunge", "flat", "bauhaus", "doodle", "cottage", "japandi", "riso",
        "synth", "anthro", "swiss", "punk"
    )

    private fun every(check: (String, String, Look) -> Unit) {
        for (st in STYLES) for (m in modes) for (ac in ACCENTS.map { it.key }) check(st.key, "$m/$ac", lookFor(st.key, ac, m))
    }

    @Test fun theStylesAreTheOwnersChoice() {
        assertEquals(listOf("quiet", "chaos"), STYLES.map { it.key })
        for (old in removed) assertEquals(old, "quiet", styleFor(old).key)
        // Both take the accent you pick.
        assertNotEquals(lookFor("quiet", "pink", "light").accent, lookFor("quiet", "green", "light").accent)
    }

    @Test fun everyStyleHasItsOwnLightAndDark() {
        for (st in STYLES) {
            val l = lookFor(st.key, "blue", "light"); val d = lookFor(st.key, "blue", "dark")
            assertEquals(st.key, l.design); assertFalse(l.dark); assertTrue(d.dark)
            assertTrue("${st.key} light page is light", l.scheme.background.luminance() > 0.5f)
            assertTrue("${st.key} dark page is dark", d.scheme.background.luminance() < 0.1f)
            assertNotEquals(l.scheme.surfaceVariant, d.scheme.surfaceVariant)
            assertEquals(st.key, l.blobs.size, d.blobs.size)
            assertEquals(st.key, l.tints.size, d.tints.size)
        }
    }

    /** Text is at least 4.5 : 1 against what it sits on (docs/STYLE.md), in every style, mode and accent. */
    @Test fun textIsReadableEverywhere() {
        val bad = mutableListOf<String>()
        every { st, m, look ->
            val cs = look.scheme
            fun need(what: String, fg: Color, bg: Color, min: Double = 4.5) {
                val c = contrast(fg, bg)
                if (c < min) bad += "$st $m $what: ${"%.2f".format(c)}"
            }
            need("text on page", cs.onBackground, cs.background)
            need("text on card", cs.onSurface, cs.surfaceVariant)
            need("grey text on page", cs.onSurfaceVariant, cs.background)
            need("grey text on card", cs.onSurfaceVariant, cs.surfaceVariant)
            need("message bar", cs.inverseOnSurface, cs.inverseSurface)
            need("error on card", cs.error, cs.surfaceVariant)
            for (f in look.fills) {
                need("text on a card colour", look.cardInk(0), f.compositeOver(cs.background))
                need("grey text on a card colour", look.cardMuted(0), f.compositeOver(cs.background))
            }
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    /**
     * Quiet's polish (2.207, docs/styles/quiet.md): the text on your colour (buttons, the + and your chat bubbles), on
     * a chosen chip or tonal button, and on the light photo surface (in dark mode too) is at least 4.5 : 1, for every
     * colour you can pick.
     */
    @Test fun quietPartsAreReadable() {
        val bad = mutableListOf<String>()
        for (m in modes) for (ac in ACCENTS.map { it.key }) {
            val look = lookFor("quiet", ac, m)
            val cs = look.scheme
            fun need(what: String, fg: Color, bg: Color) {
                val c = contrast(fg, bg)
                if (c < 4.5) bad += "quiet $m/$ac $what: ${"%.2f".format(c)}"
            }
            need("button text", look.onAccent, look.accent)
            need("chosen chip and tonal button", cs.onPrimaryContainer, cs.primaryContainer)
            need("chosen chip text", look.chipContent(true), cs.primaryContainer)
            need("icon on the photo surface", look.photoInk, look.photoSurface(0))
            need("text button on a card", cs.primary, cs.surfaceVariant)
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
        // The photo surface is light in dark mode too (owner, 14 November 2026).
        assertTrue(lookFor("quiet", "blue", "dark").photoSurface(0).luminance() > 0.7f)
    }

    /**
     * The text in a bottom panel (your profile sheet, a wish's ⋮) reads on the panel in every style, mode and colour.
     * 2.207 left it black on Quiet's dark grey sheet (owner's screenshot, 15 November 2026).
     */
    @Test fun sheetTextIsReadable() {
        val bad = mutableListOf<String>()
        every { st, m, look ->
            val bg = sheetColor(look, look.scheme.surface)
            val c = contrast(sheetContent(look, bg), bg)
            if (c < 4.5) bad += "$st $m: ${"%.2f".format(c)}"
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
        // The dark sheet's text is light, never Android's default black.
        val dark = lookFor("quiet", "blue", "dark")
        assertTrue(sheetContent(dark, sheetColor(dark, dark.scheme.surface)).luminance() > 0.7f)
    }

    /** Lines that frame fields, tick boxes and chips stand out from the card (3 : 1 for parts you use). */
    @Test fun linesOfControlsAreVisible() {
        val bad = mutableListOf<String>()
        every { st, m, look ->
            val edge = if (st == "quiet") look.scheme.outline else look.line
            val c = contrast(edge, look.scheme.surfaceVariant)
            if (c < 3.0) bad += "$st $m: ${"%.2f".format(c)}"
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    /** A new start of the app (Repo loads once per start). */
    private fun fresh() {
        ListStore.reset(); WishlistDb.reset()
        Repo::class.java.getDeclaredField("loaded").apply { isAccessible = true }.setBoolean(Repo, false)
    }

    /** Someone who had a removed style gets Quiet, keeps light or dark and their accent; chaos stays chaos. */
    @Test fun aRemovedStyleBecomesQuiet() {
        val c = ApplicationProvider.getApplicationContext<android.app.Application>()
        val prefs = c.getSharedPreferences("wishlist", Context.MODE_PRIVATE)
        for (old in removed) {
            prefs.edit().clear().putBoolean("look_v2", true).putString("style", old).putString("theme", "dark")
                .putString("palette", "green").putString("colour_sets", "{\"$old\":\"x\"}").commit()
            fresh(); Repo.load(c)
            assertEquals(old, "quiet", Repo.design)
            assertEquals("dark", Repo.theme)
            assertEquals("green", Repo.palette)
            assertEquals("quiet", prefs.getString("style", null))
        }
        // Pink is gone since 17 November 2026 (five themes, owner): it becomes Berry, once.
        Repo.setLook(c, "chaos", "light", "teal")
        fresh(); Repo.load(c)
        assertEquals("chaos", Repo.design); assertEquals("light", Repo.theme); assertEquals("teal", Repo.palette)
        prefs.edit().putString("palette", "pink").commit()
        fresh(); Repo.load(c)
        assertEquals("berry", Repo.palette); assertEquals("berry", prefs.getString("palette", null))
    }

    // Owner, 22 November 2026: Move and Copy looked like one block in dark mode (the line was 52,53,57 on 50,51,55).
    // The line between rows in a group stays visible on the group in every style, theme and mode.
    @Test fun theLineBetweenRowsShows() = every { st, m, look ->
        val c = contrast(look.groupLine(), look.groupFill())
        assertTrue("$st $m: line between rows only ${"%.2f".format(c)} : 1", c >= 1.25)
    }

    // Owner, 22 November 2026: titles in light sheets came out grey (Quiet light has surface == surfaceVariant, and the
    // sheet took surfaceVariant's grey text). A plain sheet's text is the full text colour in every style and mode.
    @Test fun aPlainSheetsTextIsNotGrey() = every { st, m, look ->
        assertEquals("$st $m", look.scheme.onSurface, sheetContent(look, look.scheme.surface))
    }

    // Owner, 30 November 2026 (found 13 November): in Gen Z chaos's light mode, coloured text (unread chats, "Replying
    // to") with a bright accent read at only 2.8–3.8 : 1. It is now a darker shade of the accent (not ink): 4.5 : 1 on
    // the page and the cards, the same hue, and unchanged in dark mode and in Quiet.
    @Test fun chaosColouredTextIsADarkerShadeThatReads() {
        for (a in ACCENTS.map { it.key } + listOf("#FF8A00", "#C6FF00", "#FF2BD6", "#00E5FF")) {
            val look = lookFor("chaos", a, "light")
            val t = look.textAccent
            for (bg in listOf(look.page, look.card)) assertTrue("$a: ${"%.2f".format(contrast(t, bg))} : 1", contrast(t, bg) >= 4.5)
            val hsv = FloatArray(3); val want = FloatArray(3)
            android.graphics.Color.colorToHSV(t.toArgb(), hsv); android.graphics.Color.colorToHSV(look.accent.toArgb(), want)
            assertTrue("$a keeps its hue", Math.abs(hsv[0] - want[0]) < 6f || want[1] < 0.1f)
            assertEquals("$a: dark mode unchanged", lookFor("chaos", a, "dark").accent, lookFor("chaos", a, "dark").textAccent)
            assertEquals("$a: Quiet unchanged", lookFor("quiet", a, "light").accent, lookFor("quiet", a, "light").textAccent)
        }
    }
}
