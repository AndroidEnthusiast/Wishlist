package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The Home rebuild (owner, 18 November 2026; review point 1): what a list's ⋮ offers is decided in one tested place
 * ([homeActions]); Home's parts are small files; the empty Home offers Import (a 2.226 bug: it never showed).
 */
class HomeModelTest {

    @Test fun homeIsSmallFiles() {
        val dir = File("src/main/java/com/wishlist/app")
        assertFalse("Hub.kt was split", File(dir, "Hub.kt").exists())
        for (f in listOf("Home.kt", "HomeModel.kt", "HomeHero.kt", "HomeTop.kt", "HomeNotices.kt", "HomeBlocks.kt", "HomeMenus.kt", "HomeCards.kt", "NewWishlist.kt"))
            assertTrue("$f under 400 lines", File(dir, f).readLines().size < 400)
        // The screen only lays out: the list's actions and dialogs' state are in HomeModel.
        val home = File(dir, "Home.kt").readText()
        assertFalse(home.contains("var renaming") || home.contains("Repo.deleteMine") || home.contains("Shared.leave"))
    }
}
