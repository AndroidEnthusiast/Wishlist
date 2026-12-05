package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** A busy button's words change and it dims, no spinner (owner, 5 December 2026; StyledButtons.busyWords). */
class BusyWordsTest {
    @Test fun wordsChange() {
        assertEquals("Joining…", busyWords("Join"))
        assertEquals("Saving…", busyWords("Save"))
        assertEquals("Creating…", busyWords("Create group"))
        assertEquals("Inviting…", busyWords("Invite"))
        assertEquals("Just a moment…", busyWords("Hand over"))
    }

    @Test fun busyDialogsShowWordsNotCircles() {
        val dir = File("src/main/java/com/wishlist/app")
        for (f in listOf("GroupSettings.kt", "ExchangeSettings.kt", "ExchangeRows.kt", "GroupJoin.kt", "GroupListPick.kt", "PickSheet.kt", "Move.kt", "ChatParts.kt")) {
            val s = File(dir, f).readText()
            assertFalse("$f has no spinner", s.contains("CircularProgressIndicator("))
        }
        assertTrue(File(dir, "ExchangeSettings.kt").readText().contains("tr(\"Saving…\")"))
        assertTrue(File(dir, "PickSheet.kt").readText().contains("busyWords(action)"))
        // Gen Z chaos keeps its circles.
        assertTrue(File(dir, "old/Spinners.kt").readText().contains("CircularProgressIndicator("))
    }
}
