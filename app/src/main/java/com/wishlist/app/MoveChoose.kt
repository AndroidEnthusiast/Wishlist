package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/*
 * Move or copy, the action first (owner, 21 November 2026, after his friend's old version and a recording where Move
 * was invisible): "Move or copy?" with two choice rows, each with one line on what it does, then the wishlist picker
 * titled "Move to…" or "Copy to…". The wish (or the chosen wishes) stays in sight in both steps.
 */

/** Whether [ids] may leave the open list: not a co-op wish someone reserved (it can only be copied). */
internal fun mayMove(ids: Set<Long>): Boolean {
    val from = MoveFlow.sourceKey()
    return !MoveAcross.isCollab(from) || ids.all { MoveAcross.mayLeave(Shared.reserved[it]) }
}
