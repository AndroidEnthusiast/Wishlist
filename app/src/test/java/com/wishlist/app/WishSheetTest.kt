package com.wishlist.app

import org.junit.Assert.assertEquals
import org.junit.Test

/** The wish's ⋮ sheet: the same rows in the same order on every list (WishSheet.kt; owner, 12 November 2026). */
class WishSheetTest {
    private val w = Wish(1, "https://example.com/a", "Teapot", "", "", 20.0, null, "EUR", "Home")
    private val none: () -> Unit = {}

    @Test fun yourOwnList() {
        assertEquals(
            listOf("bought", "received", "edit", "share", "move", "private", "history"),
            wishSheetRows(w, WishActions(onEdit = none, onMove = none, own = true, onHistory = none))
        )
        // No link, no price history.
        assertEquals(listOf("bought", "received", "edit", "share", "move", "private"), wishSheetRows(w, WishActions(onEdit = none, onMove = none, own = true)))
        // Marked "Owned" before (the old choice): its switch instead, to un-tick it.
        assertEquals(listOf("have", "edit", "share", "move", "private"), wishSheetRows(w.copy(got = true), WishActions(onEdit = none, onMove = none, own = true)))
    }

    /**
     * One shape on every list (owner, 1 December 2026: the Co-op sheet and your own "didn't feel the same"): the main
     * action on its own card, then Edit · Share · Move or copy…, then the list's extras.
     */
    @Test fun everyListHasTheSameShape() {
        val own = sheetGroups(wishSheetRows(w, WishActions(onEdit = none, onMove = none, own = true, onHistory = none)))
        assertEquals(listOf(listOf("bought", "received"), listOf("edit", "share", "move"), listOf("private", "history")), own)
        val coop = sheetGroups(wishSheetRows(w, WishActions(reserve = Reserving(null) {}, onEdit = none, onMove = none, shareAsIdea = true, chatAbout = none)))
        assertEquals(listOf(listOf("reserve"), listOf("edit", "share", "move"), listOf("addmine", "chat")), coop)
        val friend = sheetGroups(wishSheetRows(w, WishActions(reserve = Reserving(null) {}, shareAsIdea = true)))
        assertEquals(listOf(listOf("reserve"), listOf("share"), listOf("addmine")), friend)
    }

    /** Delete is the last row, red, in its own group at the bottom (design reset, owner 3 December 2026). */
    @Test fun deleteIsLastOnItsOwn() {
        val rows = wishSheetRows(w, WishActions(onEdit = none, onMove = none, own = true, onHistory = none, onDelete = none))
        assertEquals("delete", rows.last())
        assertEquals(listOf("delete"), sheetGroups(rows).last())
        val coop = sheetGroups(wishSheetRows(w, WishActions(reserve = Reserving(null) {}, onEdit = none, onMove = none, shareAsIdea = true, onDelete = none)))
        assertEquals(listOf(listOf("reserve"), listOf("edit", "share", "move"), listOf("addmine"), listOf("delete")), coop)
        // A friend's list: nothing to delete.
        org.junit.Assert.assertFalse("delete" in wishSheetRows(w, WishActions(reserve = Reserving(null) {}, shareAsIdea = true)))
    }

    @Test fun aCollabListHasReserveFirst() {
        val free = Reserving(null) {}
        assertEquals(listOf("reserve", "edit", "share", "move", "addmine"), wishSheetRows(w, WishActions(reserve = free, onEdit = none, onMove = none, shareAsIdea = true)))
        val mine = Reserving(true) {}
        assertEquals(listOf("unreserve", "edit", "share", "move"), wishSheetRows(w, WishActions(reserve = mine, onEdit = none, onMove = none)))
        // Reserved by someone else: nothing to reserve, the rest stays.
        val theirs = Reserving(false) {}
        assertEquals(listOf("edit", "share", "move"), wishSheetRows(w, WishActions(reserve = theirs, onEdit = none, onMove = none)))
    }

    @Test fun aFriendsList() {
        assertEquals(listOf("reserve", "share", "addmine"), wishSheetRows(w, WishActions(reserve = Reserving(null) {}, shareAsIdea = true)))
        // Owned already: only Share.
        assertEquals(listOf("share", "addmine"), wishSheetRows(w, WishActions(shareAsIdea = true)))
    }

    @Test fun reserveButtonOnTwoPerRow() {
        assertEquals("reserve", reserveButton(w, Reserving(null) {}))
        // One button for every state (owner, 23 November 2026): "Reserved by you" and someone else's "Reserved".
        assertEquals("mine", reserveButton(w, Reserving(true) {}))
        assertEquals("taken", reserveButton(w, Reserving(false) {}))
        assertEquals(null, reserveButton(w.copy(got = true), Reserving(null) {}))
        // Your own lists: no Reserve.
        assertEquals(null, reserveButton(w, null))
    }

    /** The switches keep the sheet open (owner, 15 November 2026: Private closing it was "very annoying"). */
    @Test fun switchesKeepTheSheetOpen() {
        assertEquals(false, sheetRowCloses("private", w))
        assertEquals(false, sheetRowCloses("private", w.copy(priv = true)))
        assertEquals(false, sheetRowCloses("have", w.copy(got = true)))
        // Mark as bought asks what you paid; Mark as received moves the wish: the sheet steps aside.
        for (r in listOf("bought", "received", "edit", "share", "move", "history", "reserve", "unreserve")) assertEquals(r, true, sheetRowCloses(r, w))
    }
}
