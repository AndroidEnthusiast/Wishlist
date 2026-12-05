package com.wishlist.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Pickers are bottom sheets (owner, 22 November 2026: "Move or copy?" looked out of place as a centred pop-up; "make
 * sure they are all built and that it looks flawless"; docs/STYLE.md "Dialogs"). Every "choose what to do" and "pick a
 * list, a wish or a person" uses PickSheet; this fails when one of them goes back to a centred AlertDialog.
 */
class PickSheetRulesTest {
    private val src = File("src/main/java/com/wishlist/app")

    /** File → the picker titles in it. */
    private val pickers = mapOf(
        "MoveChoose.kt" to listOf("Move or copy?", "Copy to…", "Move to…"),
        "AddToMine.kt" to listOf("Add to my wishlist"),
        "Reminders.kt" to listOf("What did you get?", "Which wishlist?"),
        "ChatParts.kt" to listOf("Send a wish", "Send a wishlist"),
        "GiftInviteViews.kt" to listOf("Add friends"),
        "GroupMembers.kt" to listOf("Add friends"),
        "ExchangeRows.kt" to listOf("Add friends"),
        "InvitePeople.kt" to listOf("People"),
        "GroupNew.kt" to listOf("Add friends"),
        // Since 2.326 (owner, 5 December 2026: "Sheet, numbers + button").
        "ReserveCountSheet.kt" to listOf("How many will you buy?")
    )

    @Test fun everyPickerIsASheet() {
        for ((file, titles) in pickers) {
            val text = File(src, file).readText()
            assertTrue("$file should use PickSheet", "PickSheet(" in text)
            for (t in titles) {
                assertTrue("$file: \"$t\" is a centred pop-up again", "title = { Text(tr(\"$t\")) }" !in text)
                assertTrue("$file: \"$t\" missing", "tr(\"$t\")" in text)
            }
        }
    }

    // One sheet for both steps of Move or copy (owner: "same sheet, next step"), with ← back to step 1.
    @Test fun moveOrCopyIsOneSheetWithABackStep() {
        val host = File(src, "Move.kt").readText()
        assertTrue("(MoveFlow.choosing ?: MoveFlow.picking)" in host)
        assertTrue("MoveToDialog" !in host && "MoveOrCopyDialog" !in File(src, "MoveChoose.kt").readText())
    }

    /** "How many will you buy?" is the sheet in Quiet (owner, 5 December 2026); Gen Z chaos keeps its 2.312 pop-up. */
    @Test fun howManyIsASheetInQuiet() {
        for (f in listOf("AppPopups.kt", "Friend.kt")) {
            val text = File(src, f).readText()
            assertTrue("$f uses the sheet", "ReserveCountSheet(" in text && "ReserveCountDialog(" !in text)
        }
        val sheet = File(src, "ReserveCountSheet.kt").readText()
        assertTrue("the wish on top and one filled button", "top = { MovingWishes(" in sheet && "action = tr(\"Reserve %d\", n)" in sheet)
        assertTrue("numbers big enough to tap", "size(48.dp)" in sheet)
    }
}
