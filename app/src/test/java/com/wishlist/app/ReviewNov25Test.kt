package com.wishlist.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The owner's review of 25 November 2026 (phone screenshots): the price tag taken out again; cards side by side the
 * same height (the old price always on its own line, kept empty when there is none); photos on Received gifts; the
 * "Unreserve?" pop-up with the padlock at the top and the gift's photo instead of a long sentence; the open padlock's
 * right leg short. The web pages: tests/index-page.
 */
class ReviewNov25Test {
    private fun src(f: String) = File("src/main/java/com/wishlist/app", f).readText()

    @Test fun noPriceTag() {
        val all = File("src/main/java/com/wishlist/app").listFiles()!!.filter { it.name.endsWith(".kt") }.joinToString("\n") { it.readText() }
        assertFalse(Regex("\\bfun PriceTag\\(|\\bRestingTag\\(").containsMatchIn(all))
    }

}
