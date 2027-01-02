package com.wishlist.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Speed rules for the styles (owner, 13 November 2026: "scrolling lags and doesn't go smoothly" in Doodle, 2.201).
 * The cause: Modifier.border paints every card with an irregular shape (torn, wobbly, ticket) into a picture of its own,
 * and outlines were made again on every frame. These checks keep that from coming back.
 */
class PerformanceRulesTest {
    private fun src(name: String) = File("src/main/java/com/wishlist/app/$name").readText()

    /** Shadows and lines along a shape are made once per size, never on every frame. */
    @Test fun shadowsAndLinesAreMadeOncePerSize() {
        for ((f, name) in listOf("DesignShapes.kt" to "hardShadow", "ui/Shapes.kt" to "insideLine")) {
            val body = src(f).substringAfter("fun Modifier.$name(").substringBefore("\n}")
            assertTrue("$name must use drawWithCache", body.contains("drawWithCache"))
        }
        val ui = File("src/main/java/com/wishlist/app/ui").listFiles()!!.filter { it.name.endsWith(".kt") }
        val bad = ui.filter { Regex("""drawBehind \{[^}]*createOutline""").containsMatchIn(it.readText()) }.map { it.name }
        assertTrue("an outline on every frame: $bad", bad.isEmpty())
    }
}
