package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

/** Home's Total value and a list's total (Totals.kt). Amounts are shown in the phone's style; here UK English. */
class TotalsTest {

    @Test fun listTotal() = withLocale(Locale.UK) {
        assertNull(totalValue(listOf(wish(1))))
        assertEquals("€15.50", totalValue(listOf(wish(1, price = 10.0), wish(2, price = 5.5))))
        assertEquals("€20.00 + US$5.00", totalValue(listOf(wish(1, price = 20.0), wish(2, price = 5.0, cur = "USD"))))
    }

}
