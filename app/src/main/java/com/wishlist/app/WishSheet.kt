package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * What you can do with one wish (owner, 12 November 2026): the ⋮ on every wish card opens this sheet from the bottom,
 * the same in every view and on every list, instead of a small drop-down that differed per view. At the top the wish
 * itself (photo, name, price), so it's clear which one; then big rows with icons, like the profile sheet.
 *
 * One shape on every list (owner, 1 December 2026: the Co-op sheet and your own "didn't feel the same"): the main
 * action on its own card at the top (Reserve on Co-op and friends' lists; on your own lists Mark as bought and Mark as
 * received), then Edit, Share, Move or copy… in that order, then the extras of that list (your own: Private, Price
 * history; someone else's: Add to my wishlist, Chat about this wish). Only what applies shows. Selecting several
 * wishes is a long press (ListScreen). The design reset (owner, 3 December 2026): the bin left the card; Delete is a
 * red row in its own group at the very bottom (lists you can delete from).
 */
class WishActions(
    /** Reserve or Unreserve (collab wishlists and friends' lists), or null. */
    val reserve: Reserving? = null,
    val onEdit: (() -> Unit)? = null,
    val onMove: (() -> Unit)? = null,
    /** Your own lists: Private and Mark as owned. */
    val own: Boolean = false,
    /** Your own lists: the wish's price history. */
    val onHistory: (() -> Unit)? = null,
    /** Share as a gift idea (someone else's list or a collab wishlist) instead of as your wish. */
    val shareAsIdea: Boolean = false,
    /**
     * "All your wishes" (owner, 12 November 2026): the wish may be on several of your lists, so Private, I have it and
     * the move to Received gifts go to every copy; null: the wish of the list that is open.
     */
    val everywhere: Everywhere? = null,
    /** Someone else's wish whose owner is your friend: "Chat about this wish" (owner, 20 November 2026). */
    val chatAbout: (() -> Unit)? = null,
    /** Delete (the red row at the bottom; design reset, owner 3 December 2026): lists you can delete from. */
    val onDelete: (() -> Unit)? = null,
    /**
     * "Category" (owner, 4 December 2026: it left the Add a wish form): on the list that is open, which you can edit.
     * The sheet turns into the list's categories; one tap sets it.
     */
    val category: Boolean = false
)

/** What the sheet does to every copy of a wish (All your wishes). */
class Everywhere(val lists: List<String>, val setPrivate: (Boolean) -> Unit, val setOwned: (Boolean) -> Unit, val received: () -> Unit)
