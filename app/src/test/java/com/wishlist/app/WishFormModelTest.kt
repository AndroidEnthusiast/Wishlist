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
    private fun src(f: String) = java.io.File("src/main/java/com/wishlist/app", f).readText()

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

    // Owner, 10 December 2026 (a Larson ring): "even if I want to add the price myself I can't". Since 16 December 2026
    // the Price box is always in the form (labels above the boxes); a page without a price leaves it empty to type.
    @Test fun noPriceFromThePageLeavesThePriceToType() {
        val f = form()
        f.url = "https://shop.example/ring"
        f.useMeta(Meta("Ring", "", "", null, "USD"))
        assertEquals("", f.price); assertFalse(f.priceToCheck)
        assertTrue(src("AddWish.kt").contains("PriceField(st, Modifier.weight(1f))"))
        val h = form(); h.url = "https://shop.example/ring"
        h.useMeta(Meta("Ring", "", "", 349.99, "USD"))
        assertEquals("349.99", h.price)
    }

    // Owner, 10 December 2026: when the page's words don't agree with the shop's data, the price is filled in and you
    // are asked to check it.
    @Test fun aDoubtedPriceIsFilledInAndAskedToCheck() {
        val f = form()
        f.url = "https://shop.example/ring"
        f.useMeta(Meta("Ring", "", "", 349.99, "USD", check = "differs"))
        assertEquals("349.99", f.price)
        assertTrue(f.priceToCheck); assertEquals("", f.err)
        // Typing another price: it's yours, the note goes.
        f.price = "325"
        assertFalse(f.priceToCheck)
    }

    // Owner, 10 December 2026: clearing the link left "We couldn't be sure of the price" behind.
    @Test fun clearingTheLinkClearsWhatWasSaidAboutItsPage() {
        val f = form()
        f.field = "https://shop.example/ring"; f.url = f.field
        f.useMeta(Meta("Ring", "", "https://img.example/r.jpg", null, "USD", images = listOf("https://img.example/r.jpg", "https://img.example/r2.jpg")))
        f.err = "No price found on that page. Add it to track price drops."
        f.typed("")
        assertEquals("", f.err)
        assertTrue("the old product's photos go with its link", f.photos.isEmpty())
    }

    // The photo row (owner, 16 December 2026, after Giftful): the shop's own photos, up to 5, the chosen one is the
    // wish's photo, your own photo joins the row.
    @Test fun thePhotoRowOffersTheShopsPhotos() {
        val f = form()
        f.url = "https://shop.example/cardigan"
        val imgs = (1..7).map { "https://img.example/c$it.jpg" }
        f.useMeta(Meta("Cardigan", "", imgs[0], 34.99, "EUR", images = imgs))
        assertEquals("at most 5, the main photo first", imgs.take(5), f.choices)
        assertEquals(imgs[0], f.image)
        f.choosePhoto(imgs[2])
        assertEquals(imgs[2], f.image)
        // A shop that gives no list: its one photo.
        val g = form(); g.url = "https://shop.example/mug"
        g.useMeta(Meta("Mug", "", "https://img.example/m.jpg", 9.0, "EUR"))
        assertEquals(listOf("https://img.example/m.jpg"), g.choices)
        // Nothing read: no photos, only the camera block (drawn by WishPhotoRow).
        assertTrue(form().choices.isEmpty())
    }

    @Test fun photoChoicesKeepTheWishsOwnPhotoAndYours() {
        val shop = listOf("https://img.example/a.jpg", "https://img.example/b.jpg")
        assertEquals("an older photo the shop no longer has comes first", listOf("https://old.example/x.jpg") + shop, photoChoices(shop, "https://old.example/x.jpg", ""))
        assertEquals("your own photo last, before the camera block", shop + "/data/own.jpg", photoChoices(shop, "/data/own.jpg", "/data/own.jpg"))
        assertEquals("each photo once", shop, photoChoices(shop, shop[1], ""))
        assertEquals("never more than 5 of the shop's", 5, photoChoices((1..9).map { "https://i.example/$it.jpg" }, "", "").size)
    }

    // Size chips only when the shop has sizes (owner, 16 December 2026; a typed size can't keep your size's price).
    @Test fun sizeChipsOnlyWhenTheShopHasSizes() {
        val f = form(); f.url = "https://shop.example/blazer"
        f.useMeta(Meta("Blazer", "", "", null, "EUR", sizes = listOf("S" to 99.0, "M" to 109.0)))
        assertEquals(listOf("S", "M"), f.sizeChips)
        val g = form(); g.url = "https://shop.example/mug"
        g.useMeta(Meta("Mug", "", "", 9.0, "EUR"))
        assertTrue(g.sizeChips.isEmpty())
        // A wish with a size the shop doesn't list (any more): still shown, so it can be taken off.
        g.sizeSel = "XL"
        assertEquals(listOf("XL"), g.sizeChips)
    }

    // A link that came with the form (a shop in the app, a shared link): no link box, "from yest.com" instead.
    @Test fun aKnownLinkHidesTheLinkBox() {
        val known = WishFormState(ctx, null, chooseList = false, fromShop = true, places = Places(), scope = kotlinx.coroutines.MainScope(), initialUrl = "https://yest.com/products/cardigan")
        assertTrue(known.linkKnown)
        assertFalse("starting empty, the box is there", form().linkKnown)
        assertFalse("editing, the box is there", form(Wish(3, "https://yest.com/p", "Cardigan", "", "", null, null, "EUR", "")).linkKnown)
        assertEquals("yest.com", shopOf("https://www.yest.com/products/cardigan"))
    }
}
