package com.wishlist.app

import org.json.JSONObject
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
 * Note and Note for givers are gone everywhere, old ones too (owner, 6 December 2026): the shop's own text, "About
 * this product", is a wish's description, and a wish that has none gets it from the next price check (own lists and
 * Co-op lists, for everyone on it).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotesGoneTest {
    private val src = File("src/main/java/com/wishlist/app")
    private val w = Wish(5L, "https://shop.example/5", "Scarf", "My words", "", 20.0, null, "EUR", "", note = "Blue please")

    @Test fun oldNotesAreLetGo() {
        val back = wishFromJson(JSONObject().put("id", 5).put("url", "u").put("title", "Scarf").put("desc", "Mine").put("note", "Blue").put("price", JSONObject.NULL).put("old", JSONObject.NULL))
        assertEquals("", back.desc); assertEquals("", back.note)
        val out = wishToJson(w)
        assertEquals("", out.getString("desc")) // still there, empty, for older apps
        assertFalse(out.has("note"))
        assertEquals("", WishCols("u", "t", "d", "", null, null, "EUR", "", false, false, "n", "", "", 0L, "", 0L, false, 1, "", 0L, null, 0L, false, "").toWish(1L).desc)
        assertTrue(wishPageDetails(w, coop = false).none { it.second == "My words" || it.second == "Blue please" })
        assertTrue(File(src, "Sorting.kt").readText().contains("listOf(w.title, w.category, hostOfUrl(w.url))"))
        assertFalse(File(src, "AddWishParts.kt").readText().contains("tr(\"Note\")"))
    }

    @Test fun theWebPagesHaveNoNotesEither() {
        for (f in listOf("edit.js", "friends.js", "group.js", "exchange.js")) {
            val s = File("../web/$f").readText()
            for (bad in listOf("T(\"Note for givers\")", "els.desc", "T(\"Note: {0}\"", "\"Note for your Secret Santa\"", "w.note = ", "desc.value"))
                assertFalse("$f $bad", s.contains(bad))
        }
        assertTrue(File("../web/edit.js").readText().contains("desc: \"\", // Note and Note for givers are gone"))
    }

    @Test fun thePriceCheckFillsAMissingShopText() {
        val r = PriceWatch.Reading(20.0, "EUR", true, about = "Soft wool.")
        assertEquals("Soft wool.", PriceWatch.aboutFor(w, r))
        assertNull(PriceWatch.aboutFor(w.copy(about = "Already"), r))
        assertNull(PriceWatch.aboutFor(w, r.copy(about = "")))
        // Co-op lists: saved for everyone on the list, only that field.
        assertTrue(File(src, "SharedPrices.kt").readText().contains("Cloud.shPut(l.key, w, listOf(\"info\"))"))
        // Only from a product page.
        assertTrue(File(src, "PriceWatch.kt").readText().contains("val about = if (m.product) m.about else \"\""))
    }
}
