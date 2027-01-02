package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** True when your other lists (all but [exceptId]) have any wish to copy. */
fun canCopyFromOthers(c: android.content.Context, exceptId: String?): Boolean =
    Repo.allMine(c).any { it.id != exceptId && it.wishes.isNotEmpty() }
