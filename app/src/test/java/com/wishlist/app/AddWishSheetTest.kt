package com.wishlist.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The + sheet and Add a wish (design reset part 7, owner 4 December 2026; docs/decisions/design-reset.md "Part 7"):
 * the menu and Add a wish in one sheet (← back to the menu, ✕), one "Link or name" field, "Couldn't read this page",
 * Category in the wish's ⋮ and a wish added under a category filter getting that category. Since 16 December 2026 (owner,
 * after Giftful's form): labels above the boxes, the photo row, no More details.
 */
class AddWishSheetTest : NavigationBase() {
    private val ctx get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    private fun form(edit: Wish? = null, places: Places = Places()) =
        WishFormState(ctx, edit, chooseList = false, fromShop = false, places = places, scope = kotlinx.coroutines.MainScope(), initialUrl = "")
    private fun src(f: String) = File("src/main/java/com/wishlist/app", f).readText()

    @Test fun oneFieldForALinkOrAName() {
        assertEquals("https://example.com/lamp", linkIn("https://example.com/lamp"))
        assertEquals("typed without https", "https://www.ikea.com/nl/lamp", linkIn("www.ikea.com/nl/lamp"))
        for (name in listOf("Desk lamp", "a lamp from https", "Dr. Martens", "No.5 perfume")) assertEquals(name, null, linkIn(name))
    }

    // The Paste button (owner, 23 December 2026, after Giftful): always there while the field is empty.
    @Test fun pasteFillsInTheLinkOrTheName() {
        assertEquals("https://shop.example/p", pasteInto("Look at this: https://shop.example/p"))
        assertEquals("Blue scarf", pasteInto("  Blue\n scarf "))
        assertEquals(null, pasteInto(null)); assertEquals(null, pasteInto("  \n"))
        // The clipboard is read on a tap only (Android tells the person each time an app reads it).
        val s = src("ui/WishForm.kt")
        assertEquals(1, Regex("copiedText\\(ctx\\)").findAll(s).count())
        assertTrue(s.contains("Nothing to paste yet. Copy a link first."))
    }

    @Test fun aPageThatCantBeReadIsSaid() {
        val f = form()
        f.useMeta(Meta("", "", "", null, "EUR", blocked = true))
        assertTrue(f.cantRead)
        assertTrue(src("ui/WishForm.kt").contains("We couldn’t read this page. Fill in the name yourself; the link is saved."))
    }

    @Test fun somethingTypedMakesBackAsk() {
        val f = form()
        assertFalse(f.unsaved)
        f.nameTyped("Socks"); f.title = "Socks"
        assertTrue(f.unsaved)
        val w = Wish(5, "", "Mug", "", "", null, null, "EUR", "")
        val e = form(w)
        assertFalse(e.unsaved)
        e.qty = 2
        assertTrue(e.unsaved)
    }

    @Test fun aCategoryFilterGivesItsCategory() {
        compose.runOnUiThread { Repo.addCat(ctx, "Home") }
        val p = Places().apply { listCat = "Home"; listCatOf = Repo.openMine }
        val f = form(places = p)
        f.start(null, "", null)
        assertEquals("Home", f.cat)
        // Another list's filter doesn't count.
        val q = Places().apply { listCat = "Home"; listCatOf = "elsewhere" }
        val g = form(places = q); g.start(null, "", null)
        assertEquals("", g.cat)
    }

}
