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
 * the menu and Add a wish in one sheet (← back to the menu, ✕), one "Link or name" field, the preview you tap to change
 * the name and price, "Couldn't read this page", More details as the prototype's, Category in the wish's ⋮ and a wish
 * added under a category filter getting that category.
 */
class AddWishSheetTest : NavigationBase() {
    private val ctx get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    private fun form(edit: Wish? = null, places: Places = Places()) =
        WishFormState(ctx, edit, chooseList = false, fromShop = false, places = places, scope = kotlinx.coroutines.MainScope(), initialUrl = "")
    private fun src(f: String) = File("src/main/java/com/wishlist/app", f).readText()

    @Test fun theMenuThenAddAWishInTheSameSheet() {
        tap("Add wish")
        shows("New wishlist")
        tap("Add a wish")
        shows("Link or name")
        compose.onAllNodes(hasText("New wishlist")).assertCountEquals(0)
        // ← goes back to the menu, without closing the sheet.
        tap("Back to the menu")
        shows("New wishlist"); shows("Import wishes")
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

    @Test fun thePreviewChangesTheNameAndFollowsTheField() {
        val f = form()
        f.typed("Lamp")
        f.nameTyped("Desk lamp")
        assertEquals("with no link the field holds the name", "Desk lamp", f.field)
        f.field = "https://example.com/p"; f.nameTyped("Lamp")
        assertEquals("a link stays", "https://example.com/p", f.field)
        assertEquals("example.com", shopOf("https://www.example.com/p?x=1"))
        assertEquals("Paste a link and the name, photo and price fill in by themselves.", previewHint(false, false))
        assertEquals("Reading the shop page…", previewHint(true, true))
    }

    @Test fun aPageThatCantBeReadIsSaidInThePreview() {
        val f = form()
        f.useMeta(Meta("", "", "", null, "EUR", blocked = true))
        assertTrue(f.cantRead)
        assertEquals("Couldn’t read this page. Tap to add the name and price, or share a screenshot.", previewHint(false, f.cantRead))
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

    @Test fun moreDetailsIsThePrototypes() {
        assertEquals("Size M · 2× · Note · Private", moreDetailsSummary("M", 2, "Black", true))
        assertEquals("Books · Size M", moreDetailsSummary("M", 1, "", false, "Books"))
        val add = src("AddWishParts.kt")
        for (t in listOf("Category, size, how many, a note, private", "SizeField(", "QuantityField(", "tr(\"Note\")", "PrivacyEye("))
            assertTrue(t, add.contains(t))
        // Category is back in the form, under More details (owner, 6 December 2026), with New / Edit categories.
        assertTrue(add.contains("CategoryField(st.cat"))
        val form = src("AddWish.kt")
        assertTrue(form.contains("if (st.newCatDlg) CategoryDialog(") && form.contains("if (st.editCats) EditCategoriesScreen("))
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
