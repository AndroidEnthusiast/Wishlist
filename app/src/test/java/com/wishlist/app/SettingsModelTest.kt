package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** App settings' state holder (the rebuild, 19 November 2026): every switch and choice lands where it is kept. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsModelTest {
    private val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    private val m = SettingsModel(ctx).also {
        Repo.load(ctx); Show.load(ctx)
        // Choosing how often plans the background check again (WorkManager).
        androidx.work.testing.WorkManagerTestInitHelper.initializeTestWorkManager(ctx, androidx.work.Configuration.Builder().build())
    }

    @Test fun switchesAreKept() {
        m.setShown("nt_msg", false); assertFalse(Show["nt_msg"])
        m.setShown("nt_msg", true); assertTrue(Show["nt_msg"])
        m.setPriceDrops(false); assertFalse(Repo.notifyDrops)
    }

    @Test fun intervalAndCurrency() {
        // The interval choice went (design reset part 3, owner 4 December 2026): every 6 hours.
        assertEquals(6, Repo.intervalHours)
        m.setCurrency("GBP"); assertEquals("GBP", CurrencyChoice.chosen)
        m.setCurrency(""); assertEquals("", CurrencyChoice.chosen)
    }

    /** Friends' birthdays are on by default since 2.322 (owner, 4 December 2026); a switch turned off stays off. */
    @Test fun birthdaysOnByDefault() {
        val p = ctx.getSharedPreferences("wishlist", android.content.Context.MODE_PRIVATE)
        p.edit().remove("nt_bday").commit()
        assertTrue(Show.on(ctx, "nt_bday"))
        m.setShown("nt_bday", false)
        assertFalse(Show.on(ctx, "nt_bday"))
    }
}
