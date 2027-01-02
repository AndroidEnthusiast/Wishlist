package com.wishlist.app

import androidx.compose.animation.core.Animatable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Movement and gestures (design reset part 6, owner 4 December 2026; docs/decisions/design-reset.md "Part 6",
 * docs/designs/reset/SPEC.md "Movement"): the prototype's numbers, back following the finger, the bottom bar staying
 * still, the press, the Undo bar, a wish leaving and arriving, the heart and padlock, grey shapes while waiting, and
 * pulling a wish's page down. How it feels can't be seen here: these keep the parts from being undone.
 */
class MovementTest {
    private val dir = File("src/main/java/com/wishlist/app")
    private fun src(f: String) = File(dir, f).readText()

    @Test fun pullingTheWishPageDown() = runBlocking {
        var closed = 0
        val t = Animatable(1f)
        val pull = WishPagePull(CoroutineScope(Dispatchers.Unconfined), t, { 900f }, off = true) { closed++ }
        // A little: grows back.
        pull.onPostScroll(Offset.Zero, Offset(0f, 60f), NestedScrollSource.UserInput)
        pull.onPreFling(Velocity.Zero)
        assertEquals(0, closed)
        // Past halfway (half of a third of the screen): closes.
        pull.onPostScroll(Offset.Zero, Offset(0f, 200f), NestedScrollSource.UserInput)
        pull.onPreFling(Velocity.Zero)
        assertEquals(1, closed)
        // A flick down: closes even when short.
        pull.onPostScroll(Offset.Zero, Offset(0f, 20f), NestedScrollSource.UserInput)
        pull.onPreFling(Velocity(0f, 3000f))
        assertEquals(2, closed)
        // Scrolling the page itself (nothing left over) never pulls.
        pull.onPostScroll(Offset(0f, 100f), Offset.Zero, NestedScrollSource.UserInput)
        assertEquals(Velocity.Zero, pull.onPreFling(Velocity(0f, 3000f)))
        assertEquals(2, closed)
    }

}
