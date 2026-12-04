package com.wishlist.app

import androidx.activity.compose.setContent
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deleting (design reset, owner 3 December 2026; replaces "Delete wish?" of 27 November 2026 and One-tap delete): on
 * your own lists a wish goes to the bin at once with Undo, no question. Only a shared wishlist asks first (it goes for
 * everyone on it): the wish's photo, the title, the name, that it goes for everyone, a red Delete and Cancel.
 */
class DeleteQuestionTest : NavigationBase() {
    private val app get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private val teapot = Wish(1_700_000_000_001, "https://example.com/t", "Blue teapot", "", "", 30.0, null, "EUR", "")
    private val mug = Wish(1_700_000_000_002, "https://example.com/m", "Mug", "", "", 8.0, null, "EUR", "")
    private val pan = Wish(1_700_000_000_003, "https://example.com/p", "Pan", "", "", 25.0, null, "EUR", "")

    private fun show(ask: DeleteFlow.Ask, design: String, mode: String, onDelete: () -> Unit = {}, onCancel: () -> Unit = {}) =
        compose.runOnUiThread { compose.activity.setContent { LookTheme(lookFor(design, "blue", mode)) {
            // Gen Z chaos is the 2.312 app (Chaos.kt): its question with "Turn on one-tap delete".
            if (design == "chaos") com.wishlist.app.old.DeleteQuestion(ask, { onDelete() }, onCancel) else DeleteQuestion(ask, onDelete, onCancel)
        } } }

    private fun <T> onShared(f: () -> T): T {
        val before = Shared.active
        Shared.active = "LISTAAAA"
        try { return f() } finally { Shared.active = before; DeleteFlow.cancel() }
    }

    @Test fun oneWishShowsItsNameAndThatItGoesForEveryone() {
        var deleted = false
        show(DeleteFlow.Ask(listOf(teapot)) {}, "quiet", "dark", onDelete = { deleted = true })
        compose.onNodeWithText("Delete wish?").assertExists()
        compose.onNodeWithText("Blue teapot").assertExists()
        compose.onNodeWithText("It goes for everyone on this list.").assertExists()
        compose.onNodeWithText("Cancel").assertExists()
        compose.onNodeWithText("Turn on one-tap delete").assertDoesNotExist()
        captureScreenRoboImage("build/outputs/roborazzi/delete_question_quiet_dark.png")
        compose.onNodeWithText("Delete").performClick()
        assertTrue(deleted)
    }

    @Test fun severalWishesShowTheCountAndTheFirstNames() {
        show(DeleteFlow.Ask(listOf(teapot, mug, pan)) {}, "chaos", "light")
        compose.onNodeWithText("Delete 3 wishes?").assertExists()
        compose.onNodeWithText("Blue teapot, Mug and 1 more").assertExists()
        compose.onNodeWithText("Turn on one-tap delete").assertExists()
        captureScreenRoboImage("build/outputs/roborazzi/delete_question_chaos_light.png")
        assertEquals("Blue teapot and Mug", deleteNames(listOf(teapot, mug)))
    }

    @Test fun ownListsDeleteAtOnceWithoutAQuestion() {
        Shared.active = null
        DeleteFlow.request(app, teapot)
        assertNull("no question on your own lists", DeleteFlow.asking)
        var ended = false
        DeleteFlow.requestMany(app, listOf(mug, pan)) { ended = true }
        assertNull(DeleteFlow.asking)
        assertTrue("the selection ends at once", ended)
    }

    @Test fun aSharedWishlistAsksFirst() = onShared {
        DeleteFlow.request(app, teapot)
        assertNotNull("asked first: it goes for everyone", DeleteFlow.asking)
        DeleteFlow.cancel()
        assertNull(DeleteFlow.asking)
    }

    @Test fun cancellingKeepsTheSelection() = onShared {
        var ended = false
        DeleteFlow.requestMany(app, listOf(teapot, mug)) { ended = true }
        DeleteFlow.cancel()
        assertFalse(ended)
        DeleteFlow.requestMany(app, listOf(teapot, mug)) { ended = true }
        DeleteFlow.confirm(app)
        assertTrue(ended)
    }

    @Test fun oneTapDeleteIsGoneFromAppSettings() {
        val s = java.io.File("src/main/java/com/wishlist/app/Settings.kt").readText()
        assertFalse(s.contains("tr(\"One-tap delete\")"))
    }
}
