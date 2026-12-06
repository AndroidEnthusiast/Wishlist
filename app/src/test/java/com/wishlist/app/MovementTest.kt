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

    @Test fun thePrototypesNumbers() {
        assertEquals(340, Motion.MS)
        assertEquals(240, Motion.TAB_MS)
        assertEquals(0.24f, Motion.BEHIND)
        assertEquals("94 % brightness", 0.06f, Motion.DIM, 0.0001f)
        assertEquals(2600L, undoBarStays(false))
        assertEquals(4500L, undoBarStays(true))
        assertTrue("press to 96.5 % in 140 ms", src("Feel.kt").contains("scale.animateTo(if (chaosApp) 0.97f else 0.965f, tween(if (chaosApp) 90 else 140))"))
        assertTrue("the heart pops from 60 % to 118 %", src("MostWanted.kt").contains("fx.scale.snapTo(0.6f)") && src("MostWanted.kt").contains("1.18f at 228"))
        assertTrue("the padlock drops in from 4 dp above at 70 %", src("Padlock.kt").contains("0.7f + 0.3f * k") && src("Padlock.kt").contains("-4.dp.toPx()"))
        assertTrue("sheets dim 42 % of #14161C", src("ThemedSheets.kt").contains("Color(0xFF14161C).copy(alpha = 0.42f)"))
        assertTrue("the dark Undo bar", src("ThemedSheets.kt").contains("Color(0xFF1B1B1F)") && src("ThemedSheets.kt").contains("Color(0xFF8AB4FF)"))
    }

    @Test fun backFollowsTheFinger() {
        assertTrue(File("src/main/AndroidManifest.xml").readText().contains("android:enableOnBackInvokedCallback=\"true\""))
        assertTrue(src("Moving.kt").contains("PredictiveBackHandler") && src("Moving.kt").contains("seek.seekTo("))
        assertTrue("the wish's page too", src("WishPage.kt").contains("PredictiveBackHandler"))
        // The places inside a screen no longer answer Back by themselves (it would stop the drag).
        assertFalse(src("MessagesList.kt").contains("BackHandler { places.chat = null }"))
        assertFalse(src("ExchangeScreen.kt").contains("BackHandler { onBack() }"))
        for (f in listOf("MessagesList.kt", "FriendsTab.kt", "ExchangesList.kt", "Profile.kt", "Settings.kt")) assertTrue(f, src(f).contains("back = "))
    }

    @Test fun theBarStaysStill() {
        val app = src("AppScreen.kt")
        assertFalse("the bar no longer slides away by itself", app.contains("shrinkVertically") || app.contains("expandVertically"))
        for (r in listOf("MAIN", "LIST", "SHOPS", "FRIENDS", "GROUP", "EXCHANGES")) assertTrue(r, app.contains("screen(Route.$r, navKind, bar = true)"))
        for (r in listOf("PROFILE", "SETTINGS", "BIN", "MESSAGES")) assertTrue(r, app.contains("screen(Route.$r, navKind, bar = false)"))
        assertTrue("Messages' list has the bar, a chat covers it", src("MessagesList.kt").contains("else WithBar { ConversationList("))
        assertFalse("no route left without the movement", app.contains("composable(Route."))
    }

    @Test fun undoDropsTheWishBackIn() {
        val m = CardMotion(CoroutineScope(Dispatchers.Unconfined)) { false }
        val old = System.currentTimeMillis() - 3_600_000L
        assertNull("an old wish doesn't drop in", m.claimArrival(old))
        m.arriveAgain(listOf(old))
        assertEquals("after Undo it does, at once", 0, m.claimArrival(old))
        assertNull("once", m.claimArrival(old))
        assertTrue(src("DeleteUi.kt").contains("motion?.arriveAgain("))
        assertTrue("deleting fades and shrinks first", src("Delete.kt").contains("leave(ids) { run(ctx) }") && src("CardMotion.kt").contains("1f - 0.18f * l"))
    }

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

    @Test fun waitingIsGreyShapes() {
        for (f in listOf("Friend.kt", "FriendPage.kt", "FriendsTab.kt", "MessagesList.kt", "ChatScreen.kt", "ExchangesList.kt", "BinUi.kt")) {
            assertTrue(f, src(f).contains("WaitingCards(") || src(f).contains("WaitingRows("))
        }
    }

    /**
     * D4 (5 December 2026): every tappable card gives a little when pressed. A card ([lookCard]) that is tapped must
     * have `cardPress()` or `pressScale()` in the same chain; rows in white groups only shade, as rows do.
     */
    @Test fun everyTappableCardGives() {
        val missing = ArrayList<String>()
        dir.listFiles()!!.filter { it.isFile && it.name.endsWith(".kt") }.forEach { f ->
            val lines = f.readLines()
            lines.forEachIndexed { i, l ->
                if (!l.contains("lookCard(") || l.trimStart().startsWith("fun ") || l.contains("fun Modifier.lookCard")) return@forEachIndexed
                val chain = lines.subList(i, minOf(lines.size, i + 4)).joinToString("\n").substringBefore(") {")
                if ((chain.contains("clickable") || chain.contains("combinedClickable")) &&
                    !(chain.contains("cardPress()") || chain.contains("pressScale()") || lines[maxOf(0, i - 1)].contains("Press"))
                ) missing += "${f.name}:${i + 1}"
            }
        }
        assertTrue("tappable cards without the press: $missing", missing.isEmpty())
        // The last ones (D4): Home's exchange tiles, a wish or invitation card in a chat, the wrapped gift, a shop tile.
        assertTrue(src("HomeCards.kt").contains("Column(modifier.cardPress().clip(RoundedCornerShape(16.dp)).clickable"))
        assertTrue(src("ChatBubbles.kt").contains("if (card) Modifier.cardPress() else Modifier"))
        assertTrue(src("ExchangeRows.kt").contains("fillMaxWidth().cardPress().lookCard(look, 3L"))
        assertTrue(src("ShopsScreen.kt").contains("if (m.editing) Modifier else Modifier.cardPress()"))
        // D5 (6 December 2026): a shop's tile is a grey shape while its icon comes (it flashed white in dark).
        assertTrue(src("ShopsScreen.kt").contains("if (waiting) Modifier.shimmer() else Modifier.background(Color(0xFFEDEDF0))"))
    }
}
