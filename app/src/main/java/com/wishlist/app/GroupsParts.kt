package com.wishlist.app

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import kotlinx.coroutines.launch

/*
 * Wishlist groups (2.108, see Groups.kt; split up in the rebuild, owner 19 November 2026, MAP "How a screen is built"):
 * the parts several group screens share, and groups on Home (invitation cards, the groups as blocks). The other
 * screens: GroupListPick.kt (the list you bring), GroupNew.kt, GroupJoin.kt, GroupScreen.kt, GroupMembers.kt and
 * GroupSettings.kt; what they change goes through GroupModel.kt.
 */

/**
 * Shows a message without waiting for it, on a scope that outlives the dialog that asked (a dialog's own scope is
 * cancelled as soon as it closes, which would take the message away at once).
 */
private val uiScope = kotlinx.coroutines.MainScope()
fun SnackbarHostState.toastSoon(message: String) { uiScope.launch { showToast(message) } }

/** Said when you delete a list that is brought to wishlist groups: it leaves them too. */
fun groupNote(c: Context, listId: String): String {
    val gs = Groups.groupsOf(c, listId)
    if (gs.isEmpty()) return ""
    return " " + tr("It also leaves your wishlist groups (%s).", gs.joinToString(", ") { it.name })
}

// ---------- Home ----------
