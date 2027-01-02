package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Price history (ChartMath.kt): what is stored and what the graph and "−12%" show. */
class ChartMathTest {
    @Test fun samePriceIsNotStoredTwice() {
        val h = appendPoint(appendPoint(emptyList(), 100, 9.99), 200, 9.99)
        assertEquals(1, h.size)
        assertEquals(2, appendPoint(h, 300, 8.99).size)
    }

    @Test fun timeNeverRunsBackwards() {
        val h = appendPoint(appendPoint(emptyList(), 500, 10.0), 100, 12.0)
        assertEquals(500L, h.last().t)
    }

    @Test fun oldPointsDropButTheFirstStays() {
        var h = emptyList<PricePoint>()
        for (i in 0 until 10) h = appendPoint(h, i.toLong(), i.toDouble(), limit = 4)
        assertEquals(listOf(0.0, 7.0, 8.0, 9.0), h.map { it.p })
    }

}
