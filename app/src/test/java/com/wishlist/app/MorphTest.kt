package com.wishlist.app

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.dp
import org.junit.After
import org.junit.Assert.assertEquals
import androidx.compose.ui.graphics.asAndroidPath
import org.junit.Assert.assertFalse
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The cards morph when the view changes (owner, 7 December 2026; docs/decisions/views.md, ListMorph.kt): you stay at the
 * same wishes, the phone's "Remove animations" switches at once, and only the new view's cards say where they are (for
 * the drag and the card motion). The frames themselves: MotionFrames2ScreenshotTest.viewChangeMorphs.
 */
class MorphTest : NavigationBase() {
    private val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private val ws = (1..30).map { i -> Wish(5_000L + i, "https://shop.example/$i", "Wish $i", "", "", 10.0, null, "EUR", "") }

    @After fun motionBack() {
        android.provider.Settings.Global.putFloat(app.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    private lateinit var scroll: ListScroll
    private var view by mutableStateOf("rows")

    private fun show(animations: Boolean) {
        android.provider.Settings.Global.putFloat(app.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, if (animations) 1f else 0f)
        compose.runOnUiThread {
            compose.activity.setContent {
                LookTheme(lookFor("quiet", "blue", "light")) {
                    scroll = rememberListScroll(view)
                    WishLazy(view, scroll, Modifier, PaddingValues(8.dp)) {
                        full("header") { Text("My wishlist") }
                        wishes(ws) { w, place, v -> Text("${w.title} $v", place.morphCard(w.id).fillMaxWidth().height(if (v == "rows") 90.dp else 140.dp)) }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    @Test fun youStayAtTheSameWishes() {
        show(animations = true)
        compose.runOnUiThread { kotlinx.coroutines.runBlocking { scroll.gridFor("rows").scrollToItem(12) } }
        compose.waitForIdle()
        for (v in listOf("grid", "rows", "grid")) {
            compose.runOnUiThread { view = v }
            compose.waitForIdle()
            // The first wish in sight stays the same one (in two columns it can be its neighbour on the same line).
            assertTrue("$v starts at wish 12, not ${scroll.firstIndex}", scroll.firstIndex in 11..12)
        }
    }

    @Test fun removeAnimationsSwitchesAtOnce() {
        show(animations = false)
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { view = "grid" }
        repeat(2) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); compose.mainClock.advanceTimeByFrame() }
        // No second copy of the list going away: only the new view is there, straight away.
        assertEquals(1, compose.onAllNodesWithText("My wishlist").fetchSemanticsNodes().size)
        assertEquals(1, compose.onAllNodesWithText("Wish 1 grid").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText("Wish 1 rows").fetchSemanticsNodes().size)
    }

    @Test fun duringTheMorphBothViewsAreThereForAMoment() {
        show(animations = true)
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { view = "grid" }
        repeat(6) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); compose.mainClock.advanceTimeBy(16) }
        assertEquals(1, compose.onAllNodesWithText("Wish 1 rows").fetchSemanticsNodes().size)
        assertEquals(1, compose.onAllNodesWithText("Wish 1 grid").fetchSemanticsNodes().size)
        repeat(40) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); compose.mainClock.advanceTimeBy(16) }
        assertEquals(0, compose.onAllNodesWithText("Wish 1 rows").fetchSemanticsNodes().size)
    }

    @Test fun onlyTheNewViewsCardsSayWhereTheyAre() {
        val dir = File("src/main/java/com/wishlist/app")
        assertTrue(File(dir, "ListWishItem.kt").readText().contains("if (!leaving()) drag.cardBounds"))
        assertTrue(File(dir, "CardMotion.kt").readText().contains("if (!leaving()) m.bounds"))
        // Each list draws its own cards: the view comes from the list, not from the setting (the old copy went blank).
        assertTrue(File(dir, "ListScreen.kt").readText().contains("wishes(list) { w, place, v -> ListWishItem(w, res[w.id], v,"))
        assertTrue(File(dir, "Friend.kt").readText().contains("FriendWishCell(w, f, st, deco, chatWith, overBudget, place, v)"))
    }

    /**
     * Light on the phone (owner, 7 December 2026: "smooth without being heavy"): the app's own code is prepared ahead
     * when the update is installed (baseline-prof.txt), the morph's scopes are kept rather than made anew on every
     * redraw, and each photo's clip reuses one path instead of a new one on every frame.
     */
    @Test fun theMorphStaysLight() {
        val prof = File("src/main/baseline-prof.txt").readText()
        assertTrue(prof.contains("HSPLcom/wishlist/app/**;->**(**)**"))
        val dir = File("src/main/java/com/wishlist/app")
        assertTrue(File(dir, "ListLayout.kt").readText().contains("remember(this) { Morph(this@SharedTransitionLayout, this, v) { area } }"))
        val morph = File(dir, "ListMorph.kt").readText()
        assertTrue(morph.contains("clipInOverlayDuringTransition = remember(m, radius, look.design) { Inside(m, own, radius,"))
        assertTrue(morph.contains("smoothing, path)"))
        // Only the photo is laid out again on the way; frames and words only fade (drawing, not laying out).
        assertTrue(morph.contains("resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds"))
        assertEquals(1, Regex("sharedBounds\\(").findAll(morph).count())
    }

    /**
     * A flying photo keeps its card's rounded corners (owner's recording, 7 December 2026: they flew with square corners
     * and seemed to flicker): Rows rounds the left side, Grid the top, and the corners change smoothly between the two.
     */
    @Test fun flyingPhotosKeepRoundedCorners() {
        assertArrayEquals(floatArrayOf(1f, 0f, 0f, 1f), photoCorners("rows"), 0f)
        assertArrayEquals(floatArrayOf(1f, 1f, 0f, 0f), photoCorners("grid"), 0f)
        assertEquals("grid", otherView("rows")); assertEquals("rows", otherView("grid"))
        // The path drawn into a reused one is the same as a new one, and a corner of 0 leaves the corner square.
        val size = androidx.compose.ui.geometry.Size(200f, 100f)
        val reused = androidx.compose.ui.graphics.Path()
        squirclePath(size, 40f, 0f, 0f, 0f, 0.6f, reused)
        squirclePath(size, 40f, 0f, 0f, 0f, 0.6f, reused)
        assertEquals(squirclePath(size, 40f, 0f, 0f, 0f, 0.6f).getBounds(), reused.getBounds())
        val raw = reused.asAndroidPath()
        val r = android.graphics.Region(0, 0, 200, 100)
        val region = android.graphics.Region().apply { setPath(raw, r) }
        assertFalse("the rounded top-left corner is cut", region.contains(1, 1))
        assertTrue("the square top-right corner is whole", region.contains(198, 1))
        // Both shapes take part: the clip reads its own corners and the other view's.
        val src = File("src/main/java/com/wishlist/app/ListMorph.kt").readText()
        assertTrue(src.contains("private val mine = photoCorners(m.view)"))
        assertTrue(src.contains("private val theirs = photoCorners(otherView(m.view))"))
    }
}
