package com.wishlist.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Sheets in Quiet show bare icons in your colour, no tinted squares (owner, 5 December 2026, Stage D3: "Bare icons
 * everywhere", as in the design reset's prototype), and a wish's ⋮ sheet shows the wish's name in ink, never grey.
 * Gen Z chaos keeps its tiles (it is the 2.312 app). App settings' rows (`ValueRow`) aren't sheets and keep theirs.
 */
class BareIconsTest {
    private fun src(f: String) = File("src/main/java/com/wishlist/app", f).readText()

    @Test fun sheetsUseBareIconsInQuiet() {
        val menu = src("MenuSheet.kt")
        assertTrue("a menu row: bare in Quiet", menu.contains("design == \"quiet\") BareIcon("))
        val sheet = src("WishSheet.kt")
        assertTrue("a sheet row: bare in Quiet", sheet.contains("else if (quiet) BareIcon("))
        assertFalse("no tinted tile left in a sheet row", sheet.contains("IconTile("))
        assertFalse("nor in \"+ New wishlist\" of Move or copy (2.326)", src("MoveChoose.kt").contains("IconTile"))
        val rows = src("Rows.kt")
        val bare = rows.substring(rows.indexOf("fun BareIcon("), rows.indexOf("fun ValueRow("))
        assertFalse("a bare icon has no square behind it", bare.contains("background(") || bare.contains("clip("))
    }

    @Test fun theWishsNameIsInInk() {
        val sheet = src("WishSheet.kt")
        val head = sheet.substring(sheet.indexOf("w.label, style = MaterialTheme.typography.titleMedium"))
        assertTrue(head.substringBefore("maxLines").contains("color = cs.onSurface"))
    }
}
