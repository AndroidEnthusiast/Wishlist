package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Where "Sold out" shows (owner, 30 November and 6 December 2026; docs/decisions/five-features.md part 2): the grey
 * label on every card's picture in both styles and on the wish's page, the grey line "Sold out at shop.com", and
 * Gifts I reserved (givers see it, no notification). The rules of when it is set are StockWatchTest / PriceCheckTest.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SoldOutTest {
    private val c get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private val dir = File("src/main/java/com/wishlist/app")
    private fun w(id: Long, sold: Long = 0L, url: String = "https://www.shop.example/$id") =
        Wish(id, url, "Lamp $id", "", "", 29.95, null, "EUR", "", sold = sold)

    @Test fun theLineUnderThePriceNamesTheShop() {
        assertNull(soldLine(w(1)))
        assertEquals("Sold out at shop.example", soldLine(w(1, sold = 5L)))
        // No real web address: no shop name (another person's link may be anything).
        assertEquals("Sold out", soldLine(w(1, sold = 5L, url = "javascript:alert(1)")))
        assertEquals("Sold out", soldLine(w(1, sold = 5L, url = "")))
    }

    @Test fun everyCardAndTheWishPageShowTheLabel() {
        for (f in listOf("RowCard.kt", "CompactCard.kt", "old/RowCard.kt", "old/CompactCard.kt", "old/WishCard.kt", "WishPage.kt"))
            assertTrue(f, File(dir, f).readText().contains("if (w.soldOut)") && File(dir, f).readText().contains("SoldOutLabel("))
        assertTrue(File(dir, "WishPageBody.kt").readText().contains("soldLine(w)"))
    }

    @Test fun giversSeeItInGiftsIReserved() {
        FriendWatch.reserved(c, "F5", w(5))
        assertFalse(ReservedGifts.remembered(c).first { it.code == "F5" }.items.single().sold)
        FriendWatch.check(c, Friend("F5", "Sam"), RemoteList("Sam’s wishlist", emptyList(), listOf(w(5, sold = 7L))))
        assertTrue(ReservedGifts.remembered(c).first { it.code == "F5" }.items.single().sold)
        // Back in stock: the line goes again.
        FriendWatch.check(c, Friend("F5", "Sam"), RemoteList("Sam’s wishlist", emptyList(), listOf(w(5))))
        assertFalse(ReservedGifts.remembered(c).first { it.code == "F5" }.items.single().sold)
        FriendWatch.forget(c, "F5")
        assertTrue(FriendWatch.soldOut(c, "F5").isEmpty())
    }

    @Test fun anotherLinkForgetsSoldOut() {
        val s = File(dir, "WishFormModel.kt").readText()
        assertTrue(s.contains("sold = if (u == edit.url) edit.sold else 0L"))
        assertTrue(File("../web/edit.js").readText().contains("sold: u === edit.url ? edit.sold : 0"))
    }
}
