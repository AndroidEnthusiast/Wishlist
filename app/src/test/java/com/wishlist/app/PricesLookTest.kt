package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Prices in Quiet (D3, owner 5 December 2026): the chart "Clean steps, no grid" (a thin line with a soft fade, no guide
 * lines, "Lowest" by the lowest step), "Slide a finger to read a price" (letting go returns to today), only the lowest
 * and highest under it ("Changes are irrelevant"), and Price changes as "One group, biggest drops first" without the
 * alert on each row. Gen Z chaos keeps its pages (old/PriceChart.kt, old/PriceHistory.kt, old/Prices.kt).
 */
class PricesLookTest {
    private val dir = File("src/main/java/com/wishlist/app")
    private val chart = File(dir, "PriceChart.kt").readText()
    private val page = File(dir, "Prices.kt").readText()

    @Test fun cleanStepsNoGrid() {
        assertFalse("no guide lines", chart.contains("faint guide lines") || chart.contains("drawLine(grid"))
        assertTrue(chart.contains("Brush.verticalGradient") && chart.contains("tr(\"Lowest\")"))
        assertTrue("letting go returns to today", chart.contains("} while (ch.pressed)\n                onFrac(1f)"))
    }

    @Test fun onlyLowestAndHighest() {
        assertFalse(chart.contains("tr(\"Changes\")"))
        assertTrue(chart.contains("tr(\"Lowest %s\", money(lo, currency)) + \" · \" + tr(\"Highest %s\", money(hi, currency))"))
    }

    @Test fun oneGroupBiggestDropsFirst() {
        assertFalse(Regex("\\bTopAppBar\\(").containsMatchIn(page))
        assertTrue(page.contains("ScreenTop(") && page.contains("GroupItem(i, rows.size)"))
        assertTrue(page.contains(".sortedBy { it.change ?: 0.0 }"))
        assertFalse("the alert is in the price sheet only", page.contains("tr(\"Set price alert\")"))
        assertEquals("−20%", changeText(-20.2))
        assertEquals("+5%", changeText(4.6))
        assertEquals("", changeText(null))
        assertEquals("3 wishes · 1 cheaper", pricesLine(listOf(-20.0, 5.0, null)))
    }

    @Test fun genZChaosKeepsItsPages() {
        for (f in listOf("PriceChart.kt", "PriceHistory.kt", "Prices.kt")) assertTrue(f, File(dir, "old/$f").readText().startsWith("package com.wishlist.app.old"))
        assertTrue(File(dir, "old/PriceChart.kt").readText().contains("faint guide lines"))
    }
}
