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

    @Test fun theMenuThenAddAWishInTheSameSheet() {
        tap("Add wish")
        shows("Save wishes from any shop")
        tap("Add a wish")
        shows("Link or name")
        compose.onAllNodes(hasText("Save wishes from any shop")).assertCountEquals(0)
        // ← goes back to the menu, without closing the sheet.
        tap("Back to the menu")
        shows("Save wishes from any shop"); shows("Import wishes from another app")
    }

    @Test fun oneFieldForALinkOrAName() {
        val f = form()
        f.typed("Desk lamp")
        assertEquals("Desk lamp", f.title); assertEquals("", f.url)
        // A link typed by hand (not pasted) waits for the keyboard's Done.
        f.field = "https://example.com/lam"
        f.typed("https://example.com/lamp")
        assertEquals("https://example.com/lamp", f.url); assertFalse(f.busy)
        // Back to a name: the link goes.
        f.typed("Lamp")
        assertEquals("", f.url); assertEquals("Lamp", f.title)
        assertTrue(looksLikeLink("https://shop.example/p")); assertFalse(looksLikeLink("a lamp from https"))
    }

    // The Paste button (owner, 23 December 2026, after Giftful): always there while the field is empty.
    @Test fun pasteFillsInTheLinkOrTheName() {
        assertEquals("https://shop.example/p", pasteInto("Look at this: https://shop.example/p"))
        assertEquals("Blue scarf", pasteInto("  Blue\n scarf "))
        assertEquals(null, pasteInto(null)); assertEquals(null, pasteInto("  \n"))
        val f = form()
        f.paste(null)
        assertTrue(f.nothingToPaste); assertEquals("", f.field)
        f.paste("Blue scarf")
        assertFalse(f.nothingToPaste); assertEquals("Blue scarf", f.title); assertEquals("", f.url)
        f.typed("")
        assertEquals("✕ empties it", "", f.title)
        f.paste("https://shop.example/p")
        assertEquals("https://shop.example/p", f.url); assertTrue("reads the page at once", f.busy)
        f.typed("")
        assertEquals("", f.url); assertFalse(f.busy)
        // The clipboard is read on a tap only (Android tells the person each time an app reads it).
        val s = src("AddWish.kt")
        assertEquals(1, Regex("copiedText\\(ctx\\)").findAll(s).count())
        assertTrue(s.contains("PasteButton { st.paste(copiedText(ctx)) }"))
    }

    @Test fun theNameFieldFollowsTheLinkOrNameBox() {
        val f = form()
        f.typed("Lamp")
        f.nameTyped("Desk lamp")
        assertEquals("with no link the field holds the name", "Desk lamp", f.field)
        f.field = "https://example.com/p"; f.nameTyped("Lamp")
        assertEquals("a link stays", "https://example.com/p", f.field)
        assertEquals("example.com", shopOf("https://www.example.com/p?x=1"))
    }

    @Test fun aPageThatCantBeReadIsSaid() {
        val f = form()
        f.useMeta(Meta("", "", "", null, "EUR", blocked = true))
        assertTrue(f.cantRead)
        assertTrue(src("AddWish.kt").contains("Couldn’t read this page. Fill in the name and price, or share a screenshot."))
    }

    @Test fun somethingTypedMakesBackAsk() {
        val f = form()
        assertFalse(f.unsaved)
        f.typed("Socks")
        assertTrue(f.unsaved)
        val w = Wish(5, "", "Mug", "", "", null, null, "EUR", "")
        val e = form(w)
        assertFalse(e.unsaved)
        e.qty = 2
        assertTrue(e.unsaved)
    }

    // Owner, 16 December 2026: "the more details thing can go. I want adding a wish to be simple and clean." Size as
    // chips when the shop has sizes, Private for your own lists, How many and Category only in Edit wish.
    @Test fun noMoreDetailsSizeChipsAndExtrasOnlyInEdit() {
        val form = src("AddWish.kt"); val parts = src("AddWishParts.kt")
        for (gone in listOf("More details", "AddMoreDetails(", "WishPreview(", "AddPhotoBox(", "Tap to add the name"))
            assertFalse(gone, form.contains(gone) || parts.contains(gone))
        assertTrue(form.contains("if (Shared.active == null) PrivateRow("))
        assertTrue(parts.contains("Private wish: only visible to you"))
        assertTrue(form.contains("if (edit != null) EditExtras("))
        assertTrue(parts.contains("CategoryField(st.cat") && parts.contains("QuantityField(st.qty)"))
        assertTrue(form.contains("if (st.newCatDlg) CategoryDialog(") && form.contains("if (st.editCats) EditCategoriesScreen("))
        assertTrue("Size only as the shop's chips", parts.contains("FilterChip(selected = on") && !parts.contains("SizeField("))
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

    @Test fun categoryIsInTheWishsMenu() {
        val w = Wish(9, "", "Vase", "", "", null, null, "EUR", "")
        val rows = wishSheetRows(w, WishActions(onEdit = {}, onMove = {}, own = true, category = true))
        assertEquals(listOf("bought", "received", "edit", "share", "move", "category", "private"), rows)
        assertFalse("no Category on someone else's list", "category" in wishSheetRows(w, WishActions(shareAsIdea = true, category = true)))
        assertFalse("the sheet stays open and shows the categories", sheetRowCloses("category", w))
        assertEquals("No category", categoryDetail(""))
        compose.runOnUiThread {
            Repo.addCat(ctx, "Home")
            Repo.addMine(ctx, w)
            setWishCategory(ctx, Repo.myWishes.first { it.id == 9L }, "Home")
        }
        assertEquals("Home", Repo.myWishes.first { it.id == 9L }.category)
    }

    @Test fun theSheetIsAMenuThenAForm() {
        val sheet = src("PlusSheet.kt")
        assertTrue(sheet.contains("menu = !adding"))
        assertTrue(src("ThemedSheets.kt").contains("formSheetMayHide(it, allowed || menuNow)"))
        assertTrue(src("AppPopups.kt").contains("if (a.plusMenu || a.adding) PlusSheet(a)"))
        // Edit and Screenshot to wish use the same page.
        assertTrue(src("AddWish.kt").contains("FormSheetHost(onClose) {\n        WishFormPage("))
        compose.onAllNodes(hasText("Add wish")).onFirst()
    }
}
