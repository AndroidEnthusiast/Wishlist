package com.wishlist.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config as Robo

/**
 * The Moodboard (owner, 7 December 2026; docs/decisions/views.md): the one view button goes Rows → Grid → Moodboard →
 * Rows; each tile keeps its photo's shape between 2:3 and 3:2 (a photo beyond that sits whole inside); the shape is
 * remembered on the phone, so tiles don't jump; the choice is kept.
 */
@RunWith(RobolectricTestRunner::class)
@Robo(sdk = [34])
class MoodboardTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Test fun theButtonGoesThroughTheThreeViewsInTurn() {
        assertEquals("grid", nextView("rows"))
        assertEquals("board", nextView("grid"))
        assertEquals("rows", nextView("board"))
        // An old saved view (Large cards) moves on as if it were the first.
        assertEquals("grid", nextView("list"))
    }

    @Test fun tilesStayBetweenTwoByThreeAndThreeByTwo() {
        assertEquals(1f, boardRatio(null), 0f)
        assertEquals(1f, boardRatio(0f), 0f)
        assertEquals(1f, boardRatio(Float.NaN), 0f)
        assertEquals(0.8f, boardRatio(0.8f), 0f)
        // A very tall photo (a model, head to toe) gets the tallest tile and is shown whole inside it, never cut.
        assertEquals(BOARD_MIN, boardRatio(0.3f), 0f)
        assertEquals(BOARD_MAX, boardRatio(4f), 0f)
    }

    @Test fun aPhotosShapeIsRememberedOnThePhone() {
        val url = "https://shop.example/p${System.nanoTime()}.jpg"
        assertNull(PhotoShapes.of(c, url))
        PhotoShapes.keep(c, url, 0.75f)
        assertEquals(0.75f, PhotoShapes.of(c, url)!!, 0f)
        assertEquals(0.75f, c.getSharedPreferences("photo_shapes", Context.MODE_PRIVATE).getFloat(url, 0f), 0f)
        // Nonsense is never kept.
        PhotoShapes.keep(c, "", 1f)
        PhotoShapes.keep(c, url + "x", Float.NaN)
        assertNull(PhotoShapes.of(c, url + "x"))
    }

    @Test fun theMoodboardIsKeptAndOldViewsBecomeTheGrid() {
        assertEquals("board", viewOrGrid("board"))
        assertEquals("rows", viewOrGrid("rows"))
        assertEquals("grid", viewOrGrid("list"))
        val p = c.getSharedPreferences("moodboard_test", Context.MODE_PRIVATE)
        p.edit().putString("view", "board").commit()
        AppPrefs.load(c, p)
        assertEquals("board", AppPrefs.view)
        assertEquals("board", Repo.view)
    }

    @Test fun everyViewHasItsOwnIconAndWords() {
        val src = java.io.File("src/main/java/com/wishlist/app/ListViewButtons.kt").readText()
        assertTrue(src.contains("Show as moodboard"))
        assertTrue(src.contains("\"board\""))
    }
}
