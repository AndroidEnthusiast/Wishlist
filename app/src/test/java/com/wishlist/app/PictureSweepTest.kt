package com.wishlist.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** What the picture sweep (Stage D5, 6 December 2026) found and fixed, so it stays fixed. */
class PictureSweepTest {
    private val dir = File("src/main/java/com/wishlist/app")
    private fun src(f: String) = File(dir, f).readText()

    /** Screenshot to wish had the old "Save to" drop-down box; Quiet uses Add a wish's pill everywhere. */
    @Test fun saveToIsThePillInQuiet() {
        val s = src("SaveTo.kt")
        assertTrue(s.contains("if (LocalLook.current.design == \"quiet\") Box(modifier) { SaveToChip(current.name) { open = true } }"))
    }

    /** A shop's tile flashed white in dark while its icon loaded: a grey shape now, the light tile only behind an icon. */
    @Test fun shopTilesWaitAsGreyShapes() {
        val s = src("ShopsScreen.kt")
        assertTrue(s.contains("if (waiting) Modifier.shimmer() else Modifier.background(Color(0xFFEDEDF0))"))
        assertTrue(s.contains("came = true"))
    }
}
