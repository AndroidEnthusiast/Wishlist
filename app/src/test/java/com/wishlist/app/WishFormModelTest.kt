package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Add / Edit wish form's state holder (the rebuild, 19 November 2026): the name rule, saving, the list, the page. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WishFormModelTest {
    private val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    private fun form(edit: Wish? = null, url: String = "") =
        WishFormState(ctx, edit, chooseList = false, fromShop = false, places = Places(), scope = kotlinx.coroutines.MainScope(), initialUrl = url).also { Repo.load(ctx) }

    @Test fun aLinkNeedsANameNothingAtAllToo() {
        val f = form(url = "https://example.com/p")
        assertFalse(f.save()); assertTrue(f.nameErr)
        val empty = form()
        assertFalse(empty.save()); assertTrue(empty.nameErr)
    }

    // Every wish needs a name, also one with only a photo (owner, 20 November 2026: Screenshot to wish).
    @Test fun aPhotoAloneIsNotEnough() {
        val f = form()
        f.image = "file:///nowhere/wish_1.jpg"
        assertFalse(f.save()); assertTrue(f.nameErr)
        f.title = "Shoes"
        assertTrue(f.save())
    }

    @Test fun savingAddsTheWish() {
        val f = form()
        f.title = "  Socks  "; f.price = "12,50"; f.star = true
        val before = Repo.myWishes.size
        assertTrue(f.save())
        val w = Repo.myWishes.first { it.title == "Socks" }
        assertEquals(before + 1, Repo.myWishes.size)
        assertEquals(12.5, w.price!!, 0.001); assertTrue(w.star)
    }

    @Test fun editingKeepsTheIdAndAnOldPriceOnlyWhenThePriceStayed() {
        val f0 = form(); f0.title = "Lamp"; f0.price = "30"; f0.save()
        val w = Repo.myWishes.first { it.title == "Lamp" }.copy(oldPrice = 40.0)
        val f = form(w); f.title = "Desk lamp"; assertTrue(f.save())
        assertEquals(40.0, Repo.myWishes.first { it.id == w.id }.oldPrice!!, 0.001)
        val g = form(Repo.myWishes.first { it.id == w.id }); g.price = "25"; g.save()
        assertEquals(null, Repo.myWishes.first { it.id == w.id }.oldPrice)
    }

    @Test fun whatAPageGaveFillsTheForm() {
        val f = form()
        f.useMeta(Meta("Board game", "", "https://x/p.jpg", 39.95, "EUR"))
        assertEquals("Board game", f.title); assertEquals("39.95", f.price); assertEquals("https://x/p.jpg", f.image)
        // A page that can't be read: the preview says so and you type the name and price (owner, 4 December 2026).
        f.useMeta(null)
        assertTrue(f.cantRead); assertEquals("", f.err)
    }

    @Test fun anotherListStartsWithoutACategory() {
        val f = form(); f.cat = "Home"
        f.pickTarget(MyLists.saveKey(Repo.openMine, false))
        assertEquals("", f.cat)
    }

    // Owner, 10 December 2026 (a Larson ring): "even if I want to add the price myself I can't". No price from the page:
    // a Price field shows under the message.
    @Test fun noPriceFromThePageOpensThePriceField() {
        val f = form()
        f.url = "https://shop.example/ring"
        f.useMeta(Meta("Ring", "", "", null, "USD"))
        assertTrue(f.askPrice); assertEquals("", f.price)
        assertFalse(f.priceToCheck)
        f.price = "349.99"
        assertTrue("the field stays while typing", f.askPrice)
        // A page with sizes at their own price: the size is chosen on the wish's page, no field (owner, 7 December 2026).
        val g = form(); g.url = "https://shop.example/ring"
        g.useMeta(Meta("Ring", "", "", null, "USD", sizes = listOf("S" to 1.0, "M" to 2.0)))
        assertFalse(g.askPrice)
        // A price that was read: no field, the preview has it.
        val h = form(); h.url = "https://shop.example/ring"
        h.useMeta(Meta("Ring", "", "", 349.99, "USD"))
        assertFalse(h.askPrice)
    }

    // Owner, 10 December 2026: when the page's words don't agree with the shop's data, the price is filled in and you
    // are asked to check it, with the Price field open.
    @Test fun aDoubtedPriceIsFilledInAndAskedToCheck() {
        val f = form()
        f.url = "https://shop.example/ring"
        f.useMeta(Meta("Ring", "", "", 349.99, "USD", check = "differs"))
        assertEquals("349.99", f.price)
        assertTrue(f.priceToCheck); assertTrue(f.askPrice); assertEquals("", f.err)
        // Typing another price: it's yours, the note goes.
        f.price = "325"
        assertFalse(f.priceToCheck)
    }

    // Owner, 10 December 2026: clearing the link left "We couldn't be sure of the price" behind.
    @Test fun clearingTheLinkClearsWhatWasSaidAboutItsPage() {
        val f = form()
        f.field = "https://shop.example/ring"; f.url = f.field
        f.useMeta(Meta("Ring", "", "", null, "USD"))
        f.err = "No price found on that page. Add it to track price drops."
        f.typed("")
        assertEquals("", f.err); assertFalse(f.priceAsked)
        // A name without a link: the Price field is there to type one.
        f.typed("Ring")
        assertTrue(f.askPrice)
    }
}
