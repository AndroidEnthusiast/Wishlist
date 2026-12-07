package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Levels (owner, 27 November 2026; by what you saved since 7 December 2026): Rising from 50, Main character 200, Big
 * wish energy 500, Iconic 1,000; the same numbers in currencies close to the euro, converted for far-off ones; only
 * on Home's grey line.
 */
class ValueLevelsTest {
    private fun w(price: Double, cur: String = "EUR", got: Boolean = false, qty: Int = 1) =
        Wish(System.nanoTime(), "", "x", "", "", price, null, cur, "", got = got, qty = qty)

    @Test fun theFourLevelsStartAtTheOwnersAmounts() {
        assertNull(ValueLevels.of(49.99, "EUR"))
        assertEquals(ValueLevel.RISING, ValueLevels.of(50.0, "EUR"))
        assertEquals(ValueLevel.MAIN, ValueLevels.of(200.0, "EUR"))
        assertEquals(ValueLevel.ENERGY, ValueLevels.of(999.0, "EUR"))
        assertEquals(ValueLevel.ICONIC, ValueLevels.of(1000.0, "EUR"))
        assertEquals(listOf("Rising", "Main character", "Big wish energy", "Iconic"), ValueLevel.entries.map { it.label })
    }

    @Test fun otherCurrencies() {
        assertEquals("the same numbers close to the euro", ValueLevel.RISING, ValueLevels.of(60.0, "GBP"))
        assertEquals(ValueLevel.MAIN, ValueLevels.of(300.0, "usd"))
        assertNull("¥1,000 is about €6", ValueLevels.of(1000.0, "JPY"))
        assertEquals("converted when far off", ValueLevel.RISING, ValueLevels.of(8_000.0, "JPY"))
        assertEquals(ValueLevel.RISING, ValueLevels.of(600.0, "SEK"))
        assertNull("a currency the app doesn't know: no level", ValueLevels.of(1_000_000.0, "XYZ"))
    }

    /** A bought wish: added at [start], the app saw [seen], you paid [paid]. */
    private fun bought(start: Double?, seen: Double, paid: Double, cur: String = "EUR") =
        Wish(System.nanoTime(), "", "x", "", "", seen, start, cur, "", recv = 5L, paid = paid)

    @Test fun whatYouSavedNotWhatYouWish() {
        // Your wishes' value no longer counts: only Repo.myBin's bought wishes (owner, 7 December 2026).
        assertNull("received gifts and wishes still wished for don't count",
            ValueLevels.ofSaved(listOf(w(5000.0), w(5000.0).copy(recv = 5L))))
        assertEquals(ValueLevel.RISING, ValueLevels.ofSaved(listOf(bought(100.0, 70.0, 70.0), bought(60.0, 40.0, 40.0))))
        // A typed €0 or a discount at the till: only the drop the app saw (owner: no Iconic in one tap).
        assertNull(ValueLevels.ofSaved(listOf(bought(900.0, 900.0, 0.0))))
        assertNull(ValueLevels.ofSaved(listOf(bought(null, 900.0, 0.0))))
        assertEquals(ValueLevel.MAIN, ValueLevels.ofSaved(listOf(bought(900.0, 700.0, 0.0))))
        assertEquals("the biggest currency", ValueLevel.ICONIC, ValueLevels.ofSaved(listOf(bought(1500.0, 400.0, 400.0), bought(90.0, 10.0, 10.0, "USD"))))
        // The grey line's "saved €…" is the same number.
        val b = listOf(bought(100.0, 70.0, 0.0))
        assertEquals(money(30.0, "EUR"), savedTotal(b))
    }

    @Test fun onlyOnYourOwnTotalValueAndOffInSettings() {
        val dir = File("src/main/java/com/wishlist/app")
        val users = dir.listFiles()!!.filter { it.name.endsWith(".kt") && it.name != "ValueLevelViews.kt" && it.readText().contains("ValueLevelTag(") }.map { it.name }.sorted()
        // Home only since the design reset's part 3 (owner, 4 December 2026: not on a list's grey line); the switch
        // went with App settings › Display (always on). Owner, 7 December 2026: at the line's right end, under the photo.
        assertEquals("only Home's grey line", listOf("HomeTop.kt"), users)
        val line = File(dir, "HomeTop.kt").readText().let { it.substring(it.indexOf("fun HomeLine(")) }
        assertTrue("the words fill the line, so the badge sits at its right end", line.contains("Modifier.weight(1f))") && line.contains("modifier.fillMaxWidth()"))
        assertTrue("the level counts what you saved", line.contains("ValueLevels.ofSaved(Repo.myBin)"))
        assertTrue("Gen Z chaos: no level on a list", File(dir, "old/CoverViews.kt").readText().contains("val level: ValueLevel? = null"))
        assertTrue(Show.FIXED.contains(ValueLevels.SHOW))
        assertTrue("the web never shows them", File("../web").walk().filter { it.isFile }.none { it.readText().contains("Big wish energy") })
    }
}
