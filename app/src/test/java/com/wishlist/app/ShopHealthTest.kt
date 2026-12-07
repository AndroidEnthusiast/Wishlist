package com.wishlist.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config as Robo

/**
 * The shop health list (owner, 7 December 2026; supabase-reports.sql): per shop and day, only the shop's name and
 * counts; the earlier days are sent, today's waits; days that can't be sent are kept a week.
 */
@RunWith(RobolectricTestRunner::class)
@Robo(sdk = [34])
class ShopHealthTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Before fun fresh() { c.getSharedPreferences("wishlist", Context.MODE_PRIVATE).edit().clear().commit() }

    @Test fun countsPerShopOnlyTheEarlierDaysAreSent() {
        ShopHealth.note(c, "https://www.zalando.nl/a.html", ShopHealth.OK, "2026-12-05")
        ShopHealth.note(c, "https://zalando.nl/b.html?size=S", ShopHealth.DOUBT, "2026-12-06")
        ShopHealth.note(c, "https://www.zalando.nl/a.html", ShopHealth.OK, "2026-12-06")
        ShopHealth.note(c, "https://www.bol.com/p/1", ShopHealth.FAIL, "2026-12-07")
        ShopHealth.note(c, "not a link", ShopHealth.OK, "2026-12-06")
        ShopHealth.note(c, "https://www.bol.com/p/1", "made up", "2026-12-06")
        assertEquals("""[{"h":"zalando.nl","ok":2,"doubt":1}]""", ShopHealth.due(c, "2026-12-07").toString())
        ShopHealth.forget(c, "2026-12-07", sent = true)
        assertEquals("[]", ShopHealth.due(c, "2026-12-07").toString())
        assertEquals("""[{"h":"bol.com","fail":1}]""", ShopHealth.due(c, "2026-12-08").toString())
    }

    @Test fun daysThatCantBeSentAreKeptAWeek() {
        ShopHealth.note(c, "https://www.zalando.nl/a.html", ShopHealth.OK, "2026-11-20")
        ShopHealth.note(c, "https://www.zalando.nl/a.html", ShopHealth.BLOCKED, "2026-12-05")
        ShopHealth.forget(c, "2026-12-07", sent = false)
        assertEquals("""[{"h":"zalando.nl","blocked":1}]""", ShopHealth.due(c, "2026-12-07").toString())
    }
}
