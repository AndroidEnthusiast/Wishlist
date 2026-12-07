package com.wishlist.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Test
import androidx.activity.compose.setContent

/**
 * The one view button really changes the view, every tap, on an open list (owner, 7 December 2026: in 2.344 "tapping
 * the view option doesn't change anything"; no check had tapped it). Rows ↔ Grid (the Moodboard was removed by the owner,
 * 7 December 2026: [theMoodboardIsGone]).
 */
class ViewButtonTest : NavigationBase() {
    @org.junit.After fun noServer() { Cloud.pretendServer = null }

    /** The same on a friend's list (the owner's recording: a Co-op list and a friend's list didn't change either). */
    @Test fun onAFriendsListToo() {
        Cloud.pretendServer = { _, _ -> "[]" }
        compose.runOnUiThread { Repo.setView(compose.activity, "rows") }
        val list = RemoteList("Jorai’s wishlist", emptyList(), (1..4L).map { Wish(8_000 + it, "https://shop.example/f$it", "Gift $it", "", "", 20.0, null, "EUR", "") })
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { compose.activity.setContent {
            LookTheme(lookFor("quiet", "blue", "dark")) {
                FriendScreen(Friend("FRIENDCODE2", "Jorai’s wishlist"), androidx.compose.material3.SnackbarHostState(), onRemoved = {}, fetch = { list }, onBack = {}, ownerName = "Jorai", chatWith = null)
            }
        } }
        settle(); settle()
        press("Show as grid"); assertEquals("grid", Repo.view)
        press("Show as rows"); assertEquals("rows", Repo.view)
        press("Show as grid"); assertEquals("grid", Repo.view)
    }

    /**
     * The Moodboard is gone (owner, 7 December 2026: "it doesn't work the way I expected"): the button only goes between
     * Rows and Grid, a phone that had the Moodboard saved shows the grid, and its kept photo shapes are cleared.
     */
    @Test fun theMoodboardIsGone() {
        assertEquals(listOf("rows", "grid"), VIEWS)
        assertEquals("grid", nextView("rows")); assertEquals("rows", nextView("grid")); assertEquals("grid", nextView("board"))
        assertEquals("grid", viewOrGrid("board"))
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        app.getSharedPreferences("photo_shapes", android.content.Context.MODE_PRIVATE).edit().putFloat("x", 1f).commit()
        val p = app.getSharedPreferences("moodboard_gone_test", android.content.Context.MODE_PRIVATE)
        p.edit().putString("view", "board").commit()
        AppPrefs.load(app, p)
        assertEquals("grid", AppPrefs.view)
        assertEquals("grid", Repo.view)
        assertEquals(0, app.getSharedPreferences("photo_shapes", android.content.Context.MODE_PRIVATE).all.size)
        assertEquals(false, java.io.File("src/main/java/com/wishlist/app/BoardCard.kt").exists())
    }

    private fun settle() = repeat(12) { Thread.sleep(20); compose.mainClock.advanceTimeBy(100); org.robolectric.shadows.ShadowLooper.idleMainLooper() }

    private fun press(label: String) {
        compose.onAllNodes(hasContentDescription(label) and hasClickAction()).onFirst().performClick()
        settle()
    }

    @Test fun eachTapGoesToTheNextView() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        compose.runOnUiThread {
            Repo.setLook(app, "quiet", "light", Repo.palette); Repo.setView(app, "rows")
            (1..6L).map { Wish(7_000 + it, "https://shop.example/$it", "Wish $it", "", "", 10.0, null, "EUR", "") }
                .filter { w -> Repo.myWishes.none { it.id == w.id } }.forEach { Repo.addMine(app, it) }
        }
        send(open(MainActivity.OPEN_NOTE, "m:" + Repo.mineIds.first()))
        compose.mainClock.autoAdvance = false
        settle()
        press("Show as grid"); assertEquals("grid", Repo.view)
        press("Show as rows"); assertEquals("rows", Repo.view)
        press("Show as grid"); assertEquals("grid", Repo.view)
    }
}

/** The real list screen while the view morphs, frame by frame (only with -Pwl.screens). */
class ViewMorphScreenshotTest : NavigationBase() {
    private fun settle() = repeat(12) { Thread.sleep(20); compose.mainClock.advanceTimeBy(100); org.robolectric.shadows.ShadowLooper.idleMainLooper() }

    private fun photo(name: String, wide: Int, high: Int, col: Int): String {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val bmp = android.graphics.Bitmap.createBitmap(wide, high, android.graphics.Bitmap.Config.ARGB_8888)
        val cv = android.graphics.Canvas(bmp)
        cv.drawColor(0xFFF2EFEA.toInt())
        cv.drawRoundRect(wide * 0.2f, high * 0.1f, wide * 0.8f, high * 0.9f, 24f, 24f, android.graphics.Paint().apply { color = col })
        val f = java.io.File(app.cacheDir, "$name.png")
        f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        return "file://" + f.absolutePath
    }

    /** The real list screen while the view morphs, frame by frame (app/build/outputs/roborazzi/realmorph_*.png). */
    @Test fun theRealListMorphs() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        android.provider.Settings.Global.putFloat(app.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        compose.runOnUiThread {
            Repo.setLook(app, "quiet", "dark", Repo.palette); Repo.setView(app, "rows")
            listOf(
                Wish(7_101, "https://shop.example/a", "Puma ESSENTIALS ELEVATED VELOUR TRAINING JACKET", "", photo("ra", 500, 600, 0xFF4A1A2A.toInt()), 40.95, null, "EUR", ""),
                Wish(7_102, "https://shop.example/b", "TOM TAILOR BLAZER COSY CORD BOMBER", "", photo("rb", 500, 600, 0xFF1F2A44.toInt()), 129.0, null, "EUR", ""),
                Wish(7_103, "https://shop.example/c", "Pepe Jeans LEANNE Blazer", "", photo("rc", 400, 600, 0xFF222222.toInt()), 89.95, 124.99, "EUR", ""),
                Wish(7_104, "https://shop.example/d", "Fred Perry POCKET DETAIL Poloshirt", "", photo("rd", 600, 600, 0xFF3A1010.toInt()), 149.95, null, "EUR", "")
            ).filter { w -> Repo.myWishes.none { it.id == w.id } }.forEach { Repo.addMine(app, it) }
        }
        send(open(MainActivity.OPEN_NOTE, "m:" + Repo.mineIds.first()))
        compose.mainClock.autoAdvance = false
        settle(); settle()
        for ((label, name) in listOf("Show as grid" to "rows_grid", "Show as rows" to "grid_rows")) {
            compose.onAllNodes(hasContentDescription(label) and hasClickAction()).onFirst().performClick()
            var now = 0L
            for (t in listOf(0L, 50, 100, 150, 200, 260, 330, 500)) {
                compose.mainClock.advanceTimeBy(t - now); now = t
                repeat(2) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); compose.mainClock.advanceTimeByFrame() }
                com.github.takahirom.roborazzi.captureScreenRoboImage("build/outputs/roborazzi/realmorph_${name}_$t.png")
            }
            settle()
        }
    }
}
