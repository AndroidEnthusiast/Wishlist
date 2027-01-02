package com.wishlist.app

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/* A shared wishlist (rebuilt 19 November 2026): making one and joining one; sharing and managing it is SharedManage.kt;
 * what they change goes through SharedListModel.kt. */

fun toast(c: Context, message: String, long: Boolean = false) {
    Toast.makeText(c, message, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
}

/** What a new Co-op wishlist says when [failed] of its invitations couldn't be sent (the list was made). */
internal fun coopInviteFailed(failed: Int): String =
    if (failed == 1) tr("Couldn’t send 1 invitation. Tap Share and invite them again.")
    else tr("Couldn’t send %d invitations. Tap Share and invite them again.", failed)
